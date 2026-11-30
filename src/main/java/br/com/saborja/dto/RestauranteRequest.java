package br.com.saborja.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.Set;

public record RestauranteRequest(
        @Schema(example = "Pizzaria Bella") @NotBlank @Size(max = 120) String nomeFantasia,
        @Schema(example = "12.345.678/0001-90") @NotBlank
        @Pattern(regexp = "\\d{2}\\.?\\d{3}\\.?\\d{3}/?\\d{4}-?\\d{2}", message = "CNPJ inválido") String cnpj,
        @Schema(example = "(47) 3333-0000") @Size(max = 20) String telefone,
        @Schema(example = "7.00") @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal taxaEntrega,
        @Schema(example = "40") @NotNull @Positive Integer tempoMedioPreparoMin,
        @NotNull @Valid EnderecoRequest endereco,
        @Schema(description = "Ids das categorias de culinária") Set<Long> categoriaIds) {
}
