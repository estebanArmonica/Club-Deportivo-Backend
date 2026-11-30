package com.clubdeportivo.dtos.reserva;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ReservaPatchDTO(
    @NotBlank @Pattern(regexp = "(?i)pendiente|confirmada|cancelada|completada",
                message = "Estado no válido. Debe ser: pendiente, confirmada, cancelada o completada") String estado
) {}
