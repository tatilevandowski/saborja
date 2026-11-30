package br.com.saborja.dto;

import br.com.saborja.domain.enums.Perfil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Cadastro público (RF02). O perfil ADMIN não pode ser escolhido no auto-cadastro. */
public record RegistroRequest(
        @Schema(example = "Maria Silva") @NotBlank @Size(max = 120) String nome,
        @Schema(example = "maria@email.com") @NotBlank @Email @Size(max = 150) String email,
        @Schema(example = "senha123") @NotBlank @Size(min = 6, max = 72) String senha,
        @Schema(example = "(47) 99999-0000") @Size(max = 20) String telefone,
        @Schema(example = "CLIENTE") @NotNull Perfil perfil) {
}
