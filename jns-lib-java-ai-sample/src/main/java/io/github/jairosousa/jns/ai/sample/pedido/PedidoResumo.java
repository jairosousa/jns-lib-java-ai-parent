package io.github.jairosousa.jns.ai.sample.pedido;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** DTO de saída: é isto que a API REST e as tools do agente devolvem (nunca a entidade JPA). */
public record PedidoResumo(
        Long id,
        Long clienteId,
        StatusPedido status,
        BigDecimal total,
        LocalDateTime criadoEm,
        List<Item> itens) {

    public record Item(String produto, int quantidade, BigDecimal precoUnitario) {
    }

    static PedidoResumo de(Pedido pedido) {
        return new PedidoResumo(
                pedido.getId(),
                pedido.getClienteId(),
                pedido.getStatus(),
                pedido.total(),
                pedido.getCriadoEm(),
                pedido.getItens().stream()
                        .map(i -> new Item(i.getProduto(), i.getQuantidade(), i.getPrecoUnitario()))
                        .toList());
    }
}
