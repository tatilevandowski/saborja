package br.com.saborja.dto;

import jakarta.validation.constraints.NotNull;

public record AtivacaoRequest(@NotNull Boolean ativo) {
}
