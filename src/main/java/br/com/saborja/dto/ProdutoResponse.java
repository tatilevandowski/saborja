package br.com.saborja.dto;

import java.math.BigDecimal;

public record ProdutoResponse(Long id, String nome, String descricao, BigDecimal preco, Boolean disponivel,
                              String imagemUrl, Long restauranteId) {
}
