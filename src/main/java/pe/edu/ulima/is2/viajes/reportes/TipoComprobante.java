package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.Reserva;

/**
 * Lo que distingue a cada comprobante (Replace Conditional with Polymorphism): título, serie, datos del
 * adquiriente y desglose de impuestos. El resto del comprobante es común y lo arma GeneradorComprobante.
 */
abstract class TipoComprobante {

    static final String BOLETA = "BOLETA";
    static final String FACTURA = "FACTURA";

    static TipoComprobante crear(String tipo, DatosFacturacion facturacion) {
        return switch (tipo) {
            case BOLETA -> new Boleta();
            case FACTURA -> new Factura(facturacion);
            default -> throw new IllegalArgumentException("Tipo de comprobante desconocido: " + tipo);
        };
    }

    abstract String titulo();

    abstract String serie();

    abstract String datosAdquiriente(Reserva reserva);

    /** Por defecto el comprobante no desglosa impuestos. */
    String desgloseImpuestos(Reserva reserva) {
        return "";
    }
}
