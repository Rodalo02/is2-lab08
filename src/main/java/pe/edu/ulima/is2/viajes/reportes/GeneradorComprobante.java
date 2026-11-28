package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Genera el texto del comprobante de pago (boleta o factura) de una reserva.
 */
public class GeneradorComprobante {

    private static final String SEPARADOR_DOBLE = "========================================\n";
    private static final String SEPARADOR_SIMPLE = "----------------------------------------\n";
    private static final String SERIE_BOLETA = "B001";
    private static final String SERIE_FACTURA = "F001";
    /** Desde este monto (exclusive) la boleta debe identificar al cliente con su documento. */
    private static final double MONTO_MINIMO_PARA_IDENTIFICAR_CLIENTE = 700;
    private static final double FACTOR_IGV = 1.18;
    private static final int LONGITUD_RUC = 11;
    private static final String PREFIJO_RUC_PERSONA_NATURAL = "10";
    private static final String PREFIJO_RUC_EMPRESA = "20";

    private int correlativoBoletas = 1;
    private int correlativoFacturas = 1;

    public String generar(Reserva reserva, String tipo, String ruc, String razonSocial, String direccion,
                          boolean incluirDetalle, LocalDate fechaEmision) {
        double total = reserva.getMontoTotal().doubleValue();
        if (reserva.getEstado() == EstadoReserva.CANCELADA) {
            throw new IllegalStateException("No se emite comprobante de una reserva cancelada");
        }
        boolean esBoleta = tipo.equals("BOLETA");
        if (!esBoleta && !tipo.equals("FACTURA")) {
            throw new IllegalArgumentException("Tipo de comprobante desconocido: " + tipo);
        }
        if (!esBoleta) {
            if (!esRucValido(ruc)) {
                throw new IllegalArgumentException("RUC invalido");
            }
            if (!tieneTexto(razonSocial)) {
                throw new IllegalArgumentException("La razon social es obligatoria");
            }
        }

        String texto = cabeceraAgencia();
        if (esBoleta) {
            texto += "BOLETA DE VENTA ELECTRONICA " + SERIE_BOLETA + "-" + String.format("%06d", correlativoBoletas) + "\n";
            correlativoBoletas++;
        } else {
            texto += "FACTURA ELECTRONICA " + SERIE_FACTURA + "-" + String.format("%06d", correlativoFacturas) + "\n";
            correlativoFacturas++;
        }
        texto += "Fecha de emision: " + formatearFecha(fechaEmision) + "\n";
        if (esBoleta) {
            texto += "Cliente: " + reserva.getCliente().getNombres() + "\n";
            if (debeIdentificarAlCliente(total)) {
                texto += "Documento: " + reserva.getCliente().getTipoDocumento() + " "
                        + reserva.getCliente().getNumeroDocumento() + "\n";
            }
        } else {
            texto += "Senor(es): " + razonSocial.trim() + "\n";
            texto += "RUC: " + ruc + "\n";
            if (tieneTexto(direccion)) {
                texto += "Direccion: " + direccion.trim() + "\n";
            }
        }
        texto += SEPARADOR_SIMPLE;
        if (incluirDetalle) {
            texto += detallePaquete(reserva);
        }
        if (!esBoleta) {
            if (esExportacionDeServicios(reserva)) {
                texto += "OP. EXONERADA: S/ " + formatearMonto(total) + "\n";
                texto += "IGV (18%): S/ " + formatearMonto(0.0) + "\n";
            } else {
                double baseImponible = total / FACTOR_IGV;
                double igv = total - baseImponible;
                texto += "OP. GRAVADA: S/ " + formatearMonto(baseImponible) + "\n";
                texto += "IGV (18%): S/ " + formatearMonto(igv) + "\n";
            }
        }
        texto += "TOTAL: S/ " + formatearMonto(total) + "\n";
        texto += SEPARADOR_DOBLE;
        texto += mensajeDespedida(reserva.getCliente().getCategoria());
        return texto;
    }

    private static boolean esRucValido(String ruc) {
        return ruc != null && ruc.length() == LONGITUD_RUC
                && (ruc.startsWith(PREFIJO_RUC_PERSONA_NATURAL) || ruc.startsWith(PREFIJO_RUC_EMPRESA));
    }

    private static boolean tieneTexto(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }

    private static boolean debeIdentificarAlCliente(double total) {
        return total > MONTO_MINIMO_PARA_IDENTIFICAR_CLIENTE;
    }

    /** Los paquetes internacionales son exportación de servicios y no pagan IGV. */
    private static boolean esExportacionDeServicios(Reserva reserva) {
        return reserva.getPaquete().getTipoDestino() == TipoDestino.INTERNACIONAL;
    }

    private String cabeceraAgencia() {
        return SEPARADOR_DOBLE
                + "       AGENCIA DE VIAJES ULIMA TOURS\n"
                + "            RUC 20123456789\n"
                + SEPARADOR_DOBLE;
    }

    private String detallePaquete(Reserva reserva) {
        PaqueteTuristico paquete = reserva.getPaquete();
        String detalle = "Paquete: " + paquete.getCodigo() + " - " + paquete.getDestino() + "\n";
        detalle += "Salida: " + formatearFecha(paquete.getFechaSalida()) + " (" + paquete.getDuracionDias()
                + " dias)\n";
        detalle += "Pasajeros: " + reserva.getPasajeros() + " x S/ "
                + formatearMonto(paquete.getPrecioPorPersona().doubleValue()) + "\n";
        if (reserva.isSeguroCancelacion()) {
            detalle += "Incluye seguro de cancelacion\n";
        }
        return detalle + SEPARADOR_SIMPLE;
    }

    private String mensajeDespedida(CategoriaCliente categoria) {
        if (categoria == CategoriaCliente.VIP) {
            return "Gracias por ser cliente VIP!\n";
        } else if (categoria == CategoriaCliente.FRECUENTE) {
            return "Gracias por viajar nuevamente con nosotros\n";
        }
        return "Gracias por su preferencia\n";
    }

    /** dd/MM/aaaa */
    private static String formatearFecha(LocalDate fecha) {
        return String.format("%02d/%02d/%d", fecha.getDayOfMonth(), fecha.getMonthValue(), fecha.getYear());
    }

    private static String formatearMonto(double monto) {
        return String.format(Locale.US, "%.2f", monto);
    }
}
