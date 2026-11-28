package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Reporte mensual de ventas de la agencia.
 */
public class ReporteVentas {

    private static final String SEPARADOR = "----------------------------------------\n";
    /** Tramos de comisión de los vendedores: 1 % hasta 20 000, 3 % hasta 50 000 y 5 % por encima. */
    private static final double LIMITE_TRAMO_BAJO = 20000;
    private static final double LIMITE_TRAMO_MEDIO = 50000;
    private static final double TASA_COMISION_BAJA = 0.01;
    private static final double TASA_COMISION_MEDIA = 0.03;
    private static final double TASA_COMISION_ALTA = 0.05;
    private static final String SIN_DESTINO = "-";

    public String generar(List<Reserva> reservas, int mes, int anio) {
        String reporte = "REPORTE DE VENTAS " + (mes < 10 ? "0" : "") + mes + "/" + anio + "\n";
        reporte += SEPARADOR;

        // ventas nacionales
        double totalNacional = 0;
        int reservasNacionales = 0;
        int pasajerosNacionales = 0;
        for (Reserva reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.CONFIRMADA && reserva.getFechaReserva().getMonthValue() == mes
                    && reserva.getFechaReserva().getYear() == anio) {
                if (reserva.getPaquete().getTipoDestino() == TipoDestino.NACIONAL) {
                    totalNacional = totalNacional + reserva.getMontoTotal().doubleValue();
                    reservasNacionales++;
                    pasajerosNacionales = pasajerosNacionales + reserva.getPasajeros();
                }
            }
        }
        reporte += "Nacional:      " + reservasNacionales + " reservas, " + pasajerosNacionales + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", totalNacional) + "\n";

        // ventas internacionales
        double totalInternacional = 0;
        int reservasInternacionales = 0;
        int pasajerosInternacionales = 0;
        for (Reserva reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.CONFIRMADA && reserva.getFechaReserva().getMonthValue() == mes
                    && reserva.getFechaReserva().getYear() == anio) {
                if (reserva.getPaquete().getTipoDestino() == TipoDestino.INTERNACIONAL) {
                    totalInternacional = totalInternacional + reserva.getMontoTotal().doubleValue();
                    reservasInternacionales++;
                    pasajerosInternacionales = pasajerosInternacionales + reserva.getPasajeros();
                }
            }
        }
        reporte += "Internacional: " + reservasInternacionales + " reservas, " + pasajerosInternacionales + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", totalInternacional) + "\n";
        reporte += "TOTAL:         " + (reservasNacionales + reservasInternacionales) + " reservas, " + (pasajerosNacionales + pasajerosInternacionales) + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", totalNacional + totalInternacional) + "\n";

        // comision para los vendedores segun el total vendido
        double comision;
        if (totalNacional + totalInternacional > LIMITE_TRAMO_MEDIO) {
            comision = (totalNacional + totalInternacional) * TASA_COMISION_ALTA;
        } else if (totalNacional + totalInternacional > LIMITE_TRAMO_BAJO) {
            comision = (totalNacional + totalInternacional) * TASA_COMISION_MEDIA;
        } else {
            comision = (totalNacional + totalInternacional) * TASA_COMISION_BAJA;
        }
        reporte += "Comision vendedores: S/ " + String.format(Locale.US, "%.2f", comision) + "\n";

        // destino mas vendido (por pasajeros)
        Map<String, Integer> pasajerosPorDestino = new TreeMap<>();
        for (Reserva reserva : reservas) {
            if (reserva.getEstado() == EstadoReserva.CONFIRMADA && reserva.getFechaReserva().getMonthValue() == mes
                    && reserva.getFechaReserva().getYear() == anio) {
                String destino = reserva.getPaquete().getDestino();
                if (pasajerosPorDestino.containsKey(destino)) {
                    pasajerosPorDestino.put(destino, pasajerosPorDestino.get(destino) + reserva.getPasajeros());
                } else {
                    pasajerosPorDestino.put(destino, reserva.getPasajeros());
                }
            }
        }
        String destinoTop = SIN_DESTINO;
        int maxPasajeros = 0;
        for (String candidato : pasajerosPorDestino.keySet()) {
            if (pasajerosPorDestino.get(candidato) > maxPasajeros) {
                maxPasajeros = pasajerosPorDestino.get(candidato);
                destinoTop = candidato;
            }
        }
        reporte += "Destino mas vendido: " + destinoTop + (maxPasajeros > 0 ? " (" + maxPasajeros + " pasajeros)" : "") + "\n";
        return reporte;
    }
}
