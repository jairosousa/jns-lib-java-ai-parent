package io.github.jairosousa.jns.ai.sample.pedido;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Popula o banco com pedidos de exemplo na primeira vez que a aplicação sobe. */
@Component
class DadosIniciais implements CommandLineRunner {

    private final PedidoRepository repository;

    DadosIniciais(PedidoRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        var agora = LocalDateTime.of(2026, 11, 20, 10, 0);
        repository.saveAll(List.of(
                new Pedido(1L, StatusPedido.ENTREGUE, agora.minusDays(30), List.of(
                        item("Teclado mecânico", 1, "349.90"),
                        item("Mouse sem fio", 2, "89.50"))),
                new Pedido(1L, StatusPedido.ENVIADO, agora.minusDays(3), List.of(
                        item("Monitor 27 polegadas 4K", 1, "2199.00"))),
                new Pedido(1L, StatusPedido.CRIADO, agora, List.of(
                        item("Cabo HDMI 2.1", 2, "59.90"))),
                new Pedido(2L, StatusPedido.ENTREGUE, agora.minusDays(60), List.of(
                        item("Notebook 14 polegadas", 1, "5499.00"))),
                new Pedido(2L, StatusPedido.CANCELADO, agora.minusDays(10), List.of(
                        item("Fone Bluetooth", 1, "399.00"))),
                new Pedido(3L, StatusPedido.PAGO, agora.minusDays(1), List.of(
                        item("Cadeira ergonômica", 1, "1890.00"),
                        item("Apoio para os pés", 1, "149.90")))));
    }

    private static ItemPedido item(String produto, int quantidade, String preco) {
        return new ItemPedido(produto, quantidade, new BigDecimal(preco));
    }
}
