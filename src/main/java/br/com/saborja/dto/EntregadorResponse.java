package br.com.saborja.dto;

import br.com.saborja.domain.enums.TipoVeiculo;

public record EntregadorResponse(Long id, String cpf, TipoVeiculo veiculo, String placa, Boolean disponivel,
                                 Long usuarioId, String nome, String telefone) {
}
