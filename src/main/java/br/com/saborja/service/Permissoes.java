package br.com.saborja.service;

import br.com.saborja.domain.model.Pedido;
import br.com.saborja.domain.model.Restaurante;
import br.com.saborja.security.SecurityUtils;
import br.com.saborja.security.UsuarioAutenticado;
import org.springframework.security.access.AccessDeniedException;

import java.util.Objects;

/** Regras de propriedade dos recursos (RNF09): cada usuário só altera o que é seu; ADMIN altera tudo. */
final class Permissoes {

    private Permissoes() {
    }

    static boolean ehResponsavel(Restaurante r, UsuarioAutenticado u) {
        return Objects.equals(r.getResponsavel().getId(), u.id());
    }

    static boolean ehCliente(Pedido p, UsuarioAutenticado u) {
        return Objects.equals(p.getCliente().getId(), u.id());
    }

    static boolean ehEntregador(Pedido p, UsuarioAutenticado u) {
        return p.getEntregador() != null && Objects.equals(p.getEntregador().getUsuario().getId(), u.id());
    }

    static void exigirResponsavel(Restaurante r) {
        UsuarioAutenticado u = SecurityUtils.usuarioAtual();
        if (!u.isAdmin() && !ehResponsavel(r, u)) {
            throw new AccessDeniedException("Você não é o responsável por este restaurante.");
        }
    }
}
