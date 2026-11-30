package br.com.saborja.dto;

import br.com.saborja.domain.enums.StatusPagamento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Simula o retorno do meio de pagamento: APROVADO ou RECUSADO. */
public record PagamentoStatusRequest(
        @Schema(example = "APROVADO") @NotNull StatusPagamento status,
        @Schema(example = "PIX-123456") @Size(max = 100) String codigoTransacao) {
}
