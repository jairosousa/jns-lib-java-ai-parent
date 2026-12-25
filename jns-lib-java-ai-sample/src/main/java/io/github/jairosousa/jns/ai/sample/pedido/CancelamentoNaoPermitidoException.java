package io.github.jairosousa.jns.ai.sample.pedido;

public class CancelamentoNaoPermitidoException extends RuntimeException {

    public CancelamentoNaoPermitidoException(String mensagem) {
        super(mensagem);
    }
}
