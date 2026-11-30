package com.clubdeportivo.services.deporte;

import java.util.List;

import com.clubdeportivo.models.Deporte;
import com.clubdeportivo.dtos.deporte.DeporteFiltro;
import com.clubdeportivo.dtos.deporte.DeporteRequestDTO;
import com.clubdeportivo.dtos.deporte.EstadisticasDeporteDTO;

public interface IDeporteService {
    Deporte create(DeporteRequestDTO request);
    Deporte update(Long id, DeporteRequestDTO request);
    void delete(Long id);

    Deporte findById(Long id);
    List<Deporte> search(DeporteFiltro filtro);

    EstadisticasDeporteDTO getEstadisticas();
}
