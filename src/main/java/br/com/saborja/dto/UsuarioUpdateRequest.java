package br.com.saborja.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Edição do próprio perfil. A senha é opcional: vazia mantém a atual. */
public record UsuarioUpdateRequest(
        @NotBlank @Size(max = 120) String nome,
        @Size(max = 20) String telefone,
        @Size(min = 6, max = 72) String novaSenha) {
}
