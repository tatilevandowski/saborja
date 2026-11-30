package br.com.saborja.dto;

import br.com.saborja.domain.enums.Perfil;

import java.time.LocalDateTime;

public record UsuarioResponse(Long id, String nome, String email, String telefone, Perfil perfil,
                              Boolean ativo, LocalDateTime criadoEm) {
}
