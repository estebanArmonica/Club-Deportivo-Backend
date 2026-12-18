package com.clubdeportivo.services.inscripcion;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.clubdeportivo.dtos.inscripcion.EstadisticasInscripcionDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionCreateDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionFiltro;
import com.clubdeportivo.dtos.inscripcion.InscripcionUpdateDTO;
import com.clubdeportivo.models.Inscripcion;

public interface IInscripcionService {
    Inscripcion create(InscripcionCreateDTO request, boolean esAdmin);
    Inscripcion update(Long id, InscripcionUpdateDTO request);
    Inscripcion cambiarEstado(Long id, String nuevoEstado);
    void deletePhysical(Long id);

    Inscripcion findById(Long id);
    List<Inscripcion> search(InscripcionFiltro filtro);
    Page<Inscripcion> search(InscripcionFiltro filtro, Pageable pageable);

    EstadisticasInscripcionDTO getEstadisticas();
}
