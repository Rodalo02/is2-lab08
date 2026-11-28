package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.Reserva;

/** Boleta de venta electrónica: se emite a nombre del cliente titular de la reserva. */
final class Boleta extends TipoComprobante {

    /** Desde este monto (exclusive) la boleta debe identificar al cliente con su documento. */
    static final double MONTO_MINIMO_PARA_IDENTIFICAR_CLIENTE = 700;

    @Override
    String titulo() {
        return "BOLETA DE VENTA ELECTRONICA";
    }

    @Override
    String serie() {
        return "B001";
    }

    @Override
    String datosAdquiriente(Reserva reserva) {
        Cliente cliente = reserva.getCliente();
        String datos = "Cliente: " + cliente.getNombres() + "\n";
        if (debeIdentificarAlCliente(reserva.getMontoTotal().doubleValue())) {
            datos += "Documento: " + cliente.getTipoDocumento() + " " + cliente.getNumeroDocumento() + "\n";
        }
        return datos;
    }

    private static boolean debeIdentificarAlCliente(double total) {
        return total > MONTO_MINIMO_PARA_IDENTIFICAR_CLIENTE;
    }
}
