package com.clubdeportivo.services.asistencia;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.clubdeportivo.dtos.asistencia.AsistenciaCreateDTO;
import com.clubdeportivo.dtos.asistencia.AsistenciaFiltro;
import com.clubdeportivo.dtos.asistencia.AsistenciaUpdateDTO;
import com.clubdeportivo.dtos.asistencia.EstadisticasAsistenciaDTO;
import com.clubdeportivo.models.Asistencia;

public interface IAsistenciaService {
    Asistencia create(AsistenciaCreateDTO request);
    Asistencia update(Long id, AsistenciaUpdateDTO request);
    Asistencia marcarAsistencia(Long id, boolean asistio);
    void deletePhysical(Long id);

    Asistencia findById(Long id);
    List<Asistencia> findAll();
    Page<Asistencia> findAll(Pageable pageable);
    List<Asistencia> search(AsistenciaFiltro filtro);

    EstadisticasAsistenciaDTO getEstadisticas();
}
