package br.com.saborja.dto;

public record TokenResponse(String token, String tipo, long expiraEmSegundos, UsuarioResponse usuario) {
}
