package com.clubdeportivo.dtos.coordinacionclase;

import com.clubdeportivo.enums.coordinacion.EstadoCoordinacion;
import com.clubdeportivo.enums.coordinacion.TipoCoordinacion;

public record CoordinacionFiltro(
    Long sucursalId, 
    Long grupoId, 
    EstadoCoordinacion estado, 
    TipoCoordinacion tipo
) {}
