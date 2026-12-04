package com.estoque.pedidos.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.estoque.pedidos.dto.request.PedidoRequestDTO;
import com.estoque.pedidos.dto.response.PedidoResponseDTO;
import com.estoque.pedidos.exception.RegraNegocioException;
import com.estoque.pedidos.exception.ResourceNotFoundException;
import com.estoque.pedidos.mapper.PedidoMapper;
import com.estoque.pedidos.model.Cliente;
import com.estoque.pedidos.model.ItemPedido;
import com.estoque.pedidos.model.Pedido;
import com.estoque.pedidos.model.Produto;
import com.estoque.pedidos.model.enums.StatusPedido;
import com.estoque.pedidos.repository.ClienteRepository;
import com.estoque.pedidos.repository.PedidoRepository;
import com.estoque.pedidos.repository.ProdutoRepository;

@Service
public class PedidoService {

    private final PedidoRepository repository;
    private final ClienteRepository clienteRepository;
    private final ProdutoRepository produtoRepository;
    private final PedidoMapper mapper;

    public PedidoService(PedidoRepository repository, ClienteRepository clienteRepository,
                         ProdutoRepository produtoRepository, PedidoMapper mapper) {
        this.repository = repository;
        this.clienteRepository = clienteRepository;
        this.produtoRepository = produtoRepository;
        this.mapper = mapper;
    }

    public List<PedidoResponseDTO> findAll() {
        return repository.findAll().stream().map(mapper::toResponseDTO).collect(Collectors.toList());
    }

    public PedidoResponseDTO findById(Long id) {
        Pedido pedido = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado com o ID: " + id));
        return mapper.toResponseDTO(pedido);
    }

    public PedidoResponseDTO save(PedidoRequestDTO requestDTO) {
        Cliente cliente = clienteRepository.findById(requestDTO.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado com o ID: " + requestDTO.clienteId()));

        Pedido pedido = mapper.toEntity(requestDTO);
        pedido.setCliente(cliente);

        pedido.setValorTotal(BigDecimal.ZERO); //novo tipo
        pedido.setStatus(StatusPedido.ABERTO);

        Pedido pedidoSalvo = repository.save(pedido);
        return mapper.toResponseDTO(pedidoSalvo);
    }

    public PedidoResponseDTO update(Long id, PedidoRequestDTO requestDTO) {
        Pedido pedidoExistente = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado com o ID: " + id));

        Cliente cliente = clienteRepository.findById(requestDTO.clienteId())
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado com o ID: " + requestDTO.clienteId()));

        mapper.updateEntityFromDTO(requestDTO, pedidoExistente);
        pedidoExistente.setCliente(cliente);

        Pedido pedidoAtualizado = repository.save(pedidoExistente);
        return mapper.toResponseDTO(pedidoAtualizado);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Pedido não encontrado com o ID: " + id);
        }
        repository.deleteById(id);
    }

    // @Transactional: status e estoque mudam juntos (se um item falhar, nada é gravado).
    // CacheEvict: o estoque dos produtos mudou, então o cache de produtos fica velho.
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "listaProdutos", allEntries = true),
            @CacheEvict(value = "produtoUnico", allEntries = true)
    })
    public PedidoResponseDTO cancelar(Long id) {
        Pedido pedido = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado com o ID: " + id));

        if (pedido.getStatus() != StatusPedido.ABERTO) {
            throw new RegraNegocioException("Apenas pedidos ABERTOs podem ser cancelados.");
        }

        // A quantidade de cada item foi baixada do estoque ao entrar no pedido;
        // ao cancelar, ela volta para o produto.
        for (ItemPedido item : pedido.getItens()) {
            Produto produto = item.getProduto();
            produto.adicionarEstoque(item.getQuantidade());
            produtoRepository.save(produto);
        }

        pedido.setStatus(StatusPedido.CANCELADO);
        Pedido pedidoSalvo = repository.save(pedido);
        return mapper.toResponseDTO(pedidoSalvo);
    }
}