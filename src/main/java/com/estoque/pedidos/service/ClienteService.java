package com.estoque.pedidos.service;

import java.util.List;
import java.util.stream.Collectors;

import com.estoque.pedidos.exception.RegraNegocioException;
import com.estoque.pedidos.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import com.estoque.pedidos.model.Cliente;
import com.estoque.pedidos.dto.request.ClienteRequestDTO;
import com.estoque.pedidos.dto.response.ClienteResponseDTO;
import com.estoque.pedidos.repository.ClienteRepository;
import com.estoque.pedidos.repository.PedidoRepository;
import com.estoque.pedidos.mapper.ClienteMapper;

@Service
public class ClienteService {

    private final ClienteRepository repository;
    private final PedidoRepository pedidoRepository;
    private final ClienteMapper mapper;

    public ClienteService(ClienteRepository repository, PedidoRepository pedidoRepository, ClienteMapper mapper) {
        this.repository = repository;
        this.pedidoRepository = pedidoRepository;
        this.mapper = mapper;
    }

    public List<ClienteResponseDTO> findAll() {
        return repository.findAll().stream()
                .map(mapper::toResponseDTO)
                .collect(Collectors.toList());
    }

    public ClienteResponseDTO findById(Long id) {
        Cliente cliente = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado com o ID: " + id));
        return mapper.toResponseDTO(cliente);
    }

    public ClienteResponseDTO save(ClienteRequestDTO requestDTO) {
        if (repository.existsByCpfValor(requestDTO.cpf())) {
            throw new RegraNegocioException("O CPF informado já está cadastrado.");
        }
        Cliente cliente = mapper.toEntity(requestDTO);
        Cliente clienteSalvo = repository.save(cliente);
        return mapper.toResponseDTO(clienteSalvo);
    }

    public ClienteResponseDTO update(Long id, ClienteRequestDTO requestDTO) {
        Cliente clienteExistente = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado com o ID: " + id));


        if (!clienteExistente.getCpf().valor().equals(requestDTO.cpf()) && repository.existsByCpfValor(requestDTO.cpf())) {
            throw new RegraNegocioException("O CPF informado já está sendo utilizado por outro cliente.");
        }

        mapper.updateEntityFromDTO(requestDTO, clienteExistente);
        Cliente clienteAtualizado = repository.save(clienteExistente);
        return mapper.toResponseDTO(clienteAtualizado);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new ResourceNotFoundException("Cliente não encontrado com o ID: " + id);
        }

        // Pedidos de qualquer status (ABERTO, PAGO ou CANCELADO) mantêm o cliente vinculado.
        Vinculos.de("o cliente")
                .adicionar(pedidoRepository.countByCliente_Id(id), "pedido", "pedidos")
                .exigirNenhum();

        repository.deleteById(id);
    }
}