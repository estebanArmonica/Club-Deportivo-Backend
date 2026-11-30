package com.clubdeportivo.services.profesorgrupo;

import java.util.List;

import com.clubdeportivo.dtos.profesorgrupo.EstadisticasProfesorGrupoDTO;
import com.clubdeportivo.dtos.profesorgrupo.GrupoResumenProfesorDTO;
import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoCreateDTO;
import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoFiltro;
import com.clubdeportivo.models.ProfesorGrupo;
public interface IProfesorGrupoService {
    ProfesorGrupo create(ProfesorGrupoCreateDTO request);
    ProfesorGrupo cambiarActivo(ProfesorGrupo.ProfesorGrupoId id, boolean activo);
    void deleteLogical(ProfesorGrupo.ProfesorGrupoId id);

    ProfesorGrupo findById(ProfesorGrupo.ProfesorGrupoId id);
    List<ProfesorGrupo> search(ProfesorGrupoFiltro filtro);

    List<GrupoResumenProfesorDTO> getResumenByProfesor(Long profesorId);
    EstadisticasProfesorGrupoDTO getEstadisticas();
}
