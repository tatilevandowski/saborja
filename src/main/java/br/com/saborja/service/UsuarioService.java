package br.com.saborja.service;

import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.model.Usuario;
import br.com.saborja.dto.UsuarioResponse;
import br.com.saborja.dto.UsuarioUpdateRequest;
import br.com.saborja.repository.UsuarioRepository;
import br.com.saborja.security.SecurityUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Perfil do próprio usuário (RF02).
 * TODO (issue "Administração"): listagem de usuários e ativação/desativação de contas pelo ADMIN.
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarAtual() {
        return DtoMapper.usuario(carregar(SecurityUtils.usuarioAtual().id()));
    }

    @Transactional
    public UsuarioResponse atualizarAtual(UsuarioUpdateRequest req) {
        Usuario usuario = carregar(SecurityUtils.usuarioAtual().id());
        usuario.setNome(req.nome().trim());
        usuario.setTelefone(Formatos.vazioParaNulo(req.telefone()));
        if (req.novaSenha() != null && !req.novaSenha().isBlank()) {
            usuario.setSenhaHash(passwordEncoder.encode(req.novaSenha()));
        }
        return DtoMapper.usuario(usuario);
    }

    private Usuario carregar(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> RecursoNaoEncontradoException.de("Usuário", id));
    }
}
