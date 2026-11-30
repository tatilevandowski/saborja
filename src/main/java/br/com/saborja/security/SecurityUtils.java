package br.com.saborja.security;

import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

/** Acesso ao usuário autenticado da requisição atual. */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Optional<UsuarioAutenticado> usuarioAtualOpcional() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return Optional.of(usuario);
        }
        return Optional.empty();
    }

    public static UsuarioAutenticado usuarioAtual() {
        return usuarioAtualOpcional()
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("Autenticação necessária."));
    }
}
