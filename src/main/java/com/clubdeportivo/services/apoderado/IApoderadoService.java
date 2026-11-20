package com.clubdeportivo.services.apoderado;

import com.clubdeportivo.dtos.apoderado.ApoderadoAlumnosDTO;
import com.clubdeportivo.dtos.apoderado.ApoderadoCreateDTO;
import com.clubdeportivo.dtos.apoderado.ApoderadoUpdateDTO;
import com.clubdeportivo.dtos.apoderado.CuotaApoderadoDTO;
import com.clubdeportivo.dtos.apoderado.ParentescoCountDTO;
import com.clubdeportivo.models.Apoderado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface IApoderadoService {
    Apoderado create(ApoderadoCreateDTO request);
    Apoderado update(Long id, ApoderadoUpdateDTO request);
    void deletePhysical(Long id);

    Apoderado findById(Long id);
    Apoderado findByIdWithAlumnos(Long id);
    List<Apoderado> findAll();
    Page<Apoderado> findAll(Pageable pageable);
    List<Apoderado> findAllWithAlumnos();
    List<Apoderado> findByParentesco(String parentesco);
    List<Apoderado> searchByContacto(String contacto);
    List<Apoderado> findByAlumno(Long alumnoId);
    List<Apoderado> findByAlumnoRut(String rut);
    List<Apoderado> findByGrupo(Long grupoId);

    List<ParentescoCountDTO> countApoderadosByParentesco();
    List<ApoderadoAlumnosDTO> findApoderadosConMasAlumnos();
    List<CuotaApoderadoDTO> getDashboardByApoderado(Long apoderadoId);
}
