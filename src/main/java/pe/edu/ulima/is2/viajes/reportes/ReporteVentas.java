package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

import java.time.LocalDate;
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
        String reporte = "REPORTE DE VENTAS " + String.format("%02d", mes) + "/" + anio + "\n";
        reporte += SEPARADOR;

        // ventas nacionales
        double totalNacional = 0;
        int reservasNacionales = 0;
        int pasajerosNacionales = 0;
        for (Reserva reserva : reservas) {
            if (esVentaDelPeriodo(reserva, mes, anio)) {
                if (reserva.getPaquete().getTipoDestino() == TipoDestino.NACIONAL) {
                    totalNacional = totalNacional + reserva.getMontoTotal().doubleValue();
                    reservasNacionales++;
                    pasajerosNacionales = pasajerosNacionales + reserva.getPasajeros();
                }
            }
        }
        reporte += "Nacional:      " + reservasNacionales + " reservas, " + pasajerosNacionales + " pasajeros, S/ "
                + formatearMonto(totalNacional) + "\n";

        // ventas internacionales
        double totalInternacional = 0;
        int reservasInternacionales = 0;
        int pasajerosInternacionales = 0;
        for (Reserva reserva : reservas) {
            if (esVentaDelPeriodo(reserva, mes, anio)) {
                if (reserva.getPaquete().getTipoDestino() == TipoDestino.INTERNACIONAL) {
                    totalInternacional = totalInternacional + reserva.getMontoTotal().doubleValue();
                    reservasInternacionales++;
                    pasajerosInternacionales = pasajerosInternacionales + reserva.getPasajeros();
                }
            }
        }
        reporte += "Internacional: " + reservasInternacionales + " reservas, " + pasajerosInternacionales + " pasajeros, S/ "
                + formatearMonto(totalInternacional) + "\n";
        reporte += "TOTAL:         " + (reservasNacionales + reservasInternacionales) + " reservas, " + (pasajerosNacionales + pasajerosInternacionales) + " pasajeros, S/ "
                + formatearMonto(totalNacional + totalInternacional) + "\n";

        double comision = calcularComision(totalNacional + totalInternacional);
        reporte += "Comision vendedores: S/ " + formatearMonto(comision) + "\n";

        reporte += "Destino mas vendido: " + destinoMasVendido(reservas, mes, anio) + "\n";
        return reporte;
    }

    /** Solo cuentan las reservas CONFIRMADAS hechas en el mes y año del reporte. */
    private static boolean esVentaDelPeriodo(Reserva reserva, int mes, int anio) {
        LocalDate fecha = reserva.getFechaReserva();
        return reserva.getEstado() == EstadoReserva.CONFIRMADA && fecha.getMonthValue() == mes
                && fecha.getYear() == anio;
    }

    private double calcularComision(double totalVendido) {
        if (totalVendido > LIMITE_TRAMO_MEDIO) {
            return totalVendido * TASA_COMISION_ALTA;
        } else if (totalVendido > LIMITE_TRAMO_BAJO) {
            return totalVendido * TASA_COMISION_MEDIA;
        }
        return totalVendido * TASA_COMISION_BAJA;
    }

    /** Destino con más pasajeros; en caso de empate, el primero en orden alfabético. */
    private String destinoMasVendido(List<Reserva> reservas, int mes, int anio) {
        Map<String, Integer> pasajerosPorDestino = new TreeMap<>();
        for (Reserva reserva : reservas) {
            if (esVentaDelPeriodo(reserva, mes, anio)) {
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
        return destinoTop + (maxPasajeros > 0 ? " (" + maxPasajeros + " pasajeros)" : "");
    }

    private static String formatearMonto(double monto) {
        return String.format(Locale.US, "%.2f", monto);
    }
}
