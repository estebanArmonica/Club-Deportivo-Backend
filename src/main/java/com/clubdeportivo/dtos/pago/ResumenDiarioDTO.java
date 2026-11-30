package com.clubdeportivo.dtos.pago;

import java.time.LocalDate;

public record ResumenDiarioDTO(
    LocalDate fecha, long cantidad, long total
) {}
