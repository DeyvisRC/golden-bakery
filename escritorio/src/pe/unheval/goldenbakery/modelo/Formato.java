package pe.unheval.goldenbakery.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Utilidades para mostrar dinero, fechas y horas en español (Perú). */
public final class Formato {

    public static final Locale PERU = new Locale("es", "PE");
    private static final DateTimeFormatter DIA_FECHA = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy", PERU);
    private static final DateTimeFormatter DIA_FECHA_HORA = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy  hh:mm a", PERU);
    private static final DateTimeFormatter RELOJ = DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy  hh:mm:ss a", PERU);
    private static final DateTimeFormatter HORA =DateTimeFormatter.ofPattern("hh:mm a", PERU);

    private Formato() { }

    public static String soles(BigDecimal monto) {
        return String.format(Locale.US, "S/ %,.2f", monto == null ? BigDecimal.ZERO : monto);
    }

    /** "Miércoles 02/12/2026  09:30 a. m." */
    public static String diaFechaHora(LocalDateTime f) {
        return f == null ? "" : mayuscula(f.format(DIA_FECHA_HORA));
    }

    /** "Sábado 05/12/2026" */
    public static String diaFecha(LocalDate f) {
        return f == null ? "" : mayuscula(f.format(DIA_FECHA));
    }

    /** Reloj con segundos: "Miércoles 02/12/2026  09:30:15 a. m." */
    public static String reloj(LocalDateTime f) {
        return mayuscula(f.format(RELOJ));
    }

    public static String hora(LocalTime h) {
        return h == null ? "" : h.format(HORA);
    }

    private static String mayuscula(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
