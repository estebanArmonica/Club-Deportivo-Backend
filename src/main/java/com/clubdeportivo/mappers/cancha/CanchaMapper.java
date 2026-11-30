package com.clubdeportivo.mappers.cancha;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.cancha.CanchaOpcionDTO;
import com.clubdeportivo.dtos.cancha.CanchaResponseDTO;
import com.clubdeportivo.models.Cancha;

import java.util.List;

@Component 
public class CanchaMapper {
    public CanchaResponseDTO toResponse(Cancha c) {
        return new CanchaResponseDTO(
                c.getId(), c.getNombre(), c.getTipo(), c.getCapacidad(), c.getDisponible(),
                c.getSucursal() != null ? c.getSucursal().getId() : null
        );
    }

    public List<CanchaResponseDTO> toResponseList(List<Cancha> canchas) {
        return canchas.stream().map(this::toResponse).toList();
    }

    public List<CanchaOpcionDTO> toOpcionesList(List<Cancha> canchas) {
        return canchas.stream()
                .map(c -> new CanchaOpcionDTO(c.getId(), c.getNombre(), c.getTipo()))
                .toList();
    }
}
