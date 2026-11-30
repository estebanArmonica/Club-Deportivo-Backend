package com.clubdeportivo.dtos.profesorgrupo;

import jakarta.validation.constraints.NotNull;

public record ProfesorGrupoCreateDTO(
    @NotNull (message = "El profesor es obligatorio") Long profesorId,
    @NotNull(message = "El grupo es obligatorio") Long grupoId
) {
    
}
