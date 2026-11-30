package com.clubdeportivo.dtos.pago;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PagoCreateDTO(
    @NotNull(message = "La inscripción es obligatoria") Long inscripcionId,
    @NotNull @Positive Integer monto,
    @NotBlank @Size(max = 50) String metodoPago,
    LocalDate fechPago, 
    @Pattern(regexp = "(?i)pendiente|pagado",
            message = "Al crear, el estado debe ser pendiente o pagado") String estado,  // opcional
    String observaciones
) {}
