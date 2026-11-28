package pe.edu.ulima.is2.viajes.reportes;

import java.time.LocalDate;
import java.util.Locale;

/** Formatos de texto comunes a los comprobantes y reportes. */
final class Formatos {

    private Formatos() {
    }

    /** dd/MM/aaaa */
    static String fecha(LocalDate fecha) {
        return String.format("%02d/%02d/%d", fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    /** Dos decimales con punto decimal, sin separador de miles. */
    static String monto(double monto) {
        return String.format(Locale.US, "%.2f", monto);
    }
}
