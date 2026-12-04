package com.estoque.pedidos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.estoque.pedidos.model.Estoque;

@Repository
public interface EstoqueRepository extends JpaRepository<Estoque, Long> {

    // SELECT COUNT(*) FROM estoque WHERE fornecedor_id = ?
    long countByFornecedor_Id(Long fornecedorId);

    // SELECT COUNT(*) FROM estoque WHERE produto_id = ?
    long countByProduto_Id(Long produtoId);
}