package com.clubdeportivo.mappers.profesorgrupo;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoResponseDTO;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.ProfesorGrupo;
import com.clubdeportivo.models.Usuario;

import java.util.List;

@Component 
public class ProfesorGrupoMapper {
    public ProfesorGrupoResponseDTO toResponse(ProfesorGrupo p) {
        Usuario u = p.getUser();
        Grupo g = p.getGrupo();
        return new ProfesorGrupoResponseDTO(
            p.getId().getIdProfesor(), u != null ? u.getNombre() + " " + u.getApellido() : null,
            p.getId().getIdGrupo(), g != null ? g.getNombre() : null,
            p.getFechCreacion(), p.getActivo()
        );
    }

    public List<ProfesorGrupoResponseDTO> toResponseList(List<ProfesorGrupo> lista) {
        return lista.stream().map(this::toResponse).toList();
    }
}
