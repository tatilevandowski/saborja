package br.com.saborja.dto;

import br.com.saborja.domain.enums.StatusPedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PedidoResponse(Long id, LocalDateTime dataHora, StatusPedido status, BigDecimal subtotal,
                             BigDecimal taxaEntrega, BigDecimal valorTotal, String observacao,
                             Long clienteId, String clienteNome, Long restauranteId, String restauranteNome,
                             String enderecoEntrega, Long entregadorId, String entregadorNome,
                             List<ItemPedidoResponse> itens, PagamentoResponse pagamento,
                             AvaliacaoResponse avaliacao) {
}
