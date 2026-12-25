package io.github.jairosousa.jns.ai.sample.pedido;

import java.time.Instant;
import java.util.UUID;

/** O que a tela mostra ao cliente para ele decidir. Vem do banco, não do texto do modelo. */
public record ConfirmacaoPendente(UUID id, Long pedidoId, String acao, Instant expiraEm) {

    static ConfirmacaoPendente de(SolicitacaoCancelamento solicitacao) {
        return new ConfirmacaoPendente(solicitacao.getId(), solicitacao.getPedidoId(),
                "Cancelar o pedido " + solicitacao.getPedidoId(), solicitacao.getExpiraEm());
    }
}
