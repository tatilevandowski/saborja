package br.com.saborja.repository;

import br.com.saborja.domain.model.ItemPedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemPedidoRepository extends JpaRepository<ItemPedido, Long> {

    List<ItemPedido> findByPedidoId(Long pedidoId);

    /** Produto já pedido não pode ser excluído (preserva o histórico). */
    boolean existsByProdutoId(Long produtoId);
}
