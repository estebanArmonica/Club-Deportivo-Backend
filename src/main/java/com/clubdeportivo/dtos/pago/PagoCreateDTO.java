package com.clubdeportivo.dtos.pago;

import java.time.LocalDate;
import java.time.YearMonth;

import org.springframework.format.annotation.DateTimeFormat;

import com.clubdeportivo.enums.pago.PlazoPago;
import com.clubdeportivo.enums.pago.TipoPago;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PagoCreateDTO(
    @NotNull Long inscripcionId,
    @NotNull TipoPago tipo,
    @NotNull @Positive Integer monto,
    @NotBlank @Size(max = 50) String metodoPago,
    @DateTimeFormat(pattern = "yyyy-MM") YearMonth periodo, // en caso de ser mensualidad
    PlazoPago plazo, // en caso de ser matricula
    LocalDate fechPago, 
    @Pattern(regexp = "(?i)pendiente|pagado") String estado,
    String observaciones
) {}
