package br.com.saborja.security;

import br.com.saborja.domain.enums.Perfil;

/** Dados do usuário extraídos do token JWT e guardados no SecurityContext. */
public record UsuarioAutenticado(Long id, String email, Perfil perfil) {

    public boolean isAdmin() {
        return perfil == Perfil.ADMIN;
    }
}
