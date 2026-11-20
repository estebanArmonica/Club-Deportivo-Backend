package com.clubdeportivo.mappers.apoderado;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.apoderado.ApoderadoResponseDTO;
import com.clubdeportivo.models.Alumno;
import com.clubdeportivo.models.Apoderado;

@Component 
public class ApoderadoMapper {
    public ApoderadoResponseDTO toResponse(Apoderado a) {
        return new ApoderadoResponseDTO(
                a.getId(), a.getNombre(), a.getApellido(), a.getRut(),
                a.getParentesco(), a.getContacto(),
                a.getUsuario() != null ? a.getUsuario().getId() : null,
                a.getAlumnos() == null ? Set.of()
                        : a.getAlumnos().stream().map(Alumno::getId).collect(Collectors.toSet())
        );
    }

    public List<ApoderadoResponseDTO> toResponseList(List<Apoderado> apoderados) {
        return apoderados.stream().map(this::toResponse).toList();
    }
}
