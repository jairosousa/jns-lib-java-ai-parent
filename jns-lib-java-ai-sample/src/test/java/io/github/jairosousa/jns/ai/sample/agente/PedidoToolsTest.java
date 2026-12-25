package io.github.jairosousa.jns.ai.sample.agente;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.jairosousa.jns.ai.sample.pedido.PedidoResumo;
import io.github.jairosousa.jns.ai.sample.pedido.ResumoGastosCliente;
import io.github.jairosousa.jns.ai.sample.pedido.StatusPedido;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Testa as tools sem LLM: elas são métodos Java comuns, chamados aqui diretamente contra o H2
 * populado pelo DadosIniciais. Sem rede e sem custo.
 */
@SpringBootTest(properties = "spring.ai.anthropic.api-key=chave-falsa")
class PedidoToolsTest {

    @Autowired
    PedidoTools pedidoTools;

    @Test
    void listaPedidosDoClienteDoMaisRecenteParaOMaisAntigo() {
        List<PedidoResumo> pedidos = pedidoTools.listarPedidosCliente(1L);

        assertThat(pedidos).extracting(PedidoResumo::status)
                .containsExactly(StatusPedido.CRIADO, StatusPedido.ENVIADO, StatusPedido.ENTREGUE);
    }

    @Test
    void buscaPedidoExistenteComItensETotal() {
        Long id = pedidoTools.listarPedidosCliente(3L).getFirst().id();

        var resultado = pedidoTools.buscarPedido(id);

        assertThat(resultado.encontrado()).isTrue();
        assertThat(resultado.pedido().itens()).hasSize(2);
        assertThat(resultado.pedido().total()).isEqualByComparingTo("2039.90");   // 1890.00 + 149.90
    }

    @Test
    void pedidoInexistenteDevolveMensagemEmVezDeExcecao() {
        var resultado = pedidoTools.buscarPedido(9999L);

        assertThat(resultado.encontrado()).isFalse();
        assertThat(resultado.mensagem()).isEqualTo("Pedido 9999 não encontrado");
    }

    @Test
    void resumeGastosDoClienteAgrupadosPorStatusCalculadosEmJava() {
        var resumo = pedidoTools.resumoGastosCliente(1L);

        assertThat(resumo.clienteId()).isEqualTo(1L);
        assertThat(resumo.totaisPorStatus()).containsExactly(
                new ResumoGastosCliente.TotalPorStatus(StatusPedido.CRIADO, new BigDecimal("119.80")),
                new ResumoGastosCliente.TotalPorStatus(StatusPedido.PAGO, BigDecimal.ZERO),
                new ResumoGastosCliente.TotalPorStatus(StatusPedido.ENVIADO, new BigDecimal("2199.00")),
                new ResumoGastosCliente.TotalPorStatus(StatusPedido.ENTREGUE, new BigDecimal("528.90")),
                new ResumoGastosCliente.TotalPorStatus(StatusPedido.CANCELADO, BigDecimal.ZERO));
    }

    @Test
    void totalGastoIgnoraPedidosApenasCriadosECancelados() {
        // cliente 1: 2199.00 enviado + 528.90 entregue; fica de fora o pedido só criado (119.80)
        assertThat(pedidoTools.resumoGastosCliente(1L).totalGasto()).isEqualByComparingTo("2727.90");
        // cliente 2: 5499.00 entregue; fica de fora o cancelado (399.00)
        assertThat(pedidoTools.resumoGastosCliente(2L).totalGasto()).isEqualByComparingTo("5499.00");
        // cliente 3: 2039.90 pago
        assertThat(pedidoTools.resumoGastosCliente(3L).totalGasto()).isEqualByComparingTo("2039.90");
    }

    /** O que o LLM recebe de fato: nome, descrição e JSON Schema de cada tool. */
    @Test
    void definicoesEnviadasAoModeloTemNomeDescricaoESchema() {
        ToolCallback[] callbacks = ToolCallbacks.from(pedidoTools);

        List<ToolDefinition> definicoes = Arrays.stream(callbacks).map(ToolCallback::getToolDefinition).toList();

        assertThat(definicoes).extracting(ToolDefinition::name)
                .containsExactlyInAnyOrder("buscarPedido", "listarPedidosCliente", "resumoGastosCliente");
        ToolDefinition buscar = definicoes.stream().filter(d -> d.name().equals("buscarPedido")).findFirst().orElseThrow();
        assertThat(buscar.description()).contains("Busca um pedido pelo número");
        assertThat(buscar.inputSchema()).contains("\"id\"").contains("Número do pedido");
        ToolDefinition resumo = definicoes.stream()
                .filter(d -> d.name().equals("resumoGastosCliente"))
                .findFirst()
                .orElseThrow();
        assertThat(resumo.description()).contains("total dos pedidos").contains("agrupado por status");
        assertThat(resumo.inputSchema()).contains("\"clienteId\"");
    }
}
