package io.github.jairosousa.jns.ai.sample.pedido;

import java.math.BigDecimal;
import java.util.List;

/**
 * @param totalGasto      soma dos status que contam como gasto (ver {@link StatusPedido#contaComoGasto()})
 * @param totaisPorStatus total de cada status, inclusive os que não contam como gasto
 */
public record ResumoGastosCliente(Long clienteId, BigDecimal totalGasto, List<TotalPorStatus> totaisPorStatus) {

    public record TotalPorStatus(StatusPedido status, BigDecimal total) {
    }
}
