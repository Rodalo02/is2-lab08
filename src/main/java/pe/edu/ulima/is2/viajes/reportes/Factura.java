package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

/** Factura electrónica: se emite a un RUC y desglosa el IGV. */
final class Factura extends TipoComprobante {

    static final double FACTOR_IGV = 1.18;

    private final DatosFacturacion facturacion;

    Factura(DatosFacturacion facturacion) {
        facturacion.validar();
        this.facturacion = facturacion;
    }

    @Override
    String titulo() {
        return "FACTURA ELECTRONICA";
    }

    @Override
    String serie() {
        return "F001";
    }

    @Override
    String datosAdquiriente(Reserva reserva) {
        String datos = "Senor(es): " + facturacion.razonSocial().trim() + "\n";
        datos += "RUC: " + facturacion.ruc() + "\n";
        if (facturacion.tieneDireccion()) {
            datos += "Direccion: " + facturacion.direccion().trim() + "\n";
        }
        return datos;
    }

    @Override
    String desgloseImpuestos(Reserva reserva) {
        double total = reserva.getMontoTotal().doubleValue();
        if (esExportacionDeServicios(reserva)) {
            return "OP. EXONERADA: S/ " + Formatos.monto(total) + "\n"
                    + "IGV (18%): S/ " + Formatos.monto(0.0) + "\n";
        }
        double baseImponible = total / FACTOR_IGV;
        double igv = total - baseImponible;
        return "OP. GRAVADA: S/ " + Formatos.monto(baseImponible) + "\n"
                + "IGV (18%): S/ " + Formatos.monto(igv) + "\n";
    }

    /** Los paquetes internacionales son exportación de servicios y no pagan IGV. */
    private static boolean esExportacionDeServicios(Reserva reserva) {
        return reserva.getPaquete().getTipoDestino() == TipoDestino.INTERNACIONAL;
    }
}
