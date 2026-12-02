package pe.unheval.goldenbakery.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Pago {

    private final BigDecimal monto;
    private final String metodo;
    private final LocalDateTime fecha;

    public Pago(BigDecimal monto, String metodo, LocalDateTime fecha) {
        this.monto = monto;
        this.metodo = metodo;
        this.fecha = fecha;
    }

    public BigDecimal getMonto() { return monto; }
    public String getMetodo() { return metodo; }
    public LocalDateTime getFecha() { return fecha; }
}
