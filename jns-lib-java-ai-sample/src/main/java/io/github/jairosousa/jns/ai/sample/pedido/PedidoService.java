package io.github.jairosousa.jns.ai.sample.pedido;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class PedidoService {

    private final PedidoRepository repository;

    public PedidoService(PedidoRepository repository) {
        this.repository = repository;
    }

    /** Só devolve o pedido se ele for do cliente. Não existe versão sem o clienteId, de propósito. */
    public Optional<PedidoResumo> buscar(Long clienteId, Long id) {
        return repository.findByIdAndClienteId(id, clienteId).map(PedidoResumo::de);
    }

    public List<PedidoResumo> listarPorCliente(Long clienteId) {
        return repository.findByClienteIdOrderByCriadoEmDesc(clienteId).stream()
                .map(PedidoResumo::de)
                .toList();
    }

    public ResumoGastosCliente resumirGastosPorCliente(Long clienteId) {
        EnumMap<StatusPedido, BigDecimal> totais = new EnumMap<>(StatusPedido.class);
        for (StatusPedido status : StatusPedido.values()) {
            totais.put(status, BigDecimal.ZERO);
        }

        repository.findByClienteIdOrderByCriadoEmDesc(clienteId).forEach(pedido ->
                totais.merge(pedido.getStatus(), pedido.total(), BigDecimal::add));

        List<ResumoGastosCliente.TotalPorStatus> totaisPorStatus = Arrays.stream(StatusPedido.values())
                .map(status -> new ResumoGastosCliente.TotalPorStatus(status, totais.get(status)))
                .toList();
        BigDecimal totalGasto = totaisPorStatus.stream()
                .filter(total -> total.status().contaComoGasto())
                .map(ResumoGastosCliente.TotalPorStatus::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ResumoGastosCliente(clienteId, totalGasto, totaisPorStatus);
    }
}
