package com.clubdeportivo.mappers.equipo;

import java.util.List;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.equipo.EquipoOpcionDTO;
import com.clubdeportivo.dtos.equipo.EquipoResponseDTO;
import com.clubdeportivo.models.Equipo;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.Usuario;

@Component
public class EquipoMapper {
    public EquipoResponseDTO toResponse(Equipo e) {
        Grupo g = e.getGrupo();
        Usuario u = e.getUser();
        return new EquipoResponseDTO(
            e.getId(), e.getNombre(), e.getActivo(), e.getFechCreacion(),
            g != null ? g.getId() : null, g != null ? g.getNombre() : null,
            u != null ? u.getId() : null, u != null ? u.getNombre() + " " + u.getApellido() : null
        );
    }

    public List<EquipoResponseDTO> toResponseList(List<Equipo> equipos) {
        return equipos.stream().map(this::toResponse).toList();
    }

    public List<EquipoOpcionDTO> toOpcionesList(List<Equipo> equipos) {
        return equipos.stream().map(e -> new EquipoOpcionDTO(e.getId(), e.getNombre())).toList();
    }
}
