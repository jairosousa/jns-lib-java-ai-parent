package io.github.jairosousa.jns.ai.sample.config;

import io.github.jairosousa.jns.ai.sample.agente.LimiteDePassosException;
import io.github.jairosousa.jns.ai.sample.pedido.CancelamentoNaoPermitidoException;
import io.github.jairosousa.jns.ai.sample.pedido.NaoEncontradoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class TratamentoDeErros {

    private static final Logger log = LoggerFactory.getLogger(TratamentoDeErros.class);

    @ExceptionHandler
    ProblemDetail naoEncontrado(NaoEncontradoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail cancelamentoNaoPermitido(CancelamentoNaoPermitidoException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail limiteDePassos(LimiteDePassosException e) {
        log.warn("Agente interrompido: {}", e.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT,
                "Não consegui concluir em um número razoável de passos. Tente uma pergunta mais específica.");
    }
}
