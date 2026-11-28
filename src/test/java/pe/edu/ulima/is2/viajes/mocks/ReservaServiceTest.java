package pe.edu.ulima.is2.viajes.mocks;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.ulima.is2.viajes.integracion.Notificador;
import pe.edu.ulima.is2.viajes.integracion.PasarelaPago;
import pe.edu.ulima.is2.viajes.integracion.ResultadoPago;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.EstadoReserva;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;
import pe.edu.ulima.is2.viajes.modelo.TipoDocumento;
import pe.edu.ulima.is2.viajes.repositorio.ClienteRepository;
import pe.edu.ulima.is2.viajes.repositorio.PaqueteRepository;
import pe.edu.ulima.is2.viajes.repositorio.ReservaRepository;
import pe.edu.ulima.is2.viajes.servicio.CalculadoraPrecio;
import pe.edu.ulima.is2.viajes.servicio.PagoRechazadoException;
import pe.edu.ulima.is2.viajes.servicio.PoliticaCancelacion;
import pe.edu.ulima.is2.viajes.servicio.ReservaException;
import pe.edu.ulima.is2.viajes.servicio.ReservaService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/**
 * Pruebas unitarias de ReservaService aislando TODAS sus dependencias con stubs de Mockito (Parte C).
 * El caso MK01 es un ejemplo resuelto: úselo como modelo para el resto.
 *
 * Solo se programan respuestas (when/thenReturn, thenAnswer, thenThrow, doThrow) y se verifica el
 * RESULTADO observable: valor devuelto, excepción lanzada y estado de los objetos.
 */
@ExtendWith(MockitoExtension.class)
class ReservaServiceTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 27);

    @Mock private ClienteRepository clienteRepository;
    @Mock private PaqueteRepository paqueteRepository;
    @Mock private ReservaRepository reservaRepository;
    @Mock private CalculadoraPrecio calculadoraPrecio;
    @Mock private PoliticaCancelacion politicaCancelacion;
    @Mock private PasarelaPago pasarelaPago;
    @Mock private Notificador notificador;

    private ReservaService service;
    private Cliente cliente;
    private PaqueteTuristico paquete;

    @BeforeEach
    void setUp() {
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new ReservaService(clienteRepository, paqueteRepository, reservaRepository, calculadoraPrecio,
                politicaCancelacion, pasarelaPago, notificador, reloj);
        cliente = new Cliente(TipoDocumento.DNI, "45678912", "Ana Torres", "ana@correo.pe",
                LocalDate.of(1990, 5, 12), CategoriaCliente.FRECUENTE);
        paquete = new PaqueteTuristico("CUS-01", "Cusco", TipoDestino.NACIONAL, HOY.plusDays(40), 4,
                new BigDecimal("1450.00"), 10);
    }

    @Test
    @DisplayName("MK01 - Reserva exitosa: cobra el monto calculado, confirma la reserva y notifica")
    void reservaExitosa() {
        // Arrange: se programa (stubbing) la respuesta de cada dependencia
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
        when(calculadoraPrecio.calcular(paquete, 2, CategoriaCliente.FRECUENTE, false))
                .thenReturn(new BigDecimal("2813.00"));
        when(pasarelaPago.cobrar("4111111111111111", new BigDecimal("2813.00")))
                .thenReturn(ResultadoPago.aprobado("AUT123"));
        when(reservaRepository.guardar(any(Reserva.class))).thenAnswer(inv -> {
            Reserva guardada = inv.getArgument(0);   // el stub simula que la BD asigna el id
            guardada.setId(1L);
            return guardada;
        });

        // Act
        Reserva reserva = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, "4111111111111111");

        // Assert: resultado y estado observable
        assertEquals(1L, reserva.getId());                       // pasó por reservaRepository.guardar
        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals("AUT123", reserva.getCodigoAutorizacion());  // viene del stub de la pasarela
        assertEquals(new BigDecimal("2813.00"), reserva.getMontoTotal());
        assertEquals(HOY, reserva.getFechaReserva());             // viene del reloj fijo
        assertEquals(8, paquete.getCuposDisponibles());           // 10 - 2 pasajeros
    }

    // =============================================================================== reservar

    private static final String TARJETA = "4111111111111111";

    /** Stubs comunes: el cliente y el paquete existen. */
    private void clienteYPaqueteExisten() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
    }

    /** El repositorio asigna el id indicado a la reserva que recibe y la devuelve. */
    private void repositorioAsignaId(long id) {
        when(reservaRepository.guardar(any(Reserva.class))).thenAnswer(inv -> {
            Reserva guardada = inv.getArgument(0);
            guardada.setId(id);
            return guardada;
        });
    }

    @Test
    @DisplayName("MK02 - RN1: cliente no registrado -> ReservaException")
    void mk02ClienteNoRegistrado() {
        when(clienteRepository.buscarPorDocumento(any(TipoDocumento.class), anyString()))
                .thenReturn(Optional.empty());

        ReservaException e = assertThrows(ReservaException.class,
                () -> service.reservar(TipoDocumento.DNI, "99999999", "CUS-01", 2, false, TARJETA));
        assertEquals("Cliente no registrado", e.getMessage());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK03 - RN2: paquete inexistente -> ReservaException")
    void mk03PaqueteInexistente() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("XXX-99")).thenReturn(Optional.empty());

        ReservaException e = assertThrows(ReservaException.class,
                () -> service.reservar(TipoDocumento.DNI, "45678912", "XXX-99", 2, false, TARJETA));
        assertTrue(e.getMessage().contains("XXX-99"));
    }

    @Test
    @DisplayName("MK04 - RN3: paquete que sale HOY ya no admite reservas -> ReservaException, cupos sin cambio")
    void mk04PaqueteSaleHoy() {
        PaqueteTuristico saleHoy = new PaqueteTuristico("PAR-01", "Paracas", TipoDestino.NACIONAL, HOY, 2,
                new BigDecimal("320.00"), 10);
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("PAR-01")).thenReturn(Optional.of(saleHoy));

        assertThrows(ReservaException.class,
                () -> service.reservar(TipoDocumento.DNI, "45678912", "PAR-01", 2, false, TARJETA));
        assertEquals(10, saleHoy.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK05 - RN3, RN4, RN5, RN7 (límites): sale MAÑANA y se reservan TODOS los cupos -> confirmada, cupos 0")
    void mk05SaleMananaUltimosCupos() {
        PaqueteTuristico saleManana = new PaqueteTuristico("PAR-01", "Paracas", TipoDestino.NACIONAL,
                HOY.plusDays(1), 2, new BigDecimal("320.00"), 10);
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("PAR-01")).thenReturn(Optional.of(saleManana));
        // argument matchers: cualquier paquete, 10 pasajeros exactos, categoría del cliente, con seguro
        when(calculadoraPrecio.calcular(any(PaqueteTuristico.class), eq(10), eq(CategoriaCliente.FRECUENTE),
                eq(true))).thenReturn(new BigDecimal("3325.60"));
        when(pasarelaPago.cobrar(eq(TARJETA), any(BigDecimal.class))).thenReturn(ResultadoPago.aprobado("AUT777"));
        repositorioAsignaId(7L);

        Reserva reserva = service.reservar(TipoDocumento.DNI, "45678912", "PAR-01", 10, true, TARJETA);

        assertEquals(7L, reserva.getId());
        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(new BigDecimal("3325.60"), reserva.getMontoTotal());   // RN5: monto de la calculadora
        assertTrue(reserva.isSeguroCancelacion());                          // RN7: seguro elegido
        assertEquals(10, reserva.getPasajeros());
        assertSame(cliente, reserva.getCliente());
        assertSame(saleManana, reserva.getPaquete());
        assertEquals(0, saleManana.getCuposDisponibles());
    }

    /**
     * RN4: no se programa ni la calculadora ni la pasarela. Si el código intentara cobrar, la calculadora
     * (mock sin respuesta) devolvería null, la pasarela también null y pago.aprobado() lanzaría
     * NullPointerException en vez de ReservaException: la prueba fallaría.
     */
    @Test
    @DisplayName("MK06 - RN4: más pasajeros que cupos (11 > 10) -> ReservaException, no cobra y cupos sin cambio")
    void mk06SinCuposSuficientes() {
        clienteYPaqueteExisten();

        ReservaException e = assertThrows(ReservaException.class,
                () -> service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 11, false, TARJETA));
        assertTrue(e.getMessage().contains("cupos"));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK07 - RN6: la pasarela rechaza el cobro -> PagoRechazadoException con el motivo, cupos sin cambio")
    void mk07PagoRechazado() {
        clienteYPaqueteExisten();
        when(calculadoraPrecio.calcular(any(), anyInt(), any(), anyBoolean())).thenReturn(new BigDecimal("2813.00"));
        when(pasarelaPago.cobrar(TARJETA, new BigDecimal("2813.00")))
                .thenReturn(ResultadoPago.rechazado("Fondos insuficientes"));

        PagoRechazadoException e = assertThrows(PagoRechazadoException.class,
                () -> service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA));
        assertTrue(e.getMessage().contains("Fondos insuficientes"));
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK08 - RN8: falla la notificación de confirmación -> la reserva igual se devuelve confirmada")
    void mk08FallaNotificacionDeConfirmacion() {
        clienteYPaqueteExisten();
        when(calculadoraPrecio.calcular(paquete, 2, CategoriaCliente.FRECUENTE, false))
                .thenReturn(new BigDecimal("2813.00"));
        when(pasarelaPago.cobrar(TARJETA, new BigDecimal("2813.00"))).thenReturn(ResultadoPago.aprobado("AUT123"));
        repositorioAsignaId(1L);
        doThrow(new RuntimeException("Servidor de correo caído")).when(notificador).enviarConfirmacion(any());

        Reserva reserva = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA);

        assertEquals(1L, reserva.getId());
        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals("AUT123", reserva.getCodigoAutorizacion());
        assertEquals(8, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK09 - RN7: se devuelve la reserva TAL COMO la devuelve el repositorio")
    void mk09DevuelveLaReservaDelRepositorio() {
        clienteYPaqueteExisten();
        when(calculadoraPrecio.calcular(paquete, 2, CategoriaCliente.FRECUENTE, false))
                .thenReturn(new BigDecimal("2813.00"));
        when(pasarelaPago.cobrar(TARJETA, new BigDecimal("2813.00"))).thenReturn(ResultadoPago.aprobado("AUT123"));
        Reserva persistida = new Reserva(cliente, paquete, 2, false, new BigDecimal("2813.00"), HOY);
        persistida.setId(99L);
        persistida.confirmar("AUT123");
        when(reservaRepository.guardar(any(Reserva.class))).thenReturn(persistida);

        Reserva reserva = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA);

        assertSame(persistida, reserva);
        assertEquals(99L, reserva.getId());
    }

    // =============================================================================== cancelar

    /** Reserva confirmada de 2 pasajeros cuyos cupos ya fueron descontados del paquete (10 -> 8). */
    private Reserva reservaConfirmada(String monto) {
        paquete.reservarCupos(2);
        Reserva reserva = new Reserva(cliente, paquete, 2, false, new BigDecimal(monto), HOY.minusDays(5));
        reserva.setId(1L);
        reserva.confirmar("AUT123");
        return reserva;
    }

    @Test
    @DisplayName("MK10 - RN9: la reserva no existe -> ReservaException")
    void mk10ReservaInexistente() {
        when(reservaRepository.buscarPorId(anyLong())).thenReturn(Optional.empty());

        ReservaException e = assertThrows(ReservaException.class, () -> service.cancelar(42L));
        assertTrue(e.getMessage().contains("42"));
    }

    @Test
    @DisplayName("MK11 - RN9: la reserva está PENDIENTE (no confirmada) -> ReservaException")
    void mk11ReservaPendiente() {
        Reserva pendiente = new Reserva(cliente, paquete, 2, false, new BigDecimal("2813.00"), HOY);
        when(reservaRepository.buscarPorId(5L)).thenReturn(Optional.of(pendiente));

        assertThrows(ReservaException.class, () -> service.cancelar(5L));
        assertEquals(EstadoReserva.PENDIENTE, pendiente.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK12 - RN9: la reserva ya está CANCELADA -> ReservaException, cupos sin cambio")
    void mk12ReservaYaCancelada() {
        Reserva cancelada = reservaConfirmada("2813.00");
        cancelada.cancelar();
        when(reservaRepository.buscarPorId(1L)).thenReturn(Optional.of(cancelada));

        assertThrows(ReservaException.class, () -> service.cancelar(1L));
        assertEquals(8, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK13 - RN10, RN11, RN13: 75 % de 1406.50 = 1054.88 (HALF_UP); reembolsa, cancela y libera cupos")
    void mk13CancelacionConReembolsoParcial() {
        Reserva reserva = reservaConfirmada("1406.50");
        when(reservaRepository.buscarPorId(1L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(75);
        // la pasarela solo aprueba si recibe el código de la operación y el monto exacto
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("1054.88"))).thenReturn(ResultadoPago.aprobado("R-1"));

        BigDecimal reembolso = service.cancelar(1L);

        assertEquals(new BigDecimal("1054.88"), reembolso);
        assertEquals(EstadoReserva.CANCELADA, reserva.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());                  // 8 + 2 liberados
    }

    @Test
    @DisplayName("MK14 - RN12: la pasarela rechaza el reembolso -> PagoRechazadoException, sigue CONFIRMADA y no libera cupos")
    void mk14ReembolsoRechazado() {
        Reserva reserva = reservaConfirmada("2813.00");
        when(reservaRepository.buscarPorId(1L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(any(Reserva.class), any(LocalDate.class))).thenReturn(90);
        when(pasarelaPago.reembolsar(anyString(), any(BigDecimal.class)))
                .thenReturn(ResultadoPago.rechazado("Operación no encontrada"));

        PagoRechazadoException e = assertThrows(PagoRechazadoException.class, () -> service.cancelar(1L));
        assertTrue(e.getMessage().contains("Operación no encontrada"));
        assertEquals(EstadoReserva.CONFIRMADA, reserva.getEstado());
        assertEquals(8, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK15 - RN10, RN13: 100 % (con seguro) y falla la notificación -> igual cancela y devuelve el total")
    void mk15ReembolsoTotalFallaNotificacion() {
        Reserva reserva = reservaConfirmada("2813.00");
        when(reservaRepository.buscarPorId(1L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(100);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("2813.00"))).thenReturn(ResultadoPago.aprobado("R-1"));
        doThrow(new RuntimeException("Servidor de correo caído"))
                .when(notificador).enviarCancelacion(any(Reserva.class), any(BigDecimal.class));

        BigDecimal reembolso = service.cancelar(1L);

        assertEquals(new BigDecimal("2813.00"), reembolso);
        assertEquals(EstadoReserva.CANCELADA, reserva.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }

    @Test
    @DisplayName("MK16 - RN10: 25 % de 2813.00 = 703.25 (escala 2)")
    void mk16PorcentajeConEscala() {
        Reserva reserva = reservaConfirmada("2813.00");
        when(reservaRepository.buscarPorId(1L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(25);
        when(pasarelaPago.reembolsar(eq("AUT123"), any(BigDecimal.class)))
                .thenAnswer(inv -> ResultadoPago.aprobado("R-" + inv.getArgument(1)));

        assertEquals(new BigDecimal("703.25"), service.cancelar(1L));
    }

    /**
     * DEF-02. RN11: si el reembolso es 0 NO debe recurrirse a la pasarela y la cancelación debe proceder
     * aunque la pasarela no esté disponible. El código usa "porcentaje >= 0" (debería ser "> 0"), así que
     * siempre llama a la pasarela. El stub es lenient() porque el código CORRECTO no debería usarlo.
     */
    @Test
    @Tag("defecto")
    @DisplayName("MK17 (DEF-02) - RN11, RN13: reembolso 0 % no recurre a la pasarela (fuera de servicio) y cancela")
    void mk17ReembolsoCeroNoUsaLaPasarela() {
        Reserva reserva = reservaConfirmada("2813.00");
        when(reservaRepository.buscarPorId(1L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(0);
        lenient().when(pasarelaPago.reembolsar(anyString(), any(BigDecimal.class)))
                .thenThrow(new IllegalStateException("Pasarela fuera de servicio"));

        BigDecimal reembolso = service.cancelar(1L);

        assertEquals(new BigDecimal("0.00"), reembolso);
        assertEquals(EstadoReserva.CANCELADA, reserva.getEstado());
        assertEquals(10, paquete.getCuposDisponibles());
    }
}
