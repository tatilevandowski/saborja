package br.com.saborja.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record AberturaRequest(@Schema(example = "true") @NotNull Boolean aberto) {
}
