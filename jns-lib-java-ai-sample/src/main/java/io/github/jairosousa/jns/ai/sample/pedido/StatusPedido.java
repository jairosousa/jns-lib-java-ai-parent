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
}
