package com.clubdeportivo.mappers.asistencia;

import java.util.List;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.asistencia.AsistenciaResponseDTO;
import com.clubdeportivo.models.Asistencia;

@Component 
public class AsistenciaMapper {
    public AsistenciaResponseDTO toResponse(Asistencia a) {
        return new AsistenciaResponseDTO(
                a.getId(), a.getAsistio(), a.getHoraLlegada(), a.getObservaciones(), a.getFechRegistro(),
                a.getClase() != null ? a.getClase().getId() : null,
                a.getPago() != null ? a.getPago().getId() : null
        );
    }

    public List<AsistenciaResponseDTO> toResponseList(List<Asistencia> lista) {
        return lista.stream().map(this::toResponse).toList();
    }
}
