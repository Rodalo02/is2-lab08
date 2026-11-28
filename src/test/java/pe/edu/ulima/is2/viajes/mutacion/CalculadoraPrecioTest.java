package pe.edu.ulima.is2.viajes.mutacion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import pe.edu.ulima.is2.viajes.modelo.CategoriaCliente;
import pe.edu.ulima.is2.viajes.modelo.PaqueteTuristico;
import pe.edu.ulima.is2.viajes.modelo.TipoDestino;
import pe.edu.ulima.is2.viajes.servicio.CalculadoraPrecio;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Suite heredada MEJORADA (Parte D3). La versión original ejecutaba el 100 % de las líneas pero solo
 * comprobaba "no es null" / "es mayor que cero": su mutation score era 25 %. Ahora cada caso compara
 * el monto EXACTO calculado a mano desde las reglas P1-P8 y se agregan valores límite.
 *
 * Precio base de todos los casos: S/ 1000.00 por persona (salvo P8).
 * Temporada baja = mayo; temporada alta = diciembre, enero, febrero o julio.
 */
class CalculadoraPrecioTest {

    private static final LocalDate TEMPORADA_BAJA = LocalDate.of(2027, 5, 10);

    private final CalculadoraPrecio calculadora = new CalculadoraPrecio();

    private PaqueteTuristico paquete(TipoDestino tipo, LocalDate salida) {
        return new PaqueteTuristico("P-01", "Destino", tipo, salida, 5, new BigDecimal("1000.00"), 30);
    }

    private BigDecimal nacionalBaja(int pasajeros, CategoriaCliente categoria) {
        return calculadora.calcular(paquete(TipoDestino.NACIONAL, TEMPORADA_BAJA), pasajeros, categoria, false);
    }

    // ------------------------------------------------- casos heredados, ahora con aserciones exactas

    @Test
    @DisplayName("Un pasajero regular en temporada baja: 1000.00")
    void unPasajeroRegular() {
        assertEquals(new BigDecimal("1000.00"), nacionalBaja(1, CategoriaCliente.REGULAR));
    }

    @Test
    @DisplayName("Temporada alta (enero): 2 x 1000 + 15 % = 2300.00")
    void temporadaAlta() {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.NACIONAL, LocalDate.of(2027, 1, 10)),
                2, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("2300.00"), total);
    }

    @Test
    @DisplayName("Grupo mediano frecuente en julio: 5750 - (5 % + 3 %) = 5290.00")
    void grupoMediano() {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.NACIONAL, LocalDate.of(2027, 7, 10)),
                5, CategoriaCliente.FRECUENTE, false);
        assertEquals(new BigDecimal("5290.00"), total);
    }

    @Test
    @DisplayName("Grupo grande VIP con seguro internacional en diciembre: 11500 - 15 % + 10 x 60 = 10375.00")
    void grupoGrandeVip() {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.INTERNACIONAL, LocalDate.of(2027, 12, 1)),
                10, CategoriaCliente.VIP, true);
        assertEquals(new BigDecimal("10375.00"), total);
    }

    @Test
    @DisplayName("Seguro nacional en febrero: 3450 + 3 x 35 = 3555.00")
    void seguroNacional() {
        BigDecimal conSeguro = calculadora.calcular(paquete(TipoDestino.NACIONAL, LocalDate.of(2027, 2, 1)),
                3, CategoriaCliente.REGULAR, true);
        assertEquals(new BigDecimal("3555.00"), conSeguro);
    }

    @Test
    @DisplayName("Más de 20 pasajeros no se permite")
    void demasiadosPasajeros() {
        assertThrows(IllegalArgumentException.class, () -> calculadora.calcular(
                paquete(TipoDestino.NACIONAL, LocalDate.of(2027, 5, 10)), 25, CategoriaCliente.REGULAR, false));
    }

    // -------------------------------------------------------------- P1: límites de pasajeros

    @ParameterizedTest(name = "P1 - {0} pasajeros -> IllegalArgumentException")
    @DisplayName("P1 - Fuera de rango: 0, 21 y negativo")
    @ValueSource(ints = {0, 21, -1})
    void pasajerosFueraDeRango(int pasajeros) {
        assertThrows(IllegalArgumentException.class, () -> nacionalBaja(pasajeros, CategoriaCliente.REGULAR));
    }

    @Test
    @DisplayName("P1/P4 - Límite superior válido: 20 pasajeros -> 20000 - 10 % = 18000.00")
    void veintePasajeros() {
        assertEquals(new BigDecimal("18000.00"), nacionalBaja(20, CategoriaCliente.REGULAR));
    }

    // ------------------------------------------------------------- P3: temporada alta por mes

    @ParameterizedTest(name = "P3 - mes {0}: {1}")
    @DisplayName("P3 - Recargo del 15 % solo en diciembre, enero, febrero y julio")
    @CsvSource({
            "1, 1150.00", "2, 1150.00", "3, 1000.00", "4, 1000.00", "5, 1000.00", "6, 1000.00",
            "7, 1150.00", "8, 1000.00", "9, 1000.00", "10, 1000.00", "11, 1000.00", "12, 1150.00"
    })
    void temporadaPorMes(int mes, String esperado) {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.NACIONAL, LocalDate.of(2027, mes, 15)),
                1, CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal(esperado), total);
    }

    // --------------------------------------------------------- P4: descuento por grupo (límites)

    @ParameterizedTest(name = "P4 - {0} pasajeros regulares -> {1}")
    @DisplayName("P4 - Límites del descuento por grupo: 3 / 4 (5 %) / 7 / 8 (10 %)")
    @CsvSource({"3, 3000.00", "4, 3800.00", "7, 6650.00", "8, 7200.00"})
    void descuentoPorGrupo(int pasajeros, String esperado) {
        assertEquals(new BigDecimal(esperado), nacionalBaja(pasajeros, CategoriaCliente.REGULAR));
    }

    // ------------------------------------------------- P5 y P6: categoría, suma y tope de 15 %

    @ParameterizedTest(name = "P5/P6 - {0} pasajeros {1} -> {2}")
    @DisplayName("P5/P6 - Descuento por categoría y suma de descuentos con tope de 15 %")
    @CsvSource({
            "1, FRECUENTE, 970.00",    // 3 %
            "1, VIP,       930.00",    // 7 %
            "4, FRECUENTE, 3680.00",   // 5 + 3 = 8 %
            "4, VIP,       3520.00",   // 5 + 7 = 12 %
            "8, FRECUENTE, 6960.00",   // 10 + 3 = 13 %
            "8, VIP,       6800.00"    // 10 + 7 = 17 % -> tope 15 %
    })
    void descuentosCombinados(int pasajeros, CategoriaCliente categoria, String esperado) {
        assertEquals(new BigDecimal(esperado), nacionalBaja(pasajeros, categoria));
    }

    @Test
    @DisplayName("P6 - El descuento se aplica sobre el subtotal YA recargado: 8 VIP en julio = 9200 - 15 % = 7820.00")
    void descuentoSobreSubtotalConRecargo() {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.NACIONAL, LocalDate.of(2027, 7, 1)),
                8, CategoriaCliente.VIP, false);
        assertEquals(new BigDecimal("7820.00"), total);
    }

    // ---------------------------------------------------------------------------- P7: seguro

    @Test
    @DisplayName("P7 - Seguro nacional: 1000 + 35 = 1035.00")
    void seguroNacionalUnPasajero() {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.NACIONAL, TEMPORADA_BAJA), 1,
                CategoriaCliente.REGULAR, true);
        assertEquals(new BigDecimal("1035.00"), total);
    }

    @Test
    @DisplayName("P7 - Seguro internacional por pasajero: 3000 + 3 x 60 = 3180.00")
    void seguroInternacional() {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.INTERNACIONAL, TEMPORADA_BAJA), 3,
                CategoriaCliente.REGULAR, true);
        assertEquals(new BigDecimal("3180.00"), total);
    }

    @Test
    @DisplayName("P7 - Sin seguro, un destino internacional cuesta lo mismo que uno nacional")
    void internacionalSinSeguro() {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.INTERNACIONAL, TEMPORADA_BAJA), 3,
                CategoriaCliente.REGULAR, false);
        assertEquals(new BigDecimal("3000.00"), total);
    }

    @Test
    @DisplayName("P7 - El seguro NO recibe descuento: 8 VIP internacional = 6800 + 8 x 60 = 7280.00")
    void seguroSinDescuento() {
        BigDecimal total = calculadora.calcular(paquete(TipoDestino.INTERNACIONAL, TEMPORADA_BAJA), 8,
                CategoriaCliente.VIP, true);
        assertEquals(new BigDecimal("7280.00"), total);
    }

    // ------------------------------------------------------------------------- P8: redondeo

    @Test
    @DisplayName("P8 - Redondeo HALF_UP a 2 decimales: 100.50 - 3 % = 97.485 -> 97.49")
    void redondeoHalfUp() {
        PaqueteTuristico barato = new PaqueteTuristico("P-02", "Lima", TipoDestino.NACIONAL, TEMPORADA_BAJA, 1,
                new BigDecimal("100.50"), 30);
        assertEquals(new BigDecimal("97.49"), calculadora.calcular(barato, 1, CategoriaCliente.FRECUENTE, false));
    }
}
