package com.clubdeportivo.dtos.reserva;

import java.time.LocalDate;
import java.time.LocalTime;

public record ReservaResponseDTO(
    Long id, 
    LocalDate fechReserva, 
    LocalTime horaReserva, 
    LocalTime horaFin,
    String estado, 
    String observaciones, 
    LocalDate fechCreacion,
    Long equipoId, 
    String equipoNombre,
    Long canchaId, 
    String canchaNombre
) {}
