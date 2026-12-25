package io.github.jairosousa.jns.ai.sample.pedido;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Cancelamento em dois passos: o agente só consegue {@link #solicitar}; quem executa é {@link #confirmar},
 * chamado pelo cliente num endpoint próprio. Nenhuma tool chama {@code confirmar}.
 */
@Service
@Transactional
public class CancelamentoService {

    static final Duration VALIDADE = Duration.ofMinutes(10);

    private final PedidoRepository pedidos;
    private final SolicitacaoCancelamentoRepository solicitacoes;
    private final Clock relogio;

    public CancelamentoService(PedidoRepository pedidos, SolicitacaoCancelamentoRepository solicitacoes, Clock relogio) {
        this.pedidos = pedidos;
        this.solicitacoes = solicitacoes;
        this.relogio = relogio;
    }

    /** Registra o pedido de cancelamento, sem cancelar. Repetir a chamada devolve a mesma solicitação. */
    public ConfirmacaoPendente solicitar(Long clienteId, Long pedidoId) {
        // com a linha travada, duas chamadas ao mesmo tempo não criam duas solicitações
        Pedido pedido = pedidos.buscarParaAlterar(pedidoId, clienteId)
                .orElseThrow(() -> new NaoEncontradoException("Pedido " + pedidoId + " não encontrado"));
        if (!pedido.getStatus().permiteCancelar()) {
            throw new CancelamentoNaoPermitidoException(
                    "O pedido " + pedidoId + " está " + pedido.getStatus() + " e não pode ser cancelado");
        }
        return pendentes(clienteId).stream()
                .filter(pendente -> pendente.pedidoId().equals(pedidoId))
                .findFirst()
                .orElseGet(() -> ConfirmacaoPendente.de(solicitacoes.save(
                        new SolicitacaoCancelamento(pedidoId, clienteId, Instant.now(relogio).plus(VALIDADE)))));
    }

    @Transactional(readOnly = true)
    public List<ConfirmacaoPendente> pendentes(Long clienteId) {
        return solicitacoes.findByClienteIdAndSituacaoAndExpiraEmAfterOrderByExpiraEm(
                        clienteId, SolicitacaoCancelamento.Situacao.PENDENTE, Instant.now(relogio)).stream()
                .map(ConfirmacaoPendente::de)
                .toList();
    }

    /** Confere tudo de novo: o pedido pode ter sido enviado entre a solicitação e a confirmação. */
    public PedidoResumo confirmar(Long clienteId, UUID solicitacaoId) {
        SolicitacaoCancelamento solicitacao = buscar(clienteId, solicitacaoId);
        solicitacao.confirmar(Instant.now(relogio));
        Pedido pedido = pedidos.buscarParaAlterar(solicitacao.getPedidoId(), clienteId)
                .orElseThrow(() -> new NaoEncontradoException("Pedido não encontrado"));
        pedido.cancelar();
        return PedidoResumo.de(pedido);
    }

    public void recusar(Long clienteId, UUID solicitacaoId) {
        buscar(clienteId, solicitacaoId).recusar(Instant.now(relogio));
    }

    private SolicitacaoCancelamento buscar(Long clienteId, UUID solicitacaoId) {
        return solicitacoes.buscarParaDecidir(solicitacaoId, clienteId)
                .orElseThrow(() -> new NaoEncontradoException("Solicitação não encontrada"));
    }
}
