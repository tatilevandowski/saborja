package br.com.saborja.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AvaliacaoRequest(
        @Schema(example = "5") @NotNull @Min(1) @Max(5) Integer nota,
        @Schema(example = "Chegou quentinha!") @Size(max = 500) String comentario) {
}
