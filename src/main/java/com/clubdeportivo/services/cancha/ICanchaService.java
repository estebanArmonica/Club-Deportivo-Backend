package com.clubdeportivo.services.cancha;

import com.clubdeportivo.dtos.cancha.CanchaFiltro;
import com.clubdeportivo.dtos.cancha.CanchaRequestDTO;
import com.clubdeportivo.dtos.cancha.EstadisticasCanchaDTO;
import com.clubdeportivo.models.Cancha;

import java.util.List;

public interface ICanchaService {
    Cancha create(CanchaRequestDTO request);
    Cancha update(Long id, CanchaRequestDTO request);
    Cancha cambiarDisponibilidad(Long id, boolean disponible);
    void delete(Long id);

    Cancha findById(Long id);
    List<Cancha> search(CanchaFiltro filtro);
    List<String> getTiposDisponibles();

    EstadisticasCanchaDTO getEstadisticas();
}
