package io.github.jairosousa.jns.ai.sample.agente;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agente")
public class AgenteController {

    private final AgenteService agenteService;

    public AgenteController(AgenteService agenteService) {
        this.agenteService = agenteService;
    }

    @PostMapping
    public RespostaAgente perguntar(@Valid @RequestBody PerguntaAgente pergunta) {
        return new RespostaAgente(agenteService.perguntar(pergunta.pergunta()));
    }

    public record PerguntaAgente(@NotBlank String pergunta) {
    }

    public record RespostaAgente(String resposta) {
    }
}
