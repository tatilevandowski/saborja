package br.com.saborja.dto;

import java.math.BigDecimal;

public record ItemPedidoResponse(Long id, Long produtoId, String produtoNome, Integer quantidade,
                                 BigDecimal precoUnitario, BigDecimal subtotal, String observacao) {
}
