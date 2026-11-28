package pe.edu.ulima.is2.viajes.reportes;

/**
 * Datos del adquiriente que solo se necesitan para emitir una factura.
 * (Introduce Parameter Object: antes viajaban como tres String sueltos en GeneradorComprobante#generar.)
 */
public record DatosFacturacion(String ruc, String razonSocial, String direccion) {

    static final int LONGITUD_RUC = 11;
    static final String PREFIJO_RUC_PERSONA_NATURAL = "10";
    static final String PREFIJO_RUC_EMPRESA = "20";

    /** @throws IllegalArgumentException si el RUC es inválido o falta la razón social */
    void validar() {
        if (!esRucValido()) {
            throw new IllegalArgumentException("RUC invalido");
        }
        if (!tieneTexto(razonSocial)) {
            throw new IllegalArgumentException("La razon social es obligatoria");
        }
    }

    boolean esRucValido() {
        return ruc != null && ruc.length() == LONGITUD_RUC
                && (ruc.startsWith(PREFIJO_RUC_PERSONA_NATURAL) || ruc.startsWith(PREFIJO_RUC_EMPRESA));
    }

    boolean tieneDireccion() {
        return tieneTexto(direccion);
    }

    private static boolean tieneTexto(String valor) {
        return valor != null && !valor.trim().isEmpty();
    }
}
