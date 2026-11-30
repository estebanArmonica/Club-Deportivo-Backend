package com.clubdeportivo.services.grupo;

import com.clubdeportivo.dtos.grupo.CuposGrupoDTO;
import com.clubdeportivo.dtos.grupo.EstadisticasGrupoDTO;
import com.clubdeportivo.dtos.grupo.GrupoFiltro;
import com.clubdeportivo.dtos.grupo.GrupoRequestDTO;
import com.clubdeportivo.models.Grupo;

import java.util.List;

public interface IGrupoService {
    Grupo create(GrupoRequestDTO request);
    Grupo update(Long id, GrupoRequestDTO request);
    void delete(Long id);

    Grupo findById(Long id);
    List<Grupo> search(GrupoFiltro filtro);
    CuposGrupoDTO getCupos(Long id);

    EstadisticasGrupoDTO getEstadisticas();
}
