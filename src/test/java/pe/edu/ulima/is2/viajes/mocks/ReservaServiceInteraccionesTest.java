package pe.edu.ulima.is2.viajes.mocks;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.edu.ulima.is2.viajes.integracion.Notificador;
import pe.edu.ulima.is2.viajes.integracion.PasarelaPago;
import pe.edu.ulima.is2.viajes.integracion.ResultadoPago;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.Reserva;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;
import pe.edu.ulima.is2.viajes.modelo.TipoDocumento;
import pe.edu.ulima.is2.viajes.repositorio.ClienteRepository;
import pe.edu.ulima.is2.viajes.repositorio.PaqueteRepository;
import pe.edu.ulima.is2.viajes.repositorio.ReservaRepository;
import pe.edu.ulima.is2.viajes.servicio.CalculadoraPrecio;
import pe.edu.ulima.is2.viajes.servicio.PoliticaCancelacion;
import pe.edu.ulima.is2.viajes.servicio.ReservaService;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Parte D5 - Mejora de la suite tras ejecutar PIT sobre toda la aplicación.
 *
 * PIT mostró que sobrevivían los mutantes "removed call to PaqueteRepository::guardar" en reservar() y
 * cancelar(): con stubs solo se observa el estado del objeto PaqueteTuristico (que se modifica en memoria),
 * pero nunca si el cambio se PERSISTE. Ese comportamiento es una interacción con un colaborador, así que
 * se comprueba con mocks (verify), técnica que la Parte C no permitía (ver respuesta C4-c).
 */
@ExtendWith(MockitoExtension.class)
class ReservaServiceInteraccionesTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 27);
    private static final String TARJETA = "4111111111111111";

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
    @DisplayName("MK-I01 - D5: al reservar se PERSISTE el paquete con los cupos descontados y se notifica")
    void reservarPersisteElPaqueteYNotifica() {
        when(clienteRepository.buscarPorDocumento(TipoDocumento.DNI, "45678912")).thenReturn(Optional.of(cliente));
        when(paqueteRepository.buscarPorCodigo("CUS-01")).thenReturn(Optional.of(paquete));
        when(calculadoraPrecio.calcular(paquete, 2, CategoriaCliente.FRECUENTE, false))
                .thenReturn(new BigDecimal("2813.00"));
        when(pasarelaPago.cobrar(TARJETA, new BigDecimal("2813.00"))).thenReturn(ResultadoPago.aprobado("AUT123"));
        when(reservaRepository.guardar(any(Reserva.class))).thenAnswer(inv -> inv.getArgument(0));

        Reserva reserva = service.reservar(TipoDocumento.DNI, "45678912", "CUS-01", 2, false, TARJETA);

        verify(paqueteRepository).guardar(paquete);
        verify(notificador).enviarConfirmacion(reserva);
    }

    @Test
    @DisplayName("MK-I02 - D5: al cancelar se PERSISTEN el paquete (cupos liberados) y la reserva, y se notifica")
    void cancelarPersisteYNotifica() {
        paquete.reservarCupos(2);
        Reserva reserva = new Reserva(cliente, paquete, 2, false, new BigDecimal("2813.00"), HOY.minusDays(5));
        reserva.setId(1L);
        reserva.confirmar("AUT123");
        when(reservaRepository.buscarPorId(1L)).thenReturn(Optional.of(reserva));
        when(politicaCancelacion.porcentajeReembolso(reserva, HOY)).thenReturn(90);
        when(pasarelaPago.reembolsar("AUT123", new BigDecimal("2531.70"))).thenReturn(ResultadoPago.aprobado("R-1"));

        service.cancelar(1L);

        verify(paqueteRepository).guardar(paquete);
        verify(reservaRepository).guardar(reserva);
        verify(notificador).enviarCancelacion(eq(reserva), eq(new BigDecimal("2531.70")));
    }
}
