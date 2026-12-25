package io.github.jairosousa.jns.ai.sample.agente;

import io.github.jairosousa.jns.ai.sample.pedido.CancelamentoService;
import io.github.jairosousa.jns.ai.sample.pedido.ConfirmacaoPendente;
import io.github.jairosousa.jns.ai.sample.pedido.PedidoResumo;
import io.github.jairosousa.jns.ai.sample.seguranca.ClienteAutenticado;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/agente")
public class AgenteController {

    private final AgenteService agenteService;
    private final CancelamentoService cancelamentoService;

    public AgenteController(AgenteService agenteService, CancelamentoService cancelamentoService) {
        this.agenteService = agenteService;
        this.cancelamentoService = cancelamentoService;
    }

    /** Sem conversaId começa uma conversa nova; para continuar, envie o conversaId da resposta anterior. */
    @PostMapping
    public RespostaAgente perguntar(@AuthenticationPrincipal ClienteAutenticado cliente,
            @Valid @RequestBody PerguntaAgente pergunta) {
        UUID conversaId = pergunta.conversaId() == null ? UUID.randomUUID() : pergunta.conversaId();
        var resposta = agenteService.perguntar(cliente.clienteId(), conversaId, pergunta.pergunta());
        return new RespostaAgente(resposta.texto(), conversaId, resposta.confirmacoesPendentes());
    }

    /** A confirmação humana: é uma requisição do cliente, não passa pelo LLM. */
    @PostMapping("/confirmacoes/{id}")
    public PedidoResumo confirmar(@AuthenticationPrincipal ClienteAutenticado cliente, @PathVariable UUID id) {
        return cancelamentoService.confirmar(cliente.clienteId(), id);
    }

    @DeleteMapping("/confirmacoes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recusar(@AuthenticationPrincipal ClienteAutenticado cliente, @PathVariable UUID id) {
        cancelamentoService.recusar(cliente.clienteId(), id);
    }

    public record PerguntaAgente(@NotBlank String pergunta, UUID conversaId) {
    }

    public record RespostaAgente(String resposta, UUID conversaId, List<ConfirmacaoPendente> confirmacoesPendentes) {
    }
}
