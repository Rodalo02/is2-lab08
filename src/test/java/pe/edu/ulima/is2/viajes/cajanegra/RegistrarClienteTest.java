package pe.edu.ulima.is2.viajes.cajanegra;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.Cliente;
import pe.edu.ulima.is2.viajes.modelo.TipoDocumento;
import pe.edu.ulima.is2.viajes.repositorio.ClienteRepositoryEnMemoria;
import pe.edu.ulima.is2.viajes.servicio.RegistroClienteService;
import pe.edu.ulima.is2.viajes.servicio.ValidacionException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Parte B - Caja negra: partición equivalente + valores límite de RegistroClienteService#registrar.
 * La tabla de clases (V1..V8, NV1..NV27) está en el informe. Cada caso inválido cubre UNA sola clase
 * inválida; el resto de los datos son válidos.
 */
class RegistrarClienteTest {

    /** "Hoy" fijo: 27/11/2026. Quien nació el 27/11/2008 cumple 18 años hoy. */
    private static final LocalDate HOY = LocalDate.of(2026, 11, 27);
    private static final ZoneId ZONA = ZoneId.of("America/Lima");

    private ClienteRepositoryEnMemoria repositorio;
    private RegistroClienteService servicio;

    @BeforeEach
    void setUp() {
        repositorio = new ClienteRepositoryEnMemoria();
        Clock reloj = Clock.fixed(HOY.atStartOfDay(ZONA).toInstant(), ZONA);
        servicio = new RegistroClienteService(repositorio, reloj);
    }

    // ------------------------------------------------------------------------------ casos válidos

    @Test
    @DisplayName("CN01 - V1, V3, V5, V6, V7, V8: DNI en minúsculas, datos con espacios y mayúsculas")
    void cn01DniValido() {
        Cliente cliente = servicio.registrar("dni", " 12345678 ", "  José Peña Müller ",
                "Jose.Pena@Correo.PE", "1990-05-12");

        assertEquals(TipoDocumento.DNI, cliente.getTipoDocumento());
        assertEquals("12345678", cliente.getNumeroDocumento());
        assertEquals("José Peña Müller", cliente.getNombres());
        assertEquals("jose.pena@correo.pe", cliente.getEmail());          // R5: se guarda en minúsculas
        assertEquals(LocalDate.of(1990, 5, 12), cliente.getFechaNacimiento());
        assertEquals(CategoriaCliente.REGULAR, cliente.getCategoria());
        assertTrue(repositorio.buscarPorDocumento(TipoDocumento.DNI, "12345678").isPresent());
    }

    @Test
    @DisplayName("CN02 - V2, V4, V5, V6, V7, V8: pasaporte en minúsculas se guarda en MAYÚSCULAS")
    void cn02PasaporteValido() {
        Cliente cliente = servicio.registrar("Pasaporte", "ab12cd34", "John Smith", "john@mail.com",
                "1985-01-02");

        assertEquals(TipoDocumento.PASAPORTE, cliente.getTipoDocumento());
        assertEquals("AB12CD34", cliente.getNumeroDocumento());
        assertEquals(CategoriaCliente.REGULAR, cliente.getCategoria());
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    @DisplayName("CN03 - Límites inferiores: pasaporte de 6, nombre de 2 letras, cumple 18 años HOY")
    void cn03LimitesInferiores() {
        Cliente cliente = servicio.registrar("PASAPORTE", "AB1234", "Al", "a@b.co", "2008-11-27");

        assertEquals("AB1234", cliente.getNumeroDocumento());
        assertEquals("Al", cliente.getNombres());
        assertEquals(LocalDate.of(2008, 11, 27), cliente.getFechaNacimiento());
    }

    @Test
    @DisplayName("CN04 - Límites superiores: pasaporte de 12 y nombre de 60 caracteres")
    void cn04LimitesSuperiores() {
        String nombre60 = "María José " + "a".repeat(49);           // 11 + 49 = 60
        Cliente cliente = servicio.registrar("PASAPORTE", "ABCDEF123456", nombre60, "maria@viajes.com.pe",
                "1970-01-01");

        assertEquals(60, cliente.getNombres().length());
        assertEquals("ABCDEF123456", cliente.getNumeroDocumento());
    }

    @Test
    @DisplayName("CN05 - V5: mismo número pero distinto tipo de documento NO es duplicado")
    void cn05MismoNumeroDistintoTipo() {
        servicio.registrar("DNI", "12345678", "Ana Torres", "ana@correo.pe", "1990-05-12");
        Cliente pasaporte = servicio.registrar("PASAPORTE", "12345678", "Ana Torres", "ana@correo.pe",
                "1990-05-12");

        assertEquals(TipoDocumento.PASAPORTE, pasaporte.getTipoDocumento());
        assertEquals(2, repositorio.listar().size());
    }

    // ---------------------------------------------------------------------------- casos inválidos

    @ParameterizedTest(name = "{0} [{1}] -> campo {7}")
    @DisplayName("CN06..CN38 - Cada caso cubre una sola clase inválida")
    @CsvSource(delimiter = '|', nullValues = "NULL", textBlock = """
            CN06 | NV1  tipo nulo                 | NULL      | 12345678      | Ana Torres | ana@correo.pe | 1990-05-12 | tipoDocumento
            CN07 | NV2  tipo vacío                | '   '     | 12345678      | Ana Torres | ana@correo.pe | 1990-05-12 | tipoDocumento
            CN08 | NV3  tipo no soportado         | CE        | 12345678      | Ana Torres | ana@correo.pe | 1990-05-12 | tipoDocumento
            CN09 | NV4  número nulo               | DNI       | NULL          | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN10 | NV4  número vacío              | DNI       | '  '          | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN11 | NV5  DNI de 7 dígitos          | DNI       | 1234567       | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN12 | NV6  DNI de 9 dígitos          | DNI       | 123456789     | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN13 | NV7  DNI con letra             | DNI       | 1234567A      | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN14 | NV7  DNI con espacio interno   | DNI       | 1234 5678     | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN15 | NV8  pasaporte de 5            | PASAPORTE | AB123         | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN16 | NV9  pasaporte de 13           | PASAPORTE | ABCDEF1234567 | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN17 | NV10 pasaporte con guion       | PASAPORTE | AB-12345      | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN18 | NV10 pasaporte con Ñ           | PASAPORTE | ÑB123456      | Ana Torres | ana@correo.pe | 1990-05-12 | numeroDocumento
            CN19 | NV14 nombres nulos             | DNI       | 12345678      | NULL       | ana@correo.pe | 1990-05-12 | nombres
            CN20 | NV14 nombres vacíos            | DNI       | 12345678      | '    '     | ana@correo.pe | 1990-05-12 | nombres
            CN21 | NV15 nombre de 1 letra         | DNI       | 12345678      | ' A '      | ana@correo.pe | 1990-05-12 | nombres
            CN22 | NV17 nombre con dígito         | DNI       | 12345678      | Ana2       | ana@correo.pe | 1990-05-12 | nombres
            CN23 | NV17 nombre con guion          | DNI       | 12345678      | Ana-María  | ana@correo.pe | 1990-05-12 | nombres
            CN24 | NV18 correo nulo               | DNI       | 12345678      | Ana Torres | NULL          | 1990-05-12 | email
            CN25 | NV18 correo vacío              | DNI       | 12345678      | Ana Torres | ' '           | 1990-05-12 | email
            CN26 | NV19 correo sin @              | DNI       | 12345678      | Ana Torres | anacorreo.pe  | 1990-05-12 | email
            CN27 | NV20 dominio sin punto         | DNI       | 12345678      | Ana Torres | ana@correo    | 1990-05-12 | email
            CN28 | NV21 correo sin usuario        | DNI       | 12345678      | Ana Torres | @correo.pe    | 1990-05-12 | email
            CN29 | NV22 correo con dos @          | DNI       | 12345678      | Ana Torres | a@b@correo.pe | 1990-05-12 | email
            CN30 | NV23 fecha nula                | DNI       | 12345678      | Ana Torres | ana@correo.pe | NULL       | fechaNacimiento
            CN31 | NV23 fecha vacía               | DNI       | 12345678      | Ana Torres | ana@correo.pe | ' '        | fechaNacimiento
            CN32 | NV24 formato DD/MM/AAAA        | DNI       | 12345678      | Ana Torres | ana@correo.pe | 12/05/1990 | fechaNacimiento
            CN33 | NV24 mes sin cero              | DNI       | 12345678      | Ana Torres | ana@correo.pe | 1990-5-12  | fechaNacimiento
            CN34 | NV25 29/02 de año no bisiesto  | DNI       | 12345678      | Ana Torres | ana@correo.pe | 2001-02-29 | fechaNacimiento
            CN35 | NV25 mes 13                    | DNI       | 12345678      | Ana Torres | ana@correo.pe | 1990-13-01 | fechaNacimiento
            CN36 | NV26 cumple 18 mañana          | DNI       | 12345678      | Ana Torres | ana@correo.pe | 2008-11-28 | fechaNacimiento
            CN37 | NV27 fecha futura              | DNI       | 12345678      | Ana Torres | ana@correo.pe | 2027-01-01 | fechaNacimiento
            """)
    void casosInvalidos(String id, String clase, String tipo, String numero, String nombres, String email,
                        String fecha, String campoEsperado) {
        ValidacionException e = assertThrows(ValidacionException.class,
                () -> servicio.registrar(tipo, numero, nombres, email, fecha));

        assertEquals(campoEsperado, e.getCampo());
        assertTrue(repositorio.listar().isEmpty(), "No debe guardarse nada");
    }

    @Test
    @DisplayName("CN38 - NV16: nombre de 61 caracteres (límite superior + 1)")
    void cn38NombreDe61() {
        String nombre61 = "María José " + "a".repeat(50);
        ValidacionException e = assertThrows(ValidacionException.class,
                () -> servicio.registrar("DNI", "12345678", nombre61, "ana@correo.pe", "1990-05-12"));
        assertEquals("nombres", e.getCampo());
        assertTrue(repositorio.listar().isEmpty());
    }

    @Test
    @DisplayName("CN39 - NV11: DNI ya registrado")
    void cn39DniDuplicado() {
        servicio.registrar("DNI", "12345678", "Ana Torres", "ana@correo.pe", "1990-05-12");

        ValidacionException e = assertThrows(ValidacionException.class,
                () -> servicio.registrar("dni", " 12345678", "Otra Persona", "otra@correo.pe", "1980-01-01"));
        assertEquals("numeroDocumento", e.getCampo());
        assertEquals(1, repositorio.listar().size());
        assertEquals("Ana Torres", repositorio.listar().get(0).getNombres());
    }

    @Test
    @DisplayName("CN40 - NV12: pasaporte ya registrado (mismas mayúsculas)")
    void cn40PasaporteDuplicadoMismoCaso() {
        servicio.registrar("PASAPORTE", "AB123456", "John Smith", "john@mail.com", "1985-01-02");

        ValidacionException e = assertThrows(ValidacionException.class,
                () -> servicio.registrar("PASAPORTE", "AB123456", "Otra Persona", "otra@mail.com", "1980-01-01"));
        assertEquals("numeroDocumento", e.getCampo());
        assertEquals(1, repositorio.listar().size());
    }

    /**
     * DEF-01. R3 dice que en pasaportes la comparación de duplicados NO distingue mayúsculas.
     * El servicio busca el duplicado con el número tal como se escribió ("ab123456") y recién después
     * lo pasa a mayúsculas, por lo que no lo encuentra; luego el repositorio REEMPLAZA al cliente
     * existente "AB123456" por el nuevo (se pierden los datos del primer titular).
     */
    @Test
    @Tag("defecto")
    @DisplayName("CN41 (DEF-01) - NV13: pasaporte duplicado escrito en minúsculas debe rechazarse")
    void cn41PasaporteDuplicadoDistintoCaso() {
        servicio.registrar("PASAPORTE", "AB123456", "John Smith", "john@mail.com", "1985-01-02");

        ValidacionException e = assertThrows(ValidacionException.class,
                () -> servicio.registrar("PASAPORTE", "ab123456", "Otra Persona", "otra@mail.com", "1980-01-01"));
        assertEquals("numeroDocumento", e.getCampo());
        assertEquals("John Smith", repositorio.listar().get(0).getNombres());
    }
}
