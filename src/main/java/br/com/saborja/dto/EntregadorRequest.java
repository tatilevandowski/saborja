package br.com.saborja.dto;

import br.com.saborja.domain.enums.TipoVeiculo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EntregadorRequest(
        @Schema(example = "123.456.789-00") @NotBlank
        @Pattern(regexp = "\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}", message = "CPF inválido") String cpf,
        @Schema(example = "MOTO") @NotNull TipoVeiculo veiculo,
        @Schema(example = "ABC1D23") @Size(max = 8) String placa) {
}
