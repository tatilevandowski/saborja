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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** RF02 e RF05 — administração de categorias e de contas de usuário. */
@SpringBootTest
@AutoConfigureMockMvc
class AdministracaoApiTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private ResultActions login(String email) throws Exception {
        return mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"senha123\"}"));
    }

    private String token(String email) throws Exception {
        return ler(login(email).andExpect(status().isOk())).get("token").asText();
    }

    private long registrar(String email, String perfil) throws Exception {
        return ler(mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Teste\",\"email\":\"" + email + "\",\"senha\":\"senha123\",\"perfil\":\"" + perfil + "\"}"))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private JsonNode ler(ResultActions r) throws Exception {
        return json.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder req, String token) {
        return req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    @Test
    void escritaDeCategoriasExigeAdmin() throws Exception {
        String corpo = "{\"nome\":\"Árabe\"}";
        mvc.perform(post("/api/v1/categorias").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isUnauthorized());
        mvc.perform(comToken(post("/api/v1/categorias"), token("cliente@saborja.com")).content(corpo))
                .andExpect(status().isForbidden());
        String dono = token("restaurante@saborja.com");
        mvc.perform(comToken(post("/api/v1/categorias"), dono).content(corpo)).andExpect(status().isForbidden());
        mvc.perform(comToken(put("/api/v1/categorias/1"), dono).content(corpo)).andExpect(status().isForbidden());
        mvc.perform(comToken(delete("/api/v1/categorias/1"), dono)).andExpect(status().isForbidden());
    }

    @Test
    void validaCamposEImpedeNomeDeOutraCategoria() throws Exception {
        String admin = token("admin@saborja.com");
        mvc.perform(comToken(post("/api/v1/categorias"), admin).content("{\"nome\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.nome").exists());

        long id = ler(mvc.perform(comToken(post("/api/v1/categorias"), admin).content("{\"nome\":\"Mexicana\"}"))
                .andExpect(status().isCreated())).get("id").asLong();
        mvc.perform(comToken(put("/api/v1/categorias/" + id), admin).content("{\"nome\":\"JAPONESA\"}"))
                .andExpect(status().isConflict());
        // manter o próprio nome (mudando só maiúsculas) é permitido
        mvc.perform(comToken(put("/api/v1/categorias/" + id), admin).content("{\"nome\":\"MEXICANA\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void excluirCategoriaDesvinculaDosRestaurantes() throws Exception {
        String admin = token("admin@saborja.com");
        long categoria = ler(mvc.perform(comToken(post("/api/v1/categorias"), admin).content("{\"nome\":\"Peruana\"}"))
                .andExpect(status().isCreated())).get("id").asLong();

        registrar("dono.peruano@teste.com", "RESTAURANTE");
        String dono = token("dono.peruano@teste.com");
        String restaurante = """
                {"nomeFantasia":"Cevicheria Teste","cnpj":"11.222.333/0001-81","taxaEntrega":5.00,
                 "tempoMedioPreparoMin":30,"categoriaIds":[%d],
                 "endereco":{"logradouro":"Rua Lima","numero":"1","bairro":"Centro","cidade":"Jaraguá do Sul",
                             "uf":"SC","cep":"89251000"}}
                """.formatted(categoria);
        long rid = ler(mvc.perform(comToken(post("/api/v1/restaurantes"), dono).content(restaurante))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categorias[0].id").value((int) categoria))).get("id").asLong();

        mvc.perform(comToken(delete("/api/v1/categorias/" + categoria), admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/categorias/" + categoria)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/restaurantes/" + rid))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categorias").isEmpty());
    }

    @Test
    void adminListaEConsultaUsuarios() throws Exception {
        String admin = token("admin@saborja.com");
        mvc.perform(comToken(get("/api/v1/usuarios?size=2&page=0"), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conteudo.length()").value(2))
                .andExpect(jsonPath("$.tamanho").value(2))
                .andExpect(jsonPath("$.totalElementos").isNumber())
                .andExpect(jsonPath("$.conteudo[0].senhaHash").doesNotExist());

        long id = registrar("consulta.admin@teste.com", "CLIENTE");
        mvc.perform(comToken(get("/api/v1/usuarios/" + id), admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("consulta.admin@teste.com"))
                .andExpect(jsonPath("$.ativo").value(true));

        String cliente = token("cliente@saborja.com");
        mvc.perform(comToken(get("/api/v1/usuarios"), cliente)).andExpect(status().isForbidden());
        mvc.perform(comToken(patch("/api/v1/usuarios/" + id + "/ativacao"), cliente).content("{\"ativo\":false}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void usuarioDesativadoPerdeAcessoEPodeSerReativado() throws Exception {
        String admin = token("admin@saborja.com");
        long id = registrar("desativado@teste.com", "CLIENTE");
        String tokenAntigo = token("desativado@teste.com");

        mvc.perform(comToken(patch("/api/v1/usuarios/" + id + "/ativacao"), admin).content("{\"ativo\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));

        login("desativado@teste.com").andExpect(status().isUnauthorized());
        mvc.perform(comToken(get("/api/v1/usuarios/me"), tokenAntigo)).andExpect(status().isUnauthorized());

        mvc.perform(comToken(patch("/api/v1/usuarios/" + id + "/ativacao"), admin).content("{\"ativo\":true}"))
                .andExpect(jsonPath("$.ativo").value(true));
        login("desativado@teste.com").andExpect(status().isOk());

        // DELETE = exclusão lógica
        mvc.perform(comToken(delete("/api/v1/usuarios/" + id), admin)).andExpect(status().isNoContent());
        mvc.perform(comToken(get("/api/v1/usuarios/" + id), admin)).andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void adminNaoPodeDesativarAPropriaConta() throws Exception {
        String admin = token("admin@saborja.com");
        long meuId = ler(mvc.perform(comToken(get("/api/v1/usuarios/me"), admin))).get("id").asLong();
        mvc.perform(comToken(patch("/api/v1/usuarios/" + meuId + "/ativacao"), admin).content("{\"ativo\":false}"))
                .andExpect(status().isConflict());
        mvc.perform(comToken(delete("/api/v1/usuarios/" + meuId), admin)).andExpect(status().isConflict());
        login("admin@saborja.com").andExpect(status().isOk());
    }
}
