package br.com.saborja.domain.exception;

/** Lançada quando um recurso solicitado não existe (HTTP 404). */
public class RecursoNaoEncontradoException extends RuntimeException {

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }

    public static RecursoNaoEncontradoException de(String recurso, Long id) {
        return new RecursoNaoEncontradoException("%s com id %d não encontrado(a).".formatted(recurso, id));
    }
}
