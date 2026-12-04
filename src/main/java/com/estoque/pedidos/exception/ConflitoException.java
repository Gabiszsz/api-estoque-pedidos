package com.estoque.pedidos.exception;

/**
 * Operação recusada porque conflita com o estado atual dos dados
 * (ex.: excluir um registro que ainda tem outros registros vinculados).
 * É respondida pela API com HTTP 409 (Conflict).
 */
public class ConflitoException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ConflitoException(String message) {
        super(message);
    }
}
