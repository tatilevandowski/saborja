package br.com.saborja.dto;

import java.math.BigDecimal;
import java.util.List;

public record RestauranteResponse(Long id, String nomeFantasia, String cnpj, String telefone,
                                  BigDecimal taxaEntrega, Integer tempoMedioPreparoMin, Boolean aberto,
                                  EnderecoResponse endereco, List<CategoriaResponse> categorias,
                                  Double notaMedia, Long responsavelId) {
}
