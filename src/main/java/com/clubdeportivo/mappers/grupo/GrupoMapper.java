package com.clubdeportivo.mappers.grupo;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.grupo.GrupoOpcionDTO;
import com.clubdeportivo.dtos.grupo.GrupoResponseDTO;
import com.clubdeportivo.models.Categoria;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.Sucursal;

import java.util.List;

@Component 
public class GrupoMapper {
    public GrupoResponseDTO toResponse(Grupo g) {
        Categoria c = g.getCate();
        Sucursal s = g.getSucursal();
        return new GrupoResponseDTO(
            g.getId(), g.getNombre(), g.getDiasSemana(), g.getHoraInicio(), g.getHoraFin(),
            g.getCapacidadMax(), g.getPrecioPorClase(), g.getActivo(),
            c != null ? c.getId() : null, c != null ? c.getNombre() : null,
            s != null ? s.getId() : null, s != null ? s.getNombre() : null
        );
    }

    public List<GrupoResponseDTO> toResponseList(List<Grupo> grupos) {
        return grupos.stream().map(this::toResponse).toList();
    }

    public List<GrupoOpcionDTO> toOpcionesList(List<Grupo> grupos) {
        return grupos.stream().map(g -> new GrupoOpcionDTO(g.getId(), g.getNombre())).toList();
    }    
}
