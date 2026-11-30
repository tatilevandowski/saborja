package br.com.saborja.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EnderecoRequest(
        @Schema(example = "Rua das Flores") @NotBlank @Size(max = 150) String logradouro,
        @Schema(example = "100") @NotBlank @Size(max = 10) String numero,
        @Schema(example = "Ap 12") @Size(max = 80) String complemento,
        @Schema(example = "Centro") @NotBlank @Size(max = 80) String bairro,
        @Schema(example = "Jaraguá do Sul") @NotBlank @Size(max = 80) String cidade,
        @Schema(example = "SC") @NotBlank @Pattern(regexp = "[A-Za-z]{2}", message = "deve ter 2 letras") String uf,
        @Schema(example = "89251-000") @NotBlank
        @Pattern(regexp = "\\d{5}-?\\d{3}", message = "deve estar no formato 00000-000") String cep,
        @Schema(description = "Define como endereço principal do cliente") Boolean principal) {
}
