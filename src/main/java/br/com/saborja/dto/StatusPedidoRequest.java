package br.com.saborja.dto;

import br.com.saborja.domain.enums.StatusPedido;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record StatusPedidoRequest(@Schema(example = "CONFIRMADO") @NotNull StatusPedido status) {
}
