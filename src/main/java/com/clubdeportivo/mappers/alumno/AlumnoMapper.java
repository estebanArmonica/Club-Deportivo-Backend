package com.clubdeportivo.mappers.alumno;

import com.clubdeportivo.dtos.alumno.AlumnoResponseDTO;
import com.clubdeportivo.models.Alumno;
import com.clubdeportivo.models.Apoderado;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component 
public class AlumnoMapper {
    
    public AlumnoResponseDTO toResponse(Alumno a) {
        return new AlumnoResponseDTO(
            a.getId(),
            a.getUsuario().getNombre(), 
            a.getUsuario().getApellido(),
            a.getRut(),
            a.getFechNacimiento(),
            a.getFechInscripcion(),
            a.getSaludObservaciones(),
            a.getActivo(),
            a.getUsuario() != null ? a.getUsuario().getId() : null,
            a.getApoderados() == null 
                ? Set.of()
                : a.getApoderados().stream()
                    .map(Apoderado::getId)
                    .collect(Collectors.toSet())
        );
    }

    public List<AlumnoResponseDTO> toResponseList(List<Alumno> alumnos) {
        return alumnos.stream().map(this::toResponse).toList();
    }
}
