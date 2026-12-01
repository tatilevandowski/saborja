
package br.com.saborja.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RelatorioVendasResponse(
        Long restauranteId,
        LocalDate inicio,
        LocalDate fim,
        long pedidosEntregues,
        BigDecimal faturamento,
        BigDecimal ticketMedio
) {
}
