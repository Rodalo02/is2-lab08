package pe.edu.ulima.is2.viajes.cajablanca;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;
import pe.edu.ulima.is2.viajes.modelo.TipoDocumento;
import pe.edu.ulima.is2.viajes.servicio.PoliticaCancelacion;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Parte A - Caja blanca: camino básico de PoliticaCancelacion#porcentajeReembolso.
 *
 * Grafo de flujo (ver informe): 17 nodos, 24 aristas, 8 nodos predicado -> V(G) = 9.
 * Nodos predicado: 1 (estado != CONFIRMADA), 3 (diasAntes < 0), 5 (seguro), 7 (diasAntes >= 30),
 * 9 (diasAntes >= 15), 10 (categoria == VIP), 13 (diasAntes >= 7), 14 (categoria != REGULAR).
 * Nodo 17 = salida única del método.
 */
class PoliticaCancelacionTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 27);

    private final PoliticaCancelacion politica = new PoliticaCancelacion();

    /** Crea una reserva CONFIRMADA cuya salida es {@code diasAntes} días después de HOY. */
    private Reserva reserva(int diasAntes, boolean seguro, CategoriaCliente categoria) {
        Cliente cliente = new Cliente(TipoDocumento.DNI, "45678912", "Ana Torres", "ana@correo.pe",
                LocalDate.of(1990, 5, 12), categoria);
        PaqueteTuristico paquete = new PaqueteTuristico("CUS-01", "Cusco", TipoDestino.NACIONAL,
                HOY.plusDays(diasAntes), 4, new BigDecimal("1450.00"), 10);
        Reserva reserva = new Reserva(cliente, paquete, 1, seguro, new BigDecimal("1450.00"), HOY.minusDays(60));
        reserva.confirmar("AUT-1");
        return reserva;
    }

    // ------------------------------------------------------------------ camino básico (V(G) = 9)

    @Test
    @DisplayName("CB01 - Camino 1-2-17: reserva no confirmada (PENDIENTE) -> 0 %")
    void cb01ReservaNoConfirmada() {
        Cliente cliente = new Cliente(TipoDocumento.DNI, "45678912", "Ana Torres", "ana@correo.pe",
                LocalDate.of(1990, 5, 12), CategoriaCliente.VIP);
        PaqueteTuristico paquete = new PaqueteTuristico("CUS-01", "Cusco", TipoDestino.NACIONAL,
                HOY.plusDays(40), 4, new BigDecimal("1450.00"), 10);
        Reserva pendiente = new Reserva(cliente, paquete, 1, true, new BigDecimal("1450.00"), HOY);

        assertEquals(0, politica.porcentajeReembolso(pendiente, HOY));
    }

    @Test
    @DisplayName("CB02 - Camino 1-3-4-17: cancelación después de la salida (diasAntes = -1) -> 0 %")
    void cb02CancelacionDespuesDeLaSalida() {
        assertEquals(0, politica.porcentajeReembolso(reserva(-1, true, CategoriaCliente.VIP), HOY));
    }

    @Test
    @DisplayName("CB03 - Camino 1-3-5-6-17: con seguro de cancelación (10 días, REGULAR) -> 100 %")
    void cb03ConSeguro() {
        assertEquals(100, politica.porcentajeReembolso(reserva(10, true, CategoriaCliente.REGULAR), HOY));
    }

    @Test
    @DisplayName("CB04 - Camino 1-3-5-7-8-17: sin seguro, 30 días o más (30, REGULAR) -> 90 %")
    void cb04TreintaDiasOMas() {
        assertEquals(90, politica.porcentajeReembolso(reserva(30, false, CategoriaCliente.REGULAR), HOY));
    }

    @Test
    @DisplayName("CB05 - Camino 1-3-5-7-9-10-11-17: entre 15 y 29 días, VIP (20) -> 75 %")
    void cb05EntreQuinceYVeintinueveVip() {
        assertEquals(75, politica.porcentajeReembolso(reserva(20, false, CategoriaCliente.VIP), HOY));
    }

    @Test
    @DisplayName("CB06 - Camino 1-3-5-7-9-10-12-17: entre 15 y 29 días, no VIP (20, FRECUENTE) -> 50 %")
    void cb06EntreQuinceYVeintinueveNoVip() {
        assertEquals(50, politica.porcentajeReembolso(reserva(20, false, CategoriaCliente.FRECUENTE), HOY));
    }

    @Test
    @DisplayName("CB07 - Camino 1-3-5-7-9-13-16-17: menos de 7 días (3, VIP) -> 0 %")
    void cb07MenosDeSieteDias() {
        assertEquals(0, politica.porcentajeReembolso(reserva(3, false, CategoriaCliente.VIP), HOY));
    }

    @Test
    @DisplayName("CB08 - Camino 1-3-5-7-9-13-14-15-17: entre 7 y 14 días, no REGULAR (10, FRECUENTE) -> 25 %")
    void cb08EntreSieteYCatorceNoRegular() {
        assertEquals(25, politica.porcentajeReembolso(reserva(10, false, CategoriaCliente.FRECUENTE), HOY));
    }

    @Test
    @DisplayName("CB09 - Camino 1-3-5-7-9-13-14-16-17: entre 7 y 14 días, REGULAR (10) -> 0 %")
    void cb09EntreSieteYCatorceRegular() {
        assertEquals(0, politica.porcentajeReembolso(reserva(10, false, CategoriaCliente.REGULAR), HOY));
    }

    // ------------------------------------------------- complemento: valores límite (Parte D5)

    @ParameterizedTest(name = "CB-L{index} - {0} días, seguro={1}, {2} -> {3} %")
    @DisplayName("CB-L - Valores límite de los umbrales 0 / 7 / 15 / 30 días")
    @CsvSource({
            "0,  true,  REGULAR,   100",   // el mismo día de la salida aún cuenta como 'antes'
            "0,  false, VIP,       0",
            "29, false, REGULAR,   50",
            "29, false, VIP,       75",
            "15, false, REGULAR,   50",
            "15, false, VIP,       75",
            "14, false, VIP,       25",
            "14, false, REGULAR,   0",
            "7,  false, VIP,       25",
            "7,  false, FRECUENTE, 25",
            "6,  false, VIP,       0",
            "31, false, VIP,       90"
    })
    void valoresLimite(int diasAntes, boolean seguro, CategoriaCliente categoria, int esperado) {
        assertEquals(esperado, politica.porcentajeReembolso(reserva(diasAntes, seguro, categoria), HOY));
    }

    @Test
    @DisplayName("CB-L13 - Reserva CANCELADA (otra clase del nodo 1) -> 0 % aunque tenga seguro")
    void reservaCancelada() {
        Reserva cancelada = reserva(40, true, CategoriaCliente.VIP);
        cancelada.cancelar();
        assertEquals(0, politica.porcentajeReembolso(cancelada, HOY));
    }
}
