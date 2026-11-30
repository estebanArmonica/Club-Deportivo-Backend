package com.clubdeportivo.services.equipo;

import java.util.List;

import com.clubdeportivo.dtos.equipo.EquipoFiltro;
import com.clubdeportivo.dtos.equipo.EquipoRequestDTO;
import com.clubdeportivo.dtos.equipo.EstadisticasEquipoDTO;
import com.clubdeportivo.models.Equipo;

public interface IEquipoService {
    Equipo create(EquipoRequestDTO request);
    Equipo update(Long id, EquipoRequestDTO request);
    Equipo asignarCapitan(Long equipoId, Long capitanId);
    void deleteLogical(Long id);

    Equipo findById(Long id);
    List<Equipo> search(EquipoFiltro filtro);

    EstadisticasEquipoDTO getEstadisticas();
}
