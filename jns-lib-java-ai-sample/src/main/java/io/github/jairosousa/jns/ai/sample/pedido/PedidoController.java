package io.github.jairosousa.jns.ai.sample.pedido;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** API REST "tradicional" de Pedidos: as mesmas consultas que o agente faz via tools. */
@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<PedidoResumo> buscar(@PathVariable Long id) {
        return ResponseEntity.of(pedidoService.buscar(id));
    }

    @GetMapping
    public List<PedidoResumo> listarPorCliente(@RequestParam Long clienteId) {
        return pedidoService.listarPorCliente(clienteId);
    }
}
