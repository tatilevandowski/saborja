package br.com.saborja.service;

import br.com.saborja.domain.enums.Perfil;
import br.com.saborja.domain.exception.ConflitoException;
import br.com.saborja.domain.model.Usuario;
import br.com.saborja.dto.LoginRequest;
import br.com.saborja.dto.RegistroRequest;
import br.com.saborja.dto.TokenResponse;
import br.com.saborja.dto.UsuarioResponse;
import br.com.saborja.repository.UsuarioRepository;
import br.com.saborja.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/** Cadastro público e login com emissão de JWT (RF01, RF02). */
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UsuarioResponse registrar(RegistroRequest req) {
        if (req.perfil() == Perfil.ADMIN) {
            throw new IllegalArgumentException("O perfil ADMIN não pode ser escolhido no cadastro público.");
        }
        String email = normalizarEmail(req.email());
        if (usuarioRepository.existsByEmail(email)) {
            throw new ConflitoException("Já existe um usuário cadastrado com o e-mail " + email + ".");
        }
        Usuario usuario = new Usuario(req.nome().trim(), email, passwordEncoder.encode(req.senha()),
                Formatos.vazioParaNulo(req.telefone()), req.perfil());
        return DtoMapper.usuario(usuarioRepository.save(usuario));
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest req) {
        Usuario usuario = usuarioRepository.findByEmail(normalizarEmail(req.email()))
                .filter(u -> passwordEncoder.matches(req.senha(), u.getSenhaHash()))
                .orElseThrow(() -> new BadCredentialsException("E-mail ou senha inválidos."));
        if (!Boolean.TRUE.equals(usuario.getAtivo())) {
            throw new DisabledException("Conta desativada. Procure o administrador.");
        }
        return new TokenResponse(jwtService.gerarToken(usuario), "Bearer", jwtService.getValidadeEmSegundos(),
                DtoMapper.usuario(usuario));
    }

    static String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
