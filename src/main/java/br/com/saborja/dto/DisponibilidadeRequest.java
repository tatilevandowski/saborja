package br.com.saborja.dto;

import jakarta.validation.constraints.NotNull;

public record DisponibilidadeRequest(@NotNull Boolean disponivel) {
}
