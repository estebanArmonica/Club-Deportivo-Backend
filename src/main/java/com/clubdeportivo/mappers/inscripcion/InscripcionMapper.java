package com.clubdeportivo.mappers.inscripcion;

import java.util.List;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.inscripcion.InscripcionResponseDTO;
import com.clubdeportivo.models.Alumno;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.Inscripcion;

@Component
public class InscripcionMapper {
    public InscripcionResponseDTO toResponse(Inscripcion i) {
        Alumno a = i.getAlumno();
        Grupo g = i.getGrupo();
        return new InscripcionResponseDTO(
            i.getId(), i.getFechInscripcion(), i.getFechInicio(), i.getFechFin(),
            i.getEstado(), i.getMetodoPago(),
            a != null ? a.getId() : null, a != null ? a.getRut() : null,
            g != null ? g.getId() : null, g != null ? g.getNombre() : null
        );
    }

    public List<InscripcionResponseDTO> toResponseList(List<Inscripcion> lista) {
        return lista.stream().map(this::toResponse).toList();
    }
}
