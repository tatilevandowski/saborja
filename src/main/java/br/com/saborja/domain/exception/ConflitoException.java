package br.com.saborja.domain.exception;

/** Lançada quando a operação conflita com dados já existentes, ex.: e-mail duplicado (HTTP 409). */
public class ConflitoException extends RuntimeException {

    public ConflitoException(String mensagem) {
        super(mensagem);
    }
}
