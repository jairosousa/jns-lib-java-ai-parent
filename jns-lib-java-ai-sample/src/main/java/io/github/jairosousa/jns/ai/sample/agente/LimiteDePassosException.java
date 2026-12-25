package io.github.jairosousa.jns.ai.sample.agente;

/** O agente passou do limite de {@code spring.ai.tools.limits} e o loop foi interrompido. */
public class LimiteDePassosException extends RuntimeException {

    public LimiteDePassosException(String mensagem) {
        super(mensagem);
    }
}
