package br.com.saborja.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** RF12 — API do entregador: cadastro, regras de CPF/placa, disponibilidade e controle de perfil. */
@SpringBootTest
@AutoConfigureMockMvc
class EntregadorApiTest {

    private static final String BASE = "/api/v1/entregadores";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    private String token(String email) throws Exception {
        String corpo = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"senha\":\"senha123\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(corpo).get("token").asText();
    }

    /** Registra um novo usuário ENTREGADOR (sem cadastro profissional) e devolve o token. */
    private String novoEntregador(String email) throws Exception {
        mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Teste\",\"email\":\"" + email
                                + "\",\"senha\":\"senha123\",\"perfil\":\"ENTREGADOR\"}"))
                .andExpect(status().isCreated());
        return token(email);
    }

    private MockHttpServletRequestBuilder comToken(MockHttpServletRequestBuilder req, String token) {
        return req.header(HttpHeaders.AUTHORIZATION, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    @Test
    void endpointsAparecemNoOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/entregadores']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/entregadores/me']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/entregadores/me/disponibilidade']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/entregadores/me/entregas']").exists())
                .andExpect(jsonPath("$.paths['/api/v1/entregadores/disponiveis']").exists());
    }

    @Test
    void cadastroEdicaoEDisponibilidade() throws Exception {
        String t = novoEntregador("ana.entrega@teste.com");

        mvc.perform(comToken(get(BASE + "/me"), t)).andExpect(status().isNotFound());

        mvc.perform(comToken(post(BASE), t).content("{\"cpf\":\"11122233344\",\"veiculo\":\"CARRO\",\"placa\":\"abc-1d23\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.cpf").value("111.222.333-44"))
                .andExpect(jsonPath("$.placa").value("ABC1D23"))
                .andExpect(jsonPath("$.disponivel").value(false));

        // segundo POST do mesmo usuário → 409
        mvc.perform(comToken(post(BASE), t).content("{\"cpf\":\"55566677788\",\"veiculo\":\"MOTO\",\"placa\":\"XYZ9A87\"}"))
                .andExpect(status().isConflict());

        // bicicleta dispensa placa (grava null)
        mvc.perform(comToken(put(BASE + "/me"), t).content("{\"cpf\":\"111.222.333-44\",\"veiculo\":\"BICICLETA\",\"placa\":\"ABC1D23\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.veiculo").value("BICICLETA"))
                .andExpect(jsonPath("$.placa").value(nullValue()));

        mvc.perform(comToken(patch(BASE + "/me/disponibilidade"), t).content("{\"disponivel\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disponivel").value(true));

        mvc.perform(comToken(get(BASE + "/me/entregas"), t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        String dono = token("restaurante@saborja.com");
        mvc.perform(comToken(get(BASE + "/disponiveis"), dono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.cpf == '111.222.333-44')]").exists());
    }

    @Test
    void cpfDuplicadoRetorna409() throws Exception {
        String t = novoEntregador("bia.entrega@teste.com");
        // CPF do entregador de demonstração (123.456.789-00), enviado sem máscara
        mvc.perform(comToken(post(BASE), t).content("{\"cpf\":\"12345678900\",\"veiculo\":\"MOTO\",\"placa\":\"QWE1R23\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void validaCpfEPlacaObrigatoria() throws Exception {
        String t = novoEntregador("caio.entrega@teste.com");
        mvc.perform(comToken(post(BASE), t).content("{\"cpf\":\"123\",\"veiculo\":\"MOTO\",\"placa\":\"QWE1R23\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros.cpf").exists());
        mvc.perform(comToken(post(BASE), t).content("{\"cpf\":\"99988877766\",\"veiculo\":\"MOTO\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void outrosPerfisRecebem403() throws Exception {
        String cliente = token("cliente@saborja.com");
        mvc.perform(comToken(post(BASE), cliente).content("{\"cpf\":\"22233344455\",\"veiculo\":\"MOTO\",\"placa\":\"QWE1R23\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(comToken(get(BASE + "/me"), cliente)).andExpect(status().isForbidden());
        mvc.perform(comToken(get(BASE + "/disponiveis"), cliente)).andExpect(status().isForbidden());

        String entregador = token("entregador@saborja.com");
        mvc.perform(comToken(get(BASE + "/disponiveis"), entregador)).andExpect(status().isForbidden());

        mvc.perform(get(BASE + "/me")).andExpect(status().isUnauthorized());
    }
}
