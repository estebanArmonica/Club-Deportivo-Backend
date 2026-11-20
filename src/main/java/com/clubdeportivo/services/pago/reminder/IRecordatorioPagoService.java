package com.clubdeportivo.services.pago.reminder;

public interface IRecordatorioPagoService {
    void procesarRecordatorios();
    String generarVistaPrevia(String nombreApoderado, String nombreAlumno, String fechaVencimiento, double monto);
}
