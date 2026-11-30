package br.com.saborja.dto;

import jakarta.validation.constraints.NotNull;

public record AtribuirEntregadorRequest(@NotNull Long entregadorId) {
}
