package io.github.jairosousa.jns.ai.sample.pedido;

/** Usada também para o que é de outro cliente: dizer "não é seu" já revelaria que existe. */
public class NaoEncontradoException extends RuntimeException {

    public NaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
