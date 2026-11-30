package com.clubdeportivo.mappers.clase;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.clase.ClaseResponseDTO;
import com.clubdeportivo.models.Clase;

import java.util.List;

@Component 
public class ClaseMapper {
    public ClaseResponseDTO toResponse(Clase c) {
        return new ClaseResponseDTO(
                c.getId(), c.getFechClase(), c.getHoraInicio(), c.getHoraFin(),
                c.getEstado(), c.getActivo(),
                c.getGrupo() != null ? c.getGrupo().getId() : null
        );
    }

    public List<ClaseResponseDTO> toResponseList(List<Clase> clases) {
        return clases.stream().map(this::toResponse).toList();
    }
}
