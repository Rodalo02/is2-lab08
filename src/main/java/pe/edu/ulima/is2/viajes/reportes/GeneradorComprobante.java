package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.Reserva;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Genera el texto del comprobante de pago (boleta o factura) de una reserva.
 */
public class GeneradorComprobante {

    private static final String SEPARADOR_DOBLE = "========================================\n";
    private static final String SEPARADOR_SIMPLE = "----------------------------------------\n";
    private static final String CABECERA_AGENCIA = SEPARADOR_DOBLE
            + "       AGENCIA DE VIAJES ULIMA TOURS\n"
            + "            RUC 20123456789\n"
            + SEPARADOR_DOBLE;

    /** Último número emitido por serie (B001, F001...). Cada serie lleva su propio correlativo. */
    private final Map<String, Integer> correlativos = new HashMap<>();

    /** Firma original, usada por App y por las pruebas: agrupa los datos de facturación y delega. */
    public String generar(Reserva reserva, String tipo, String ruc, String razonSocial, String direccion,
                          boolean incluirDetalle, LocalDate fechaEmision) {
        return generar(reserva, tipo, new DatosFacturacion(ruc, razonSocial, direccion), incluirDetalle,
                fechaEmision);
    }

    public String generar(Reserva reserva, String tipo, DatosFacturacion facturacion, boolean incluirDetalle,
                          LocalDate fechaEmision) {
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new IllegalStateException("No se emite comprobante de una reserva cancelada");
        }
        TipoComprobante comprobante = TipoComprobante.crear(tipo, facturacion);

        String texto = CABECERA_AGENCIA;
        texto += comprobante.titulo() + " " + numerar(comprobante.serie()) + "\n";
        texto += "Fecha de emision: " + Formatos.fecha(fechaEmision) + "\n";
        texto += comprobante.datosAdquiriente(reserva);
        texto += SEPARADOR_SIMPLE;
        if (incluirDetalle) {
            texto += detallePaquete(reserva);
        }
        texto += comprobante.desgloseImpuestos(reserva);
        texto += "TOTAL: S/ " + Formatos.monto(reserva.getMontoTotal().doubleValue()) + "\n";
        texto += SEPARADOR_DOBLE;
        texto += mensajeDespedida(reserva.getCliente().getCategoria());
        return texto;
    }

    /** Devuelve "SERIE-NNNNNN" con el siguiente correlativo de la serie. */
    private String numerar(String serie) {
        int numero = correlativos.merge(serie, 1, Integer::sum);
        return serie + "-" + String.format("%06d", numero);
    }

    private String detallePaquete(Reserva reserva) {
        PaqueteTuristico paquete = reserva.getPaquete();
        String detalle = "Paquete: " + paquete.getCodigo() + " - " + paquete.getDestino() + "\n";
        detalle += "Salida: " + Formatos.fecha(paquete.getFechaSalida()) + " (" + paquete.getDuracionDias()
                + " dias)\n";
        detalle += "Pasajeros: " + reserva.getPasajeros() + " x S/ "
                + Formatos.monto(paquete.getPrecioPorPersona().doubleValue()) + "\n";
        if (reserva.isSeguroCancelacion()) {
            detalle += "Incluye seguro de cancelacion\n";
        }
        return detalle + SEPARADOR_SIMPLE;
    }

    private String mensajeDespedida(CategoriaCliente categoria) {
        return switch (categoria) {
            case VIP -> "Gracias por ser cliente VIP!\n";
            case FRECUENTE -> "Gracias por viajar nuevamente con nosotros\n";
            case REGULAR -> "Gracias por su preferencia\n";
        };
    }
}
