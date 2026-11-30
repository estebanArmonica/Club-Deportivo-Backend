package com.clubdeportivo.dtos.cancha;

import java.util.List;

public record EstadisticasCanchaDTO(
    Long total, Long disponibles, Long noDisponibles,
    List<ConteoCanchaDTO> porTipo,
    List<ConteoCanchaDTO> disponiblesPorTipo,
    List<ConteoCanchaDTO> porSucursal,
    List<ConteoCanchaDTO> disponiblesPorSucursal,
    Double capacidadPromedio,
    Long capacidadTotal
) {}
