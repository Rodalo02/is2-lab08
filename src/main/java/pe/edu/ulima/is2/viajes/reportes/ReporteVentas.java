package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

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

        List<Reserva> ventas = reservas.stream()
                .filter(reserva -> esVentaDelPeriodo(reserva, mes, anio))
                .toList();
        TotalesVentas nacional = totalizar(ventas, TipoDestino.NACIONAL);
        TotalesVentas internacional = totalizar(ventas, TipoDestino.INTERNACIONAL);
        TotalesVentas total = nacional.sumar(internacional);
        reporte += nacional.linea("Nacional:      ");
        reporte += internacional.linea("Internacional: ");
        reporte += total.linea("TOTAL:         ");

        double comision = calcularComision(total.monto());
        reporte += "Comision vendedores: S/ " + formatearMonto(comision) + "\n";

        reporte += "Destino mas vendido: " + destinoMasVendido(ventas) + "\n";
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

    /** Recorre las ventas en orden (el monto se suma en el mismo orden que antes del refactoring). */
    private static TotalesVentas totalizar(List<Reserva> ventas, TipoDestino tipo) {
        TotalesVentas totales = new TotalesVentas();
        ventas.stream()
                .filter(reserva -> reserva.getPaquete().getTipoDestino() == tipo)
                .forEachOrdered(totales::agregar);
        return totales;
    }

    /** Destino con más pasajeros; en caso de empate, el primero en orden alfabético. */
    private static String destinoMasVendido(List<Reserva> ventas) {
        Map<String, Integer> pasajerosPorDestino = ventas.stream()
                .collect(Collectors.groupingBy(reserva -> reserva.getPaquete().getDestino(), TreeMap::new,
                        Collectors.summingInt(Reserva::getPasajeros)));
        return pasajerosPorDestino.entrySet().stream()
                .filter(destino -> destino.getValue() > 0)
                .reduce((ganador, otro) -> otro.getValue() > ganador.getValue() ? otro : ganador)
                .map(destino -> destino.getKey() + " (" + destino.getValue() + " pasajeros)")
                .orElse(SIN_DESTINO);
    }

    private static String formatearMonto(double monto) {
        return String.format(Locale.US, "%.2f", monto);
    }
}
