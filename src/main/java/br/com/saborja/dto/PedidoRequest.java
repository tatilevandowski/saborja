package br.com.saborja.dto;

import br.com.saborja.domain.enums.FormaPagamento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Criação de pedido (RF08) com forma de pagamento (RF11). */
public record PedidoRequest(
        @Schema(example = "1") @NotNull Long restauranteId,
        @Schema(example = "1") @NotNull Long enderecoEntregaId,
        @Schema(example = "PIX") @NotNull FormaPagamento formaPagamento,
        @Schema(example = "Interfone quebrado, ligar ao chegar") @Size(max = 255) String observacao,
        @NotEmpty @Valid List<ItemPedidoRequest> itens) {
}
