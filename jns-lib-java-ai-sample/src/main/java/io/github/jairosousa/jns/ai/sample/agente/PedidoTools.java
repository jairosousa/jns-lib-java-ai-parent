package io.github.jairosousa.jns.ai.sample.agente;

import io.github.jairosousa.jns.ai.sample.pedido.CancelamentoNaoPermitidoException;
import io.github.jairosousa.jns.ai.sample.pedido.CancelamentoService;
import io.github.jairosousa.jns.ai.sample.pedido.NaoEncontradoException;
import io.github.jairosousa.jns.ai.sample.pedido.PedidoResumo;
import io.github.jairosousa.jns.ai.sample.pedido.PedidoService;
import io.github.jairosousa.jns.ai.sample.pedido.ResumoGastosCliente;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Ferramentas que o LLM pode decidir chamar. Cada método {@code @Tool} vira uma definição
 * (nome + descrição + JSON Schema dos parâmetros) enviada ao modelo junto com a pergunta.
 *
 * <p>O modelo NÃO executa nada: ele só responde "quero chamar buscarPedido com id=3". Quem executa
 * é o Spring AI, aqui no nosso processo, e o resultado volta para o modelo como uma nova mensagem.
 *
 * <p>Importante: a descrição é o "prompt" da tool. É por ela que o modelo decide quando e como usá-la.
 *
 * <p>Autorização: o cliente vem do {@link ToolContext}, preenchido pelo nosso código com o usuário logado.
 * Ele não aparece no JSON Schema, então o modelo não vê nem escolhe de quem são os pedidos.
 */
@Component
public class PedidoTools {

    private static final Logger log = LoggerFactory.getLogger(PedidoTools.class);
    private static final String CLIENTE_ID = "clienteId";

    private final PedidoService pedidoService;
    private final CancelamentoService cancelamentoService;

    public PedidoTools(PedidoService pedidoService, CancelamentoService cancelamentoService) {
        this.pedidoService = pedidoService;
        this.cancelamentoService = cancelamentoService;
    }

    /** Contexto que o AgenteService passa em {@code .toolContext(...)}. */
    static Map<String, Object> contextoDo(Long clienteId) {
        return Map.of(CLIENTE_ID, clienteId);
    }

    private static Long clienteLogado(ToolContext contexto) {
        if (contexto.getContext().get(CLIENTE_ID) instanceof Long clienteId) {
            return clienteId;
        }
        throw new IllegalStateException("Tool chamada sem o cliente logado no ToolContext");
    }

    @Tool(description = """
            Busca um pedido do cliente logado pelo número (id) e devolve status, itens, total e data de criação.
            Use quando o usuário mencionar um pedido específico.""")
    public ResultadoBusca buscarPedido(@ToolParam(description = "Número do pedido, por exemplo 3") Long id,
            ToolContext contexto) {
        Long clienteId = clienteLogado(contexto);
        log.info("TOOL buscarPedido(id={}) cliente={}", id, clienteId);
        // Pedido inexistente NÃO lança exceção: devolvemos uma resposta que o modelo entende e explica ao usuário.
        // Pedido de outro cliente dá a mesma resposta.
        return pedidoService.buscar(clienteId, id)
                .map(pedido -> new ResultadoBusca(true, pedido, null))
                .orElseGet(() -> new ResultadoBusca(false, null, "Pedido " + id + " não encontrado"));
    }

    @Tool(description = """
            Lista todos os pedidos do cliente logado, do mais recente para o mais antigo, com status, itens e total.
            Use para perguntas sobre o histórico detalhado ou situação dos pedidos.
            Para o total gasto agrupado por status, use resumoGastosCliente.""")
    public List<PedidoResumo> listarPedidosCliente(ToolContext contexto) {
        Long clienteId = clienteLogado(contexto);
        log.info("TOOL listarPedidosCliente() cliente={}", clienteId);
        return pedidoService.listarPorCliente(clienteId);
    }

    @Tool(description = """
            Calcula em Java o total dos pedidos do cliente logado, agrupado por status, e o totalGasto.
            Use quando perguntarem quanto o cliente gastou ou o total gasto em cada status.
            Para "quanto gastou", responda com totalGasto: ele já soma só os pedidos pagos, enviados
            e entregues. Não some os status por conta própria.""")
    public ResumoGastosCliente resumoGastosCliente(ToolContext contexto) {
        Long clienteId = clienteLogado(contexto);
        log.info("TOOL resumoGastosCliente() cliente={}", clienteId);
        return pedidoService.resumirGastosPorCliente(clienteId);
    }

    @Tool(description = """
            Abre uma solicitação de cancelamento de um pedido do cliente logado. NÃO cancela o pedido:
            o cancelamento só acontece quando o cliente confirma na tela.
            Use quando o cliente pedir para cancelar um pedido específico.""")
    public ResultadoSolicitacao solicitarCancelamento(
            @ToolParam(description = "Número do pedido a cancelar, por exemplo 3") Long id, ToolContext contexto) {
        Long clienteId = clienteLogado(contexto);
        log.info("TOOL solicitarCancelamento(id={}) cliente={}", id, clienteId);
        try {
            cancelamentoService.solicitar(clienteId, id);
            return new ResultadoSolicitacao(true,
                    "Solicitação aberta. O pedido " + id + " ainda NÃO foi cancelado: falta o cliente confirmar na tela.");
        } catch (NaoEncontradoException | CancelamentoNaoPermitidoException e) {
            return new ResultadoSolicitacao(false, e.getMessage());
        }
    }

    /** Resultado explícito: encontrado ou não, com mensagem para o modelo. */
    public record ResultadoBusca(boolean encontrado, PedidoResumo pedido, String mensagem) {
    }

    public record ResultadoSolicitacao(boolean aguardandoConfirmacao, String mensagem) {
    }
}
