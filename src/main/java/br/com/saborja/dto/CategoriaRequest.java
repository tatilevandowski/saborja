package br.com.saborja.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaRequest(
        @Schema(example = "Pizza") @NotBlank @Size(max = 60) String nome,
        @Schema(example = "Pizzarias e massas") @Size(max = 255) String descricao) {
}
