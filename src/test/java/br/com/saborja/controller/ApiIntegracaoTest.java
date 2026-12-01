package br.com.saborja.controller;

import br.com.saborja.repository.EntregadorRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Testes de ponta a ponta da API REST (perfil dev, H2 com dados de demonstração):
 * autenticação JWT, RBAC, CRUD de produtos e endereços, fluxo de pedido e formato de erro RFC 9457.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegracaoTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EntregadorRepository entregadores;

    // ---------- utilitários ----------

    private String token(String email) throws Exception {
        MvcResult r = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"senha123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return ler(r).get("token").asText();
    }

    private MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder req, String token) {
        return req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private JsonNode ler(MvcResult r) throws Exception {
        return json.readTree(r.getResponse().getContentAsString());
    }

    private long idPizzaria(String tokenRestaurante) throws Exception {
        JsonNode meus = ler(mvc.perform(comToken(get("/api/v1/restaurantes/meus"), tokenRestaurante))
                .andExpect(status().isOk()).andReturn());
        for (JsonNode r : meus) {
            if (r.get("nomeFantasia").asText().startsWith("Pizzaria")) {
                return r.get("id").asLong();
            }
        }
        throw new AssertionError("Pizzaria de demonstração não encontrada");
    }

    // ---------- testes ----------

    @Test
    void swaggerEOpenApiEstaoDisponiveis() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/categorias']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/pedidos']").exists());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
    }

    @Test
    void loginInvalidoRetorna401EmFormatoProblemDetails() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"cliente@saborja.com\",\"senha\":\"errada\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
        mvc.perform(get("/api/v1/usuarios/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void registroValidaCamposEBloqueiaEmailDuplicado() throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"\",\"email\":\"invalido\",\"senha\":\"123\",\"perfil\":\"CLIENTE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.email").exists())
                .andExpect(jsonPath("$.erros.senha").exists());

        String novo = "{\"nome\":\"Bruno\",\"email\":\"bruno@teste.com\",\"senha\":\"senha123\",\"perfil\":\"CLIENTE\"}";
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON).content(novo))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON).content(novo))
                .andExpect(status().isConflict());
    }

    @Test
    void crudCompletoDeCategoriasComControleDePerfil() throws Exception {
        String admin = token("admin@saborja.com");
        String cliente = token("cliente@saborja.com");
        String corpo = "{\"nome\":\"Vegana\",\"descricao\":\"Sem ingredientes de origem animal\"}";

        mvc.perform(post("/api/v1/categorias").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnauthorized());
        mvc.perform(comToken(post("/api/v1/categorias"), cliente).content(corpo))
                .andExpect(status().isForbidden());

        MvcResult criada = mvc.perform(comToken(post("/api/v1/categorias"), admin).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andReturn();
        long id = ler(criada).get("id").asLong();

        mvc.perform(get("/api/v1/categorias/" + id)).andExpect(jsonPath("$.nome").value("Vegana"));
        mvc.perform(comToken(put("/api/v1/categorias/" + id), admin)
                        .content("{\"nome\":\"Vegana e Vegetariana\",\"descricao\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Vegana e Vegetariana"));
        mvc.perform(comToken(post("/api/v1/categorias"), admin).content("{\"nome\":\"pizza\"}"))
                .andExpect(status().isConflict());
        mvc.perform(comToken(delete("/api/v1/categorias/" + id), admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/categorias/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void crudCompletoDeProdutosRespeitaDonoDoRestaurante() throws Exception {
        String dono = token("restaurante@saborja.com");
        String outroDono = token("restaurante2@saborja.com");
        long pizzaria = idPizzaria(dono);
        String base = "/api/v1/restaurantes/" + pizzaria + "/produtos";
        String corpo = "{\"nome\":\"Pizza Portuguesa\",\"descricao\":\"Presunto, ovo e cebola\",\"preco\":55.90}";

        mvc.perform(comToken(post(base), outroDono).content(corpo)).andExpect(status().isForbidden());

        long id = ler(mvc.perform(comToken(post(base), dono).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.disponivel").value(true))
                .andReturn()).get("id").asLong();

        mvc.perform(comToken(put(base + "/" + id), dono)
                        .content("{\"nome\":\"Pizza Portuguesa G\",\"preco\":61.50,\"disponivel\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.preco").value(61.50));
        mvc.perform(comToken(patch(base + "/" + id + "/disponibilidade"), dono).content("{\"disponivel\":false}"))
                .andExpect(jsonPath("$.disponivel").value(false));

        String publico = mvc.perform(get(base)).andReturn().getResponse().getContentAsString();
        assertThat(publico).doesNotContain("Pizza Portuguesa G");
        String completo = mvc.perform(comToken(get(base + "?incluirIndisponiveis=true"), dono))
                .andReturn().getResponse().getContentAsString();
        assertThat(completo).contains("Pizza Portuguesa G");

        mvc.perform(comToken(delete(base + "/" + id), dono)).andExpect(status().isNoContent());
        mvc.perform(get(base + "/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void fluxoCompletoDoPedidoAteAvaliacao() throws Exception {
        String cliente = token("cliente@saborja.com");
        String dono = token("restaurante@saborja.com");
        String entregador = token("entregador@saborja.com");
        long pizzaria = idPizzaria(dono);

        long produto = ler(mvc.perform(get("/api/v1/restaurantes/" + pizzaria + "/produtos")).andReturn())
                .get(0).get("id").asLong();
        long endereco = ler(mvc.perform(comToken(get("/api/v1/enderecos"), cliente)).andReturn())
                .get(0).get("id").asLong();
        long entregadorId = entregadores.findByCpf("123.456.789-00").orElseThrow().getId();

        String pedidoJson = """
                {"restauranteId": %d, "enderecoEntregaId": %d, "formaPagamento": "PIX",
                 "itens": [{"produtoId": %d, "quantidade": 2}]}
                """.formatted(pizzaria, endereco, produto);
        JsonNode pedido = ler(mvc.perform(comToken(post("/api/v1/pedidos"), cliente).content(pedidoJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CRIADO"))
                .andExpect(jsonPath("$.pagamento.status").value("PENDENTE"))
                .andReturn());
        long id = pedido.get("id").asLong();
        assertThat(pedido.get("valorTotal").decimalValue())
                .isEqualByComparingTo(pedido.get("subtotal").decimalValue().add(pedido.get("taxaEntrega").decimalValue()));
        String url = "/api/v1/pedidos/" + id;

        // não confirma sem pagamento aprovado (RF11)
        mvc.perform(comToken(patch(url + "/status"), dono).content("{\"status\":\"CONFIRMADO\"}"))
                .andExpect(status().isConflict());
        mvc.perform(comToken(patch(url + "/pagamento"), cliente).content("{\"status\":\"APROVADO\"}"))
                .andExpect(jsonPath("$.pagamento.status").value("APROVADO"));
        // cliente não avança status
        mvc.perform(comToken(patch(url + "/status"), cliente).content("{\"status\":\"CONFIRMADO\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(comToken(patch(url + "/status"), dono).content("{\"status\":\"CONFIRMADO\"}"))
                .andExpect(jsonPath("$.status").value("CONFIRMADO"));
        // fora de ordem (RF09)
        mvc.perform(comToken(patch(url + "/status"), dono).content("{\"status\":\"ENTREGUE\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(comToken(patch(url + "/status"), dono).content("{\"status\":\"SAIU_PARA_ENTREGA\"}"))
                .andExpect(status().isConflict());
        mvc.perform(comToken(patch(url + "/status"), dono).content("{\"status\":\"EM_PREPARO\"}"))
                .andExpect(jsonPath("$.status").value("EM_PREPARO"));
        mvc.perform(comToken(patch(url + "/entregador"), dono).content("{\"entregadorId\":" + entregadorId + "}"))
                .andExpect(jsonPath("$.entregadorId").value((int) entregadorId));
        mvc.perform(comToken(patch(url + "/status"), entregador).content("{\"status\":\"SAIU_PARA_ENTREGA\"}"))
                .andExpect(jsonPath("$.status").value("SAIU_PARA_ENTREGA"));
        // cancelamento bloqueado após a saída (RF10)
        mvc.perform(comToken(post(url + "/cancelamento"), cliente)).andExpect(status().isConflict());
        mvc.perform(comToken(patch(url + "/status"), entregador).content("{\"status\":\"ENTREGUE\"}"))
                .andExpect(jsonPath("$.status").value("ENTREGUE"));

        // avaliação única (RF13)
        mvc.perform(comToken(post(url + "/avaliacao"), cliente).content("{\"nota\":4,\"comentario\":\"Muito bom\"}"))
                .andExpect(status().isCreated());
        mvc.perform(comToken(post(url + "/avaliacao"), cliente).content("{\"nota\":5}"))
                .andExpect(status().isConflict());

        mvc.perform(comToken(get("/api/v1/pedidos"), cliente))
                .andExpect(jsonPath("$.conteudo[0].id").value((int) id));
    }

    @Test
    void cancelamentoEstornaPagamentoAprovado() throws Exception {
        String cliente = token("cliente@saborja.com");
        String dono = token("restaurante@saborja.com");
        long pizzaria = idPizzaria(dono);
        long produto = ler(mvc.perform(get("/api/v1/restaurantes/" + pizzaria + "/produtos")).andReturn())
                .get(0).get("id").asLong();
        long endereco = ler(mvc.perform(comToken(get("/api/v1/enderecos"), cliente)).andReturn())
                .get(0).get("id").asLong();

        String pedidoJson = """
                {"restauranteId": %d, "enderecoEntregaId": %d, "formaPagamento": "CARTAO_CREDITO",
                 "itens": [{"produtoId": %d, "quantidade": 1}]}
                """.formatted(pizzaria, endereco, produto);
        long id = ler(mvc.perform(comToken(post("/api/v1/pedidos"), cliente).content(pedidoJson)).andReturn())
                .get("id").asLong();
        mvc.perform(comToken(patch("/api/v1/pedidos/" + id + "/pagamento"), cliente).content("{\"status\":\"APROVADO\"}"));
        mvc.perform(comToken(post("/api/v1/pedidos/" + id + "/cancelamento"), cliente))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"))
                .andExpect(jsonPath("$.pagamento.status").value("ESTORNADO"));
    }

    @Test
    void crudDeEnderecosIsolaDadosDeCadaCliente() throws Exception {
        String cliente = token("cliente@saborja.com");
        String corpo = """
                {"logradouro":"Rua Teste","numero":"10","bairro":"Centro","cidade":"Jaraguá do Sul",
                 "uf":"sc","cep":"89251000"}
                """;
        JsonNode criado = ler(mvc.perform(comToken(post("/api/v1/enderecos"), cliente).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cep").value("89251-000"))
                .andExpect(jsonPath("$.uf").value("SC"))
                .andReturn());
        long id = criado.get("id").asLong();

        // outro usuário não enxerga o endereço
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Lia\",\"email\":\"lia@teste.com\",\"senha\":\"senha123\",\"perfil\":\"CLIENTE\"}"));
        String outro = ler(mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"lia@teste.com\",\"senha\":\"senha123\"}")).andReturn()).get("token").asText();
        mvc.perform(comToken(get("/api/v1/enderecos/" + id), outro)).andExpect(status().isNotFound());

        mvc.perform(comToken(put("/api/v1/enderecos/" + id), cliente).content(corpo.replace("\"10\"", "\"20\"")))
                .andExpect(jsonPath("$.numero").value("20"));
        mvc.perform(comToken(delete("/api/v1/enderecos/" + id), cliente)).andExpect(status().isNoContent());
        mvc.perform(comToken(get("/api/v1/enderecos/" + id), cliente)).andExpect(status().isNotFound());
    }
}
