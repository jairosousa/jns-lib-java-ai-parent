package io.github.jairosousa.jns.ai.sample.agente;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
public class AgenteService {

    private static final String SYSTEM_AGENTE = """
            Você é o assistente de atendimento de uma loja de informática.
            Responda em português do Brasil, de forma curta e objetiva.

            Regras:
            - Para qualquer informação sobre pedidos, use as ferramentas disponíveis. Nunca invente
              número, status, item ou valor de pedido.
            - Se faltar o número do pedido ou do cliente, peça ao usuário.
            - Valores em reais no formato R$ 1.234,56.
            """;

    private final ChatClient chatClient;
    private final PedidoTools pedidoTools;

    public AgenteService(ChatClient chatClient, PedidoTools pedidoTools) {
        this.chatClient = chatClient;
        this.pedidoTools = pedidoTools;
    }

    /**
     * Uma chamada aqui pode gerar VÁRIAS chamadas ao LLM: pergunta → modelo pede tool →
     * Spring AI executa → resultado volta ao modelo → ... até o modelo responder em texto.
     * Esse loop é o "agent loop".
     */
    public String perguntar(String pergunta) {
        return chatClient.prompt()
                .system(SYSTEM_AGENTE)
                .user(pergunta)
                .tools(pedidoTools)
                .call()
                .content();
    }
}
