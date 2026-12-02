package pe.unheval.goldenbakery.modelo;

import java.math.BigDecimal;

public class Producto {

    private final int id;
    private final String nombre;
    private final BigDecimal precio;

    public Producto(int id, String nombre, BigDecimal precio) {
        this.id = id;
        this.nombre = nombre;
        this.precio = precio;
    }

    public int getId() { return id; }
    public String getNombre() { return nombre; }
    public BigDecimal getPrecio() { return precio; }

    /** Así se muestra en los combos: "Minitorta personalizada - S/ 25.00" */
    @Override
    public String toString() {
        return nombre + "  -  " + Formato.soles(precio);
    }
}
