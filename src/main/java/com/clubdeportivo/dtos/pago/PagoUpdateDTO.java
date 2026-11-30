package com.clubdeportivo.dtos.pago;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PagoUpdateDTO(
    @NotNull @Positive Integer monto,
    @NotNull LocalDate fechPago,
    @NotBlank @Size(max = 50) String metodoPago,
    String observaciones
) {}
