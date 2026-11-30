package com.clubdeportivo.services.clase;

import com.clubdeportivo.dtos.clase.ClaseFiltro;
import com.clubdeportivo.dtos.clase.ClaseRequestDTO;
import com.clubdeportivo.dtos.clase.EstadisticasClaseDTO;
import com.clubdeportivo.models.Clase;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IClaseService {
    Clase create(ClaseRequestDTO request);
    Clase update(Long id, ClaseRequestDTO request);
    Clase cambiarEstado(Long id, String nuevoEstado);
    void deleteLogical(Long id);

    Clase findById(Long id);
    List<Clase> search(ClaseFiltro filtro);
    Page<Clase> search(ClaseFiltro filtro, Pageable pageable);

    EstadisticasClaseDTO getEstadisticas();
}
