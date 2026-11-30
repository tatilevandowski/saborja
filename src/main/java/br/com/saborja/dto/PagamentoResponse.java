package br.com.saborja.dto;

import br.com.saborja.domain.enums.FormaPagamento;
import br.com.saborja.domain.enums.StatusPagamento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PagamentoResponse(Long id, FormaPagamento forma, StatusPagamento status, BigDecimal valor,
                                LocalDateTime dataPagamento, String codigoTransacao) {
}
