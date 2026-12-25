package io.github.jairosousa.jns.ai.sample.pedido;

public enum StatusPedido {
    CRIADO, PAGO, ENVIADO, ENTREGUE, CANCELADO;

    /** Só é gasto o que já foi pago: pedido apenas criado ou cancelado não conta. */
    public boolean contaComoGasto() {
        return switch (this) {
            case PAGO, ENVIADO, ENTREGUE -> true;
            case CRIADO, CANCELADO -> false;
        };
    }

    /** Depois de enviado, o pedido não pode mais ser cancelado: o caminho passa a ser a devolução. */
    public boolean permiteCancelar() {
        return switch (this) {
            case CRIADO, PAGO -> true;
            case ENVIADO, ENTREGUE, CANCELADO -> false;
        };
    }
}
