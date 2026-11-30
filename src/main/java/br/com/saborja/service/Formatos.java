package br.com.saborja.service;

/** Normaliza documentos para o formato gravado no banco (CEP 00000-000, CNPJ e CPF com máscara). */
final class Formatos {

    private Formatos() {
    }

    static String cep(String valor) {
        String d = digitos(valor);
        return d.length() == 8 ? d.substring(0, 5) + "-" + d.substring(5) : valor;
    }

    static String cnpj(String valor) {
        String d = digitos(valor);
        return d.length() == 14
                ? "%s.%s.%s/%s-%s".formatted(d.substring(0, 2), d.substring(2, 5), d.substring(5, 8),
                d.substring(8, 12), d.substring(12))
                : valor;
    }

    static String cpf(String valor) {
        String d = digitos(valor);
        return d.length() == 11
                ? "%s.%s.%s-%s".formatted(d.substring(0, 3), d.substring(3, 6), d.substring(6, 9), d.substring(9))
                : valor;
    }

    static String vazioParaNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    private static String digitos(String valor) {
        return valor == null ? "" : valor.replaceAll("\\D", "");
    }
}
