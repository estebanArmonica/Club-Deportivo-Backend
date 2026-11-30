package com.clubdeportivo.mappers.categoria;

import java.util.List;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.categoria.CategoriaOpcionDTO;
import com.clubdeportivo.dtos.categoria.CategoriaResponseDTO;
import com.clubdeportivo.models.Categoria;

@Component
public class CategoriaMapper {
    public CategoriaResponseDTO toResponse(Categoria c) {
        return new CategoriaResponseDTO(
                c.getId(), c.getNombre(), c.getEdadMinima(), c.getEdadMaxima(), c.getActivo(),
                c.getDeporte() != null ? c.getDeporte().getId() : null
        );
    }

    public List<CategoriaResponseDTO> toResponseList(List<Categoria> categorias) {
        return categorias.stream().map(this::toResponse).toList();
    }

    public List<CategoriaOpcionDTO> toOpcionesList(List<Categoria> categorias) {
        return categorias.stream().map(c -> new CategoriaOpcionDTO(c.getId(), c.getNombre())).toList();
    }
}
