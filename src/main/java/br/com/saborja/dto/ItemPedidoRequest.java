package br.com.saborja.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ItemPedidoRequest(
        @Schema(example = "1") @NotNull Long produtoId,
        @Schema(example = "2") @NotNull @Positive @Max(99) Integer quantidade,
        @Schema(example = "Sem cebola") @Size(max = 255) String observacao) {
}
