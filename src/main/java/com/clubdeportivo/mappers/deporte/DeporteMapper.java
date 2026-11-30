package com.clubdeportivo.mappers.deporte;

import java.util.List;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.deporte.DeporteOpcionDTO;
import com.clubdeportivo.dtos.deporte.DeporteResponseDTO;
import com.clubdeportivo.models.Deporte;

@Component
public class DeporteMapper {
    public DeporteResponseDTO toResponse(Deporte d) {
        return new DeporteResponseDTO(d.getId(), d.getNombre(), d.getDescripcion(), d.getActivo());
    }

    public List<DeporteResponseDTO> toResponseList(List<Deporte> deportes) {
        return deportes.stream().map(this::toResponse).toList();
    }

    public List<DeporteOpcionDTO> toOpcionesList(List<Deporte> deportes) {
        return deportes.stream().map(d -> new DeporteOpcionDTO(d.getId(), d.getNombre())).toList();
    }
}
