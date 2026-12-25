package io.github.jairosousa.jns.ai.sample.pedido;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SolicitacaoCancelamentoRepository extends JpaRepository<SolicitacaoCancelamento, UUID> {

    List<SolicitacaoCancelamento> findByClienteIdAndSituacaoAndExpiraEmAfterOrderByExpiraEm(
            Long clienteId, SolicitacaoCancelamento.Situacao situacao, Instant agora);

    /** Trava a linha: dois cliques em "confirmar" não executam duas vezes. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from SolicitacaoCancelamento s where s.id = :id and s.clienteId = :clienteId")
    Optional<SolicitacaoCancelamento> buscarParaDecidir(UUID id, Long clienteId);
}
