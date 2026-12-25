package io.github.jairosousa.jns.ai.sample.pedido;

import io.github.jairosousa.jns.ai.sample.seguranca.ClienteAutenticado;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** API REST "tradicional" de Pedidos: as mesmas consultas que o agente faz via tools, sempre do cliente logado. */
@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<PedidoResumo> buscar(@AuthenticationPrincipal ClienteAutenticado cliente, @PathVariable Long id) {
        return ResponseEntity.of(pedidoService.buscar(cliente.clienteId(), id));
    }

    @GetMapping
    public List<PedidoResumo> listar(@AuthenticationPrincipal ClienteAutenticado cliente) {
        return pedidoService.listarPorCliente(cliente.clienteId());
    }
}
