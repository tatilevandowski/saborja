package br.com.saborja.dto;

public record EnderecoResponse(Long id, String logradouro, String numero, String complemento, String bairro,
                               String cidade, String uf, String cep, Boolean principal, String formatado) {
}
