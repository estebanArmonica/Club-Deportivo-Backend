package com.clubdeportivo.dtos.pago;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PagoPatchDTO(
    @NotBlank @Pattern(regexp = "(?i)pendiente|pagado|cancelado|reembolsado",
                message = "Estado no válido. Debe ser: pendiente, pagado, cancelado o reembolsado") String estado
) {}
