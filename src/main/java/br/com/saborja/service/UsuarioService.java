package br.com.saborja.service;

import br.com.saborja.domain.exception.RecursoNaoEncontradoException;
import br.com.saborja.domain.exception.RegraNegocioException;
import br.com.saborja.domain.model.Usuario;
import br.com.saborja.dto.PageResponse;
import br.com.saborja.dto.UsuarioResponse;
import br.com.saborja.dto.UsuarioUpdateRequest;
import br.com.saborja.repository.UsuarioRepository;
import br.com.saborja.security.SecurityUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Perfil do próprio usuário e administração de contas (RF02). */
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

    @Transactional(readOnly = true)
    public PageResponse<UsuarioResponse> listar(Pageable pageable) {
        return PageResponse.de(usuarioRepository.findAll(pageable).map(DtoMapper::usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscar(Long id) {
        return DtoMapper.usuario(carregar(id));
    }

    /** Ativa ou desativa (exclusão lógica) uma conta. */
    @Transactional
    public UsuarioResponse alterarAtivacao(Long id, boolean ativo) {
        if (!ativo && id.equals(SecurityUtils.usuarioAtual().id())) {
            throw new RegraNegocioException("O administrador não pode desativar a própria conta.");
        }
        Usuario usuario = carregar(id);
        if (ativo) {
            usuario.setAtivo(true);
        } else {
            usuario.desativar();
        }
        return DtoMapper.usuario(usuario);
    }

    private Usuario carregar(Long id) {
        return usuarioRepository.findById(id).orElseThrow(() -> RecursoNaoEncontradoException.de("Usuário", id));
    }
}
