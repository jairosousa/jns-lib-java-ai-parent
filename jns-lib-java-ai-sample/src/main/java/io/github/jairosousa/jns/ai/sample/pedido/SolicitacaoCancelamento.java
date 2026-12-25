package io.github.jairosousa.jns.ai.sample.pedido;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Pedido de cancelamento feito pelo agente, à espera da decisão do cliente. Sozinho, não cancela nada. */
@Entity
@Table(name = "solicitacao_cancelamento")
public class SolicitacaoCancelamento {

    public enum Situacao {
        PENDENTE, CONFIRMADA, RECUSADA
    }

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private Long pedidoId;

    @Column(nullable = false)
    private Long clienteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Situacao situacao;

    @Column(nullable = false)
    private Instant expiraEm;

    protected SolicitacaoCancelamento() {
        // exigido pelo JPA
    }

    public SolicitacaoCancelamento(Long pedidoId, Long clienteId, Instant expiraEm) {
        this.pedidoId = pedidoId;
        this.clienteId = clienteId;
        this.situacao = Situacao.PENDENTE;
        this.expiraEm = expiraEm;
    }

    public void confirmar(Instant agora) {
        exigirPendente(agora);
        this.situacao = Situacao.CONFIRMADA;
    }

    public void recusar(Instant agora) {
        exigirPendente(agora);
        this.situacao = Situacao.RECUSADA;
    }

    private void exigirPendente(Instant agora) {
        if (situacao != Situacao.PENDENTE) {
            throw new CancelamentoNaoPermitidoException("Esta solicitação já foi " + situacao.name().toLowerCase());
        }
        if (!agora.isBefore(expiraEm)) {
            throw new CancelamentoNaoPermitidoException("Esta solicitação expirou. Peça o cancelamento de novo");
        }
    }

    public UUID getId() {
        return id;
    }

    public Long getPedidoId() {
        return pedidoId;
    }

    public Instant getExpiraEm() {
        return expiraEm;
    }
}
