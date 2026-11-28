package pe.edu.ulima.is2.viajes.reportes;

import pe.edu.ulima.is2.viajes.modelo.Reserva;

import java.util.Locale;

/** Acumula la cantidad de reservas, de pasajeros y el monto vendido de un grupo de reservas. */
final class TotalesVentas {

    private int reservas;
    private int pasajeros;
    private double monto;

    void agregar(Reserva reserva) {
        reservas++;
        pasajeros = pasajeros + reserva.getPasajeros();
        monto = monto + reserva.getMontoTotal().doubleValue();
    }

    TotalesVentas sumar(TotalesVentas otros) {
        TotalesVentas suma = new TotalesVentas();
        suma.reservas = reservas + otros.reservas;
        suma.pasajeros = pasajeros + otros.pasajeros;
        suma.monto = monto + otros.monto;
        return suma;
    }

    double monto() {
        return monto;
    }

    /** Ej.: "Nacional:      3 reservas, 8 pasajeros, S/ 8917.00" */
    String linea(String etiqueta) {
        return etiqueta + reservas + " reservas, " + pasajeros + " pasajeros, S/ "
                + String.format(Locale.US, "%.2f", monto) + "\n";
    }
}
