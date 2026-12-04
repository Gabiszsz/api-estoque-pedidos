package com.estoque.pedidos.service;

import java.util.ArrayList;
import java.util.List;

import com.estoque.pedidos.exception.ConflitoException;

/**
 * Monta a mensagem de conflito (HTTP 409) quando se tenta excluir um registro
 * que ainda tem outros registros vinculados.
 *
 * <pre>
 * Vinculos.de("o produto")
 *         .adicionar(lotes, "lote de estoque", "lotes de estoque")
 *         .adicionar(itens, "item de pedido", "itens de pedido")
 *         .exigirNenhum();
 * // "Não é possível excluir o produto: possui 1 lote de estoque e 5 itens de pedido vinculados."
 * </pre>
 *
 * Vínculos com quantidade zero são ignorados; se nenhum sobrar, não lança nada.
 */
final class Vinculos {

    private final String registro;
    private final List<String> partes = new ArrayList<>();
    private long ultimaQuantidade;

    private Vinculos(String registro) {
        this.registro = registro;
    }

    /** @param registro o registro com artigo, ex.: "a categoria", "o cliente". */
    static Vinculos de(String registro) {
        return new Vinculos(registro);
    }

    Vinculos adicionar(long quantidade, String singular, String plural) {
        if (quantidade > 0) {
            partes.add(quantidade + " " + (quantidade == 1 ? singular : plural));
            ultimaQuantidade = quantidade;
        }
        return this;
    }

    /** Lança {@link ConflitoException} se algum vínculo foi encontrado. */
    void exigirNenhum() {
        if (partes.isEmpty()) {
            return;
        }
        String vinculado = ultimaQuantidade == 1 ? "vinculado" : "vinculados";
        throw new ConflitoException(
                "Não é possível excluir " + registro + ": possui " + juntar(partes) + " " + vinculado + ".");
    }

    private static String juntar(List<String> partes) {
        if (partes.size() == 1) {
            return partes.get(0);
        }
        String inicio = String.join(", ", partes.subList(0, partes.size() - 1));
        return inicio + " e " + partes.get(partes.size() - 1);
    }
}
