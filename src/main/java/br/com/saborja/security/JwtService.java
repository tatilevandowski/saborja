package br.com.saborja.security;

import br.com.saborja.domain.enums.Perfil;
import br.com.saborja.domain.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

/** Emite e valida tokens JWT assinados com HMAC-SHA256 (RNF08). */
@Service
public class JwtService {

    private static final String CLAIM_ID = "uid";
    private static final String CLAIM_PERFIL = "perfil";

    private final SecretKey chave;
    private final long validadeMinutos;

    public JwtService(@Value("${saborja.jwt.secret}") String segredo,
                      @Value("${saborja.jwt.expiracao-minutos:120}") long validadeMinutos) {
        byte[] bytes = segredo.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("saborja.jwt.secret (JWT_SECRET) deve ter pelo menos 32 caracteres.");
        }
        this.chave = Keys.hmacShaKeyFor(bytes);
        this.validadeMinutos = validadeMinutos;
    }

    public String gerarToken(Usuario usuario) {
        Instant agora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim(CLAIM_ID, usuario.getId())
                .claim(CLAIM_PERFIL, usuario.getPerfil().name())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plus(validadeMinutos, ChronoUnit.MINUTES)))
                .signWith(chave)
                .compact();
    }

    /** Retorna os dados do usuário se o token for válido e não estiver expirado. */
    public Optional<UsuarioAutenticado> validar(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(chave).build().parseSignedClaims(token).getPayload();
            Long id = ((Number) claims.get(CLAIM_ID)).longValue();
            Perfil perfil = Perfil.valueOf((String) claims.get(CLAIM_PERFIL));
            return Optional.of(new UsuarioAutenticado(id, claims.getSubject(), perfil));
        } catch (JwtException | IllegalArgumentException | ClassCastException | NullPointerException e) {
            return Optional.empty();
        }
    }

    public long getValidadeEmSegundos() {
        return validadeMinutos * 60;
    }
}
