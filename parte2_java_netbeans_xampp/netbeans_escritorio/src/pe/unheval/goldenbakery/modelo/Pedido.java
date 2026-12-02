package pe.unheval.goldenbakery.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Un pedido de la pastelería, con su código de registro y sus pagos. */
public class Pedido {

    public static final String[] ESTADOS = {"Pendiente", "En preparación", "Listo", "Entregado", "Cancelado"};
    public static final String[] CELEBRACIONES = {"Cumpleaños", "Aniversario", "Graduación", "Otro"};
    public static final String[] METODOS_PAGO = {"Efectivo", "Yape", "Plin", "Transferencia"};

    private int id;
    private String codigo;
    private String cliente;
    private String telefono;
    private int productoId;
    private String producto;
    private int cantidad = 1;
    private BigDecimal precioUnitario = BigDecimal.ZERO;
    private BigDecimal total = BigDecimal.ZERO;
    private BigDecimal montoPagado = BigDecimal.ZERO;
    private String celebracion;
    private String tema;
    private String mensaje;
    private LocalDateTime fechaRegistro;
    private LocalDate fechaEntrega;
    private LocalTime horaEntrega;
    private String estado = "Pendiente";
    private String origen = "Tienda";

    /** Cuánto falta cancelar. */
    public BigDecimal getSaldo() {
        return total.subtract(montoPagado);
    }

    public boolean estaCancelado() {
        return getSaldo().compareTo(BigDecimal.ZERO) <= 0;
    }

    // ---------- getters y setters ----------
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getCliente() { return cliente; }
    public void setCliente(String cliente) { this.cliente = cliente; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public int getProductoId() { return productoId; }
    public void setProductoId(int productoId) { this.productoId = productoId; }
    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(BigDecimal precioUnitario) { this.precioUnitario = precioUnitario; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public BigDecimal getMontoPagado() { return montoPagado; }
    public void setMontoPagado(BigDecimal montoPagado) { this.montoPagado = montoPagado; }
    public String getCelebracion() { return celebracion; }
    public void setCelebracion(String celebracion) { this.celebracion = celebracion; }
    public String getTema() { return tema; }
    public void setTema(String tema) { this.tema = tema; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public LocalDateTime getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDateTime fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public LocalDate getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(LocalDate fechaEntrega) { this.fechaEntrega = fechaEntrega; }
    public LocalTime getHoraEntrega() { return horaEntrega; }
    public void setHoraEntrega(LocalTime horaEntrega) { this.horaEntrega = horaEntrega; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
}
