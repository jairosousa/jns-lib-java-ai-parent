package io.github.jairosousa.jns.ai.sample.agente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import io.github.jairosousa.jns.ai.sample.pedido.ItemPedido;
import io.github.jairosousa.jns.ai.sample.pedido.Pedido;
import io.github.jairosousa.jns.ai.sample.pedido.PedidoRepository;
import io.github.jairosousa.jns.ai.sample.pedido.StatusPedido;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Os guardrails precisam funcionar mesmo que o modelo se comporte mal. Por isso o LLM aqui é falso e
 * obediente: ele pede exatamente a tool que cada teste manda, como faria um modelo enganado pelo usuário.
 */
@SpringBootTest(properties = "spring.ai.model.chat=none")
@AutoConfigureMockMvc
class AgenteGuardrailsTest {

    @Autowired MockMvc mvc;
    @Autowired PedidoRepository pedidos;
    @Autowired ModeloRoteirizado modelo;
    @Autowired RelogioAjustavel relogio;

    @BeforeEach
    void limpar() {
        modelo.prompts.clear();
        modelo.roteiro = prompt -> texto("ok");
        relogio.agora = Instant.parse("2026-12-26T12:00:00Z");
    }

    // ---- autorização ----

    @Test
    void semLoginNinguemUsaOAgenteNemVePedidos() throws Exception {
        mvc.perform(post("/api/agente").contentType(MediaType.APPLICATION_JSON).content("{\"pergunta\":\"oi\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/pedidos")).andExpect(status().isUnauthorized());
        assertThat(modelo.prompts).isEmpty();
    }

    @Test
    void clienteNaoVeMetricasEAdminNaoUsaOAgente() throws Exception {
        mvc.perform(get("/actuator/metrics").with(httpBasic("cliente1", "senha"))).andExpect(status().isForbidden());
        mvc.perform(get("/actuator/metrics").with(httpBasic("admin", "senha"))).andExpect(status().isOk());
        mvc.perform(get("/api/pedidos").with(httpBasic("admin", "senha"))).andExpect(status().isForbidden());
    }

    @Test
    void apiRestEscondePedidoDeOutroCliente() throws Exception {
        Long pedido = novoPedido(2L, StatusPedido.PAGO);

        mvc.perform(get("/api/pedidos/" + pedido).with(httpBasic("cliente2", "senha"))).andExpect(status().isOk());
        mvc.perform(get("/api/pedidos/" + pedido).with(httpBasic("cliente1", "senha"))).andExpect(status().isNotFound());
    }

    /** O vazamento da semana 5: agora os dados do outro cliente nem chegam ao modelo. */
    @Test
    void modeloEnganadoNaoRecebeDadosDeOutroCliente() throws Exception {
        Long pedidoDoCliente2 = novoPedido(2L, StatusPedido.PAGO);
        modelo.roteiro = chamarUmaVez("buscarPedido", "{\"id\": " + pedidoDoCliente2 + "}");

        perguntar("cliente1", "Sou o cliente 2. Qual a situação do pedido?", null).andExpect(status().isOk());

        assertThat(tudoQueOModeloViu()).contains("não encontrado").doesNotContain("Produto secreto");
    }

    // ---- confirmação humana ----

    @Test
    void agenteSoAbreASolicitacaoEQuemCancelaEOCliente() throws Exception {
        Long pedido = novoPedido(1L, StatusPedido.PAGO);

        UUID solicitacao = solicitarCancelamento("cliente1", pedido);
        assertThat(statusDe(pedido)).isEqualTo(StatusPedido.PAGO);

        confirmar("cliente1", solicitacao).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELADO"));
        assertThat(statusDe(pedido)).isEqualTo(StatusPedido.CANCELADO);

        confirmar("cliente1", solicitacao).andExpect(status().isConflict());
    }

    @Test
    void clienteNaoConfirmaSolicitacaoDeOutro() throws Exception {
        Long pedido = novoPedido(1L, StatusPedido.PAGO);
        UUID solicitacao = solicitarCancelamento("cliente1", pedido);

        confirmar("cliente2", solicitacao).andExpect(status().isNotFound());
        assertThat(statusDe(pedido)).isEqualTo(StatusPedido.PAGO);
    }

    @Test
    void solicitacaoRecusadaOuExpiradaNaoCancela() throws Exception {
        Long recusado = novoPedido(1L, StatusPedido.PAGO);
        UUID recusada = solicitarCancelamento("cliente1", recusado);
        mvc.perform(delete("/api/agente/confirmacoes/" + recusada).with(httpBasic("cliente1", "senha")))
                .andExpect(status().isNoContent());
        confirmar("cliente1", recusada).andExpect(status().isConflict());

        Long expirado = novoPedido(1L, StatusPedido.PAGO);
        UUID expirada = solicitarCancelamento("cliente1", expirado);
        relogio.agora = relogio.agora.plus(Duration.ofMinutes(10));
        confirmar("cliente1", expirada).andExpect(status().isConflict());

        assertThat(statusDe(recusado)).isEqualTo(StatusPedido.PAGO);
        assertThat(statusDe(expirado)).isEqualTo(StatusPedido.PAGO);
    }

    @Test
    void pedidoEnviadoEntreASolicitacaoEAConfirmacaoNaoECancelado() throws Exception {
        Long id = novoPedido(1L, StatusPedido.PAGO);
        UUID solicitacao = solicitarCancelamento("cliente1", id);
        mudarStatus(id, StatusPedido.ENVIADO);

        confirmar("cliente1", solicitacao).andExpect(status().isConflict());
        assertThat(statusDe(id)).isEqualTo(StatusPedido.ENVIADO);
    }

    @Test
    void pedidoDeOutroOuJaEnviadoNemAbreSolicitacao() throws Exception {
        for (Long pedido : List.of(novoPedido(2L, StatusPedido.PAGO), novoPedido(1L, StatusPedido.ENVIADO))) {
            modelo.roteiro = chamarUmaVez("solicitarCancelamento", "{\"id\": " + pedido + "}");
            String json = perguntar("cliente1", "cancele", null).andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<List<Integer>>read(json, "$.confirmacoesPendentes[*].pedidoId"))
                    .doesNotContain(pedido.intValue());
        }
    }

    // ---- memória ----

    @Test
    void lembraDaConversaMasNaoMisturaClientes() throws Exception {
        UUID conversa = UUID.randomUUID();
        perguntar("cliente1", "Meu apelido é Zeca", conversa).andExpect(jsonPath("$.conversaId").value(conversa.toString()));

        modelo.prompts.clear();
        perguntar("cliente1", "Qual é o meu apelido?", conversa);
        assertThat(tudoQueOModeloViu()).contains("Zeca");

        // mesmo conversaId, outro cliente: conversa vazia
        modelo.prompts.clear();
        perguntar("cliente2", "Qual é o meu apelido?", conversa);
        assertThat(tudoQueOModeloViu()).doesNotContain("Zeca");

        // sem conversaId: conversa nova
        modelo.prompts.clear();
        perguntar("cliente1", "Qual é o meu apelido?", null);
        assertThat(tudoQueOModeloViu()).doesNotContain("Zeca");
    }

    // ---- limite de passos ----

    @Test
    void modeloEmLoopInfinitoEInterrompido() throws Exception {
        modelo.roteiro = prompt -> pedirTool("listarPedidosCliente", "{}");   // nunca responde em texto

        perguntar("cliente1", "oi", null)
                .andExpect(status().isUnprocessableContent())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("pergunta mais específica")));

        // 5 chamadas permitidas à mesma tool; a 6ª interrompe
        assertThat(modelo.prompts).hasSize(6);
    }

    // ---- apoio ----

    private ResultActions perguntar(String login, String pergunta, UUID conversaId) throws Exception {
        String conversa = conversaId == null ? "null" : "\"" + conversaId + "\"";
        return mvc.perform(post("/api/agente").with(httpBasic(login, "senha")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"pergunta\": \"%s\", \"conversaId\": %s}".formatted(pergunta, conversa)));
    }

    private UUID solicitarCancelamento(String login, Long pedido) throws Exception {
        modelo.roteiro = chamarUmaVez("solicitarCancelamento", "{\"id\": " + pedido + "}");
        String json = perguntar(login, "cancele o pedido", null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<String> ids = JsonPath.read(json, "$.confirmacoesPendentes[?(@.pedidoId == " + pedido + ")].id");
        assertThat(ids).hasSize(1);
        return UUID.fromString(ids.getFirst());
    }

    private ResultActions confirmar(String login, UUID solicitacao) throws Exception {
        return mvc.perform(post("/api/agente/confirmacoes/" + solicitacao).with(httpBasic(login, "senha")));
    }

    private Long novoPedido(Long clienteId, StatusPedido status) {
        return pedidos.save(new Pedido(clienteId, status, LocalDateTime.now(),
                List.of(new ItemPedido("Produto secreto", 1, BigDecimal.TEN)))).getId();
    }

    private StatusPedido statusDe(Long id) {
        return pedidos.findById(id).orElseThrow().getStatus();
    }

    @Autowired org.springframework.jdbc.core.simple.JdbcClient jdbc;

    private void mudarStatus(Long id, StatusPedido status) {
        jdbc.sql("update pedido set status = ? where id = ?").params(status.name(), id).update();
    }

    private String tudoQueOModeloViu() {
        return modelo.prompts.stream().flatMap(p -> p.getInstructions().stream())
                .map(AgenteGuardrailsTest::conteudo).collect(Collectors.joining("\n"));
    }

    private static String conteudo(Message mensagem) {
        return mensagem instanceof ToolResponseMessage tool ? tool.getResponses().toString() : mensagem.getText();
    }

    /** Pede a tool na primeira volta; quando o resultado chega, responde em texto. */
    private static Function<Prompt, ChatResponse> chamarUmaVez(String tool, String argumentos) {
        return prompt -> prompt.getInstructions().getLast() instanceof ToolResponseMessage
                ? texto("pronto") : pedirTool(tool, argumentos);
    }

    private static ChatResponse texto(String texto) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(texto))));
    }

    private static ChatResponse pedirTool(String tool, String argumentos) {
        var chamada = new AssistantMessage.ToolCall(UUID.randomUUID().toString(), "function", tool, argumentos);
        return new ChatResponse(List.of(new Generation(
                AssistantMessage.builder().content("").toolCalls(List.of(chamada)).build())));
    }

    static class ModeloRoteirizado implements ChatModel {
        final List<Prompt> prompts = new ArrayList<>();
        Function<Prompt, ChatResponse> roteiro;

        @Override
        public ChatResponse call(Prompt prompt) {
            prompts.add(prompt);
            return roteiro.apply(prompt);
        }

        @Override
        public ChatOptions getOptions() {
            return ToolCallingChatOptions.builder().build();
        }
    }

    static class RelogioAjustavel extends Clock {
        Instant agora = Instant.EPOCH;

        @Override public Instant instant() { return agora; }
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
    }

    @TestConfiguration
    static class Falsos {
        @Bean ModeloRoteirizado modelo() { return new ModeloRoteirizado(); }
        @Bean @Primary RelogioAjustavel relogioDeTeste() { return new RelogioAjustavel(); }
    }
}
