package br.com.saborja.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProdutoRequest(
        @Schema(example = "Pizza Margherita") @NotBlank @Size(max = 100) String nome,
        @Schema(example = "Molho de tomate, mussarela e manjericão") @Size(max = 500) String descricao,
        @Schema(example = "49.90") @NotNull @DecimalMin(value = "0.01") @Digits(integer = 8, fraction = 2) BigDecimal preco,
        @Schema(example = "true", description = "Padrão: true") Boolean disponivel,
        @Schema(example = "https://exemplo.com/margherita.jpg") @Size(max = 255) String imagemUrl) {
}
