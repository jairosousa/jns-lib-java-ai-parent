package io.github.jairosousa.jns.ai.sample.pedido;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    List<Pedido> findByClienteIdOrderByCriadoEmDesc(Long clienteId);

    Optional<Pedido> findByIdAndClienteId(Long id, Long clienteId);

    /** Trava a linha até o fim da transação, para o status não mudar entre a checagem e o cancelamento. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :id and p.clienteId = :clienteId")
    Optional<Pedido> buscarParaAlterar(Long id, Long clienteId);
}
