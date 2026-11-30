package br.com.saborja.dto;

import java.time.LocalDateTime;

public record AvaliacaoResponse(Long id, Long pedidoId, Integer nota, String comentario,
                                LocalDateTime dataAvaliacao, String clienteNome) {
}
