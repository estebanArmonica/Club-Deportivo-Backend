package com.clubdeportivo.dtos.coordinacionclase;

import java.time.LocalDateTime;

import com.clubdeportivo.enums.coordinacion.EstadoCoordinacion;
import com.clubdeportivo.enums.coordinacion.TipoCoordinacion;

public record CoordinacionResponseDTO(
    Long id,
    Long grupoId,
    String grupoNombre,
    Long sucursalId,
    String sucursalNombre,
    Long alumnoId,
    String alumnoNombreCompleto,
    Long profesorId,
    String profesorNombreCompleto,
    Long encargadoId,
    String encargadoNombreCompleto,
    TipoCoordinacion tipo,
    String asunto,
    String mensaje,
    String respuestaEncargado,
    EstadoCoordinacion estado,
    LocalDateTime fechCreacion,
    LocalDateTime fechRespuesta
) {}
