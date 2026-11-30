package com.clubdeportivo.dtos.encargadosucursal;

import java.time.LocalDate;

public record EncargadoSucursalResponseDTO(
    Long sucursalId, 
    String sucursalNombre,
    Long usuarioId, 
    String usuarioNombre,
    String turno, 
    LocalDate fechAsignacion, 
    Boolean activo
) {}
