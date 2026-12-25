package io.github.jairosousa.jns.ai.sample.agente;

import io.github.jairosousa.jns.ai.sample.pedido.CancelamentoService;
import io.github.jairosousa.jns.ai.sample.pedido.ConfirmacaoPendente;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.model.tool.ToolCallLimitExceededException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Service
public class AgenteService {

    private static final String SYSTEM_AGENTE = """
            Você é o assistente de atendimento de uma loja de informática e atende um cliente já identificado.
            Responda em português do Brasil, de forma curta e objetiva.

            Regras:
            - Para qualquer informação sobre pedidos, use as ferramentas disponíveis. Nunca invente
              número, status, item ou valor de pedido.
            - As ferramentas só mostram os pedidos do cliente que está logado.
            - Se faltar o número do pedido, liste os pedidos do cliente para ele escolher.
            - Você não cancela pedidos: apenas abre a solicitação. Nunca diga que um pedido foi cancelado
              sem ver o status CANCELADO numa ferramenta.
            - Valores em reais no formato R$ 1.234,56.
            - O histórico guarda só o texto da conversa, sem as consultas que você fez às ferramentas.
              Elas aconteceram: não se corrija nem comente a ausência delas. Se precisar de um dado atual, consulte de novo.
            """;

    private final ChatClient chatClient;
    private final PedidoTools pedidoTools;
    private final CancelamentoService cancelamentoService;

    public AgenteService(ChatClient chatClient, ChatMemory memoria, PedidoTools pedidoTools,
            CancelamentoService cancelamentoService) {
        // a memória fica só no agente; o /api/chat continua sem histórico
        this.chatClient = chatClient.mutate()
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(memoria).build())
                .build();
        this.pedidoTools = pedidoTools;
        this.cancelamentoService = cancelamentoService;
    }

    /**
     * Uma chamada aqui pode gerar VÁRIAS chamadas ao LLM: pergunta → modelo pede tool →
     * Spring AI executa → resultado volta ao modelo → ... até o modelo responder em texto.
     * Esse loop é o "agent loop". O limite de voltas está em {@code spring.ai.tools.limits}.
     */
    public Resposta perguntar(Long clienteId, UUID conversaId, String pergunta) {
        Generation resultado = chatClient.prompt()
                .system(SYSTEM_AGENTE)
                .user(pergunta)
                .tools(pedidoTools)
                .toolContext(PedidoTools.contextoDo(clienteId))
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, chaveDaMemoria(clienteId, conversaId)))
                .call()
                .chatResponse()
                .getResult();
        // Ao bater no limite, o Spring AI não lança exceção: devolve um aviso em inglês como se fosse a resposta.
        // Só o finishReason diferencia os dois casos.
        if (ToolCallLimitExceededException.FINISH_REASON.equals(resultado.getMetadata().getFinishReason())) {
            throw new LimiteDePassosException(resultado.getOutput().getText());
        }
        return new Resposta(resultado.getOutput().getText(), cancelamentoService.pendentes(clienteId));
    }

    /**
     * O conversaId vem do navegador, então sozinho não protege nada. Misturado ao cliente logado, o mesmo
     * conversaId leva cada cliente a uma conversa diferente. O resultado é um UUID porque a coluna do
     * Spring AI aceita no máximo 36 caracteres.
     */
    static String chaveDaMemoria(Long clienteId, UUID conversaId) {
        return UUID.nameUUIDFromBytes((clienteId + ":" + conversaId).getBytes(StandardCharsets.UTF_8)).toString();
    }

    public record Resposta(String texto, List<ConfirmacaoPendente> confirmacoesPendentes) {
    }
}
