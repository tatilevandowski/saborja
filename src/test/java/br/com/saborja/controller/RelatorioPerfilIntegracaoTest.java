
package br.com.saborja.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class RelatorioPerfilIntegracaoTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private String token(String email, String senha) throws Exception {
        MvcResult resultado = mvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json.writeValueAsString(
                                        Map.of("email", email, "senha", senha))))
                .andExpect(status().isOk())
                .andReturn();

        return json.readTree(resultado.getResponse().getContentAsString())
                .get("token").asText();
    }

    private MockHttpServletRequestBuilder comToken(
            MockHttpServletRequestBuilder requisicao, String token) {

        return requisicao
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON);
    }

    private String criarClienteEObterToken() throws Exception {
        String email = "teste-" + UUID.randomUUID() + "@saborja.com";

        mvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Usuário de Teste",
                                  "email": "%s",
                                  "senha": "senha123",
                                  "perfil": "CLIENTE"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated());

        return token(email, "senha123");
    }

    private long idRestaurante(String tokenRestaurante, String nomeInicial)
            throws Exception {

        MvcResult resultado = mvc.perform(
                        comToken(get("/api/v1/restaurantes/meus"), tokenRestaurante))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode restaurantes = json.readTree(
                resultado.getResponse().getContentAsString());

        for (JsonNode restaurante : restaurantes) {
            if (restaurante.get("nomeFantasia").asText()
                    .startsWith(nomeInicial)) {
                return restaurante.get("id").asLong();
            }
        }

        throw new AssertionError(
                "Restaurante não encontrado: " + nomeInicial);
    }

    @Test
    void consultaEAtualizaProprioPerfil() throws Exception {
        String cliente = criarClienteEObterToken();

        mvc.perform(comToken(get("/api/v1/usuarios/me"), cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Usuário de Teste"))
                .andExpect(jsonPath("$.perfil").value("CLIENTE"));

        String atualizacao = """
                {
                  "nome": "Usuário Atualizado",
                  "telefone": "47999998888"
                }
                """;

        mvc.perform(comToken(put("/api/v1/usuarios/me"), cliente)
                        .content(atualizacao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Usuário Atualizado"))
                .andExpect(jsonPath("$.telefone").value("47999998888"));

        mvc.perform(comToken(get("/api/v1/usuarios/me"), cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Usuário Atualizado"))
                .andExpect(jsonPath("$.telefone").value("47999998888"));
    }

    @Test
    void rejeitaAtualizacaoDePerfilComNomeVazio() throws Exception {
        String cliente = criarClienteEObterToken();

        mvc.perform(comToken(put("/api/v1/usuarios/me"), cliente)
                        .content("""
                                {
                                  "nome": "",
                                  "telefone": "47999998888"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaSenhaComMenosDeSeisCaracteres() throws Exception {
        String cliente = criarClienteEObterToken();

        mvc.perform(comToken(put("/api/v1/usuarios/me"), cliente)
                        .content("""
                                {
                                  "nome": "Usuário de Teste",
                                  "telefone": "47999998888",
                                  "novaSenha": "12345"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void permiteAtualizarSenhaComSeisOuMaisCaracteres() throws Exception {
        String email = "senha-" + UUID.randomUUID() + "@saborja.com";

        mvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Teste de Senha",
                                  "email": "%s",
                                  "senha": "senha123",
                                  "perfil": "CLIENTE"
                                }
                                """.formatted(email)))
                .andExpect(status().isCreated());

        String tokenAntigo = token(email, "senha123");

        mvc.perform(comToken(put("/api/v1/usuarios/me"), tokenAntigo)
                        .content("""
                                {
                                  "nome": "Teste de Senha",
                                  "telefone": "47999998888",
                                  "novaSenha": "senhaNova123"
                                }
                                """))
                .andExpect(status().isOk());

        token(email, "senhaNova123");
    }

    @Test
    void relatorioRetornaValoresZeradosQuandoNaoHaVendasNoPeriodo()
            throws Exception {

        String restaurante = token(
                "restaurante@saborja.com", "senha123");

        long restauranteId = idRestaurante(restaurante, "Pizzaria");

        mvc.perform(comToken(
                        get("/api/v1/restaurantes/" + restauranteId
                                + "/relatorio-vendas")
                                .param("inicio", "2099-01-01")
                                .param("fim", "2099-01-31"),
                        restaurante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restauranteId").value(restauranteId))
                .andExpect(jsonPath("$.inicio").value("2099-01-01"))
                .andExpect(jsonPath("$.fim").value("2099-01-31"))
                .andExpect(jsonPath("$.pedidosEntregues").value(0))
                .andExpect(jsonPath("$.faturamento").value(0))
                .andExpect(jsonPath("$.ticketMedio").value(0));
    }

    @Test
    void relatorioApresentaPedidoEntregueDaPizzariaNoMesAtual()
            throws Exception {

        String restaurante = token(
                "restaurante@saborja.com", "senha123");

        long restauranteId = idRestaurante(restaurante, "Pizzaria");

        JsonNode resposta = json.readTree(
                mvc.perform(comToken(
                                get("/api/v1/restaurantes/" + restauranteId
                                        + "/relatorio-vendas"),
                                restaurante))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString());

        long quantidade = resposta.get("pedidosEntregues").asLong();
        BigDecimal faturamento = resposta.get("faturamento").decimalValue();
        BigDecimal ticketMedio = resposta.get("ticketMedio").decimalValue();

        assertThat(quantidade).isGreaterThanOrEqualTo(1);
        assertThat(faturamento).isPositive();

        BigDecimal ticketEsperado = faturamento.divide(
                BigDecimal.valueOf(quantidade),
                2,
                RoundingMode.HALF_UP);

        assertThat(ticketMedio)
                .isEqualByComparingTo(ticketEsperado);
    }

    @Test
    void relatorioUsaPrimeiroDiaDoMesEHojeComoPeriodoPadrao()
            throws Exception {

        String restaurante = token(
                "restaurante@saborja.com", "senha123");

        long restauranteId = idRestaurante(restaurante, "Pizzaria");

        JsonNode resposta = json.readTree(
                mvc.perform(comToken(
                                get("/api/v1/restaurantes/" + restauranteId
                                        + "/relatorio-vendas"),
                                restaurante))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString());

        LocalDate hoje = LocalDate.now();

        assertThat(resposta.get("inicio").asText())
                .isEqualTo(hoje.withDayOfMonth(1).toString());

        assertThat(resposta.get("fim").asText())
                .isEqualTo(hoje.toString());
    }

    @Test
    void relatorioRejeitaDataInicialPosteriorADataFinal()
            throws Exception {

        String restaurante = token(
                "restaurante@saborja.com", "senha123");

        long restauranteId = idRestaurante(restaurante, "Pizzaria");

        mvc.perform(comToken(
                        get("/api/v1/restaurantes/" + restauranteId
                                + "/relatorio-vendas")
                                .param("inicio", "2026-12-31")
                                .param("fim", "2026-01-01"),
                        restaurante))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void outroRestauranteNaoPodeConsultarRelatorioDaPizzaria()
            throws Exception {

        String restaurante2 = token(
                "restaurante2@saborja.com", "senha123");

        String restaurante1 = token(
                "restaurante@saborja.com", "senha123");

        long idPizzaria = idRestaurante(restaurante1, "Pizzaria");

        mvc.perform(comToken(
                        get("/api/v1/restaurantes/" + idPizzaria
                                + "/relatorio-vendas"),
                        restaurante2))
                .andExpect(status().isForbidden());
    }
}
