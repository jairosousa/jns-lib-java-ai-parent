package io.github.jairosousa.jns.ai.sample.agente;

import io.github.jairosousa.jns.ai.sample.pedido.PedidoResumo;
import io.github.jairosousa.jns.ai.sample.pedido.PedidoService;
import io.github.jairosousa.jns.ai.sample.pedido.ResumoGastosCliente;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Ferramentas que o LLM pode decidir chamar. Cada método {@code @Tool} vira uma definição
 * (nome + descrição + JSON Schema dos parâmetros) enviada ao modelo junto com a pergunta.
 *
 * <p>O modelo NÃO executa nada: ele só responde "quero chamar buscarPedido com id=3". Quem executa
 * é o Spring AI, aqui no nosso processo, e o resultado volta para o modelo como uma nova mensagem.
 *
 * <p>Importante: a descrição é o "prompt" da tool. É por ela que o modelo decide quando e como usá-la.
 */
@Component
public class PedidoTools {

    private static final Logger log = LoggerFactory.getLogger(PedidoTools.class);

    private final PedidoService pedidoService;

    public PedidoTools(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @Tool(description = """
            Busca um pedido pelo número (id) e devolve cliente, status, itens, total e data de criação.
            Use quando o usuário mencionar um pedido específico.""")
    public ResultadoBusca buscarPedido(@ToolParam(description = "Número do pedido, por exemplo 3") Long id) {
        log.info("TOOL buscarPedido(id={})", id);
        // Pedido inexistente NÃO lança exceção: devolvemos uma resposta que o modelo entende e explica ao usuário
        return pedidoService.buscar(id)
                .map(pedido -> new ResultadoBusca(true, pedido, null))
                .orElseGet(() -> new ResultadoBusca(false, null, "Pedido " + id + " não encontrado"));
    }

    @Tool(description = """
            Lista todos os pedidos de um cliente, do mais recente para o mais antigo, com status, itens e total.
            Use para perguntas sobre o histórico detalhado ou situação dos pedidos de um cliente.
            Para o total gasto agrupado por status, use resumoGastosCliente.""")
    public List<PedidoResumo> listarPedidosCliente(
            @ToolParam(description = "Identificador numérico do cliente, por exemplo 1") Long clienteId) {
        log.info("TOOL listarPedidosCliente(clienteId={})", clienteId);
        return pedidoService.listarPorCliente(clienteId);
    }

    @Tool(description = """
            Calcula em Java o total dos pedidos de um cliente, agrupado por status, e o totalGasto.
            Use quando perguntarem quanto o cliente gastou ou o total gasto em cada status.
            Para "quanto gastou", responda com totalGasto: ele já soma só os pedidos pagos, enviados
            e entregues. Não some os status por conta própria.""")
    public ResumoGastosCliente resumoGastosCliente(
            @ToolParam(description = "Identificador numérico do cliente, por exemplo 1") Long clienteId) {
        log.info("TOOL resumoGastosCliente(clienteId={})", clienteId);
        return pedidoService.resumirGastosPorCliente(clienteId);
    }

    /** Resultado explícito: encontrado ou não, com mensagem para o modelo. */
    public record ResultadoBusca(boolean encontrado, PedidoResumo pedido, String mensagem) {
    }


}
