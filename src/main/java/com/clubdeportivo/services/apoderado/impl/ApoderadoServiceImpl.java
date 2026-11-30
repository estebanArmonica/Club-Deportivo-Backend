package com.clubdeportivo.services.apoderado.impl;

import com.clubdeportivo.dtos.apoderado.ApoderadoAlumnosDTO;
import com.clubdeportivo.dtos.apoderado.ApoderadoCreateDTO;
import com.clubdeportivo.dtos.apoderado.ApoderadoUpdateDTO;
import com.clubdeportivo.dtos.apoderado.CuotaApoderadoDTO;
import com.clubdeportivo.dtos.apoderado.ParentescoCountDTO;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Apoderado;
import com.clubdeportivo.models.Inscripcion;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IAlumnoRepository;
import com.clubdeportivo.repositories.IApoderadoRepository;
import com.clubdeportivo.repositories.IInscripcionRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.services.apoderado.IApoderadoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class ApoderadoServiceImpl implements IApoderadoService {
    private final IApoderadoRepository apoderadoRepository;
    private final IAlumnoRepository alumnoRepository;
    private final IInscripcionRepository inscripcionRepository;
    private final IUsuarioRepository usuarioRepository;

    @Override
    public Apoderado create(ApoderadoCreateDTO req) {
        if (apoderadoRepository.existsByRut(req.rut())) {
            throw new ConflictException("Ya existe un apoderado con el RUT: " + req.rut());
        }
        if (apoderadoRepository.existsByContacto(req.contacto())) {
            throw new ConflictException("Ya existe un apoderado con el contacto: " + req.contacto());
        }
        if (apoderadoRepository.existsByUsuarioId(req.idUsuario())) {
            throw new ConflictException("Este usuario ya está vinculado a otro apoderado");
        }

        Usuario usuario = usuarioRepository.findById(req.idUsuario())
            .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + req.idUsuario()));

        Apoderado apoderado = Apoderado.builder()
            .nombre(req.nombre())
            .apellido(req.apellido())
            .rut(req.rut())
            .parentesco(req.parentesco())
            .contacto(req.contacto())
            .usuario(usuario)
        .build();

        return apoderadoRepository.save(apoderado);
    }

    @Override
    public Apoderado update(Long id, ApoderadoUpdateDTO req) {
        Apoderado existente = findById(id);

        if (!existente.getRut().equals(req.rut()) && apoderadoRepository.existsByRut(req.rut())) {
            throw new ConflictException("Ya existe otro apoderado con el RUT: " + req.rut());
        }
        if (!existente.getContacto().equals(req.contacto()) && apoderadoRepository.existsByContacto(req.contacto())) {
            throw new ConflictException("Ya existe otro apoderado con el contacto: " + req.contacto());
        }

        existente.setNombre(req.nombre());
        existente.setApellido(req.apellido());
        existente.setRut(req.rut());
        existente.setParentesco(req.parentesco());
        existente.setContacto(req.contacto());

        return apoderadoRepository.save(existente);
    }

    @Override
    public void deletePhysical(Long id) {
        if (!apoderadoRepository.existsById(id)) {
            throw new ResourceNotFoundException("Apoderado no encontrado con ID: " + id);
        }
        if (Boolean.TRUE.equals(apoderadoRepository.hasAlumnos(id))) {
            throw new ConflictException("No se puede eliminar el apoderado porque tiene alumnos asociados");
        }
        apoderadoRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Apoderado findById(Long id) {
        return apoderadoRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Apoderado no encontrado con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Apoderado findByIdWithAlumnos(Long id) {
        return apoderadoRepository.findByIdWithAlumnos(id)
            .orElseThrow(() -> new ResourceNotFoundException("Apoderado no encontrado con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Apoderado> findAll() {
        return apoderadoRepository.findAllByOrderByParentescoAsc();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Apoderado> findAll(Pageable pageable) {
        return apoderadoRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Apoderado> findAllWithAlumnos() {
        return apoderadoRepository.findAllWithAlumnos();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Apoderado> findByParentesco(String parentesco) {
        if (parentesco == null || parentesco.isBlank()) return findAll();
        return apoderadoRepository.findByParentesco(parentesco);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Apoderado> searchByContacto(String contacto) {
        if (contacto == null || contacto.isBlank()) return findAll();
        return apoderadoRepository.findByContactoContaining(contacto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Apoderado> findByAlumno(Long alumnoId) {
        return apoderadoRepository.findApoderadosByAlumnoId(alumnoId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Apoderado> findByAlumnoRut(String rut) {
        return apoderadoRepository.findApoderadosByAlumnoRut(rut);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Apoderado> findByGrupo(Long grupoId) {
        return apoderadoRepository.findApoderadosByGrupoId(grupoId);
    }

    // --------------------- Estadistica ---------------------------

    @Override
    @Transactional(readOnly = true)
    public List<ParentescoCountDTO> countApoderadosByParentesco() {
        return apoderadoRepository.countApoderadosByParentesco().stream()
                .map(r -> new ParentescoCountDTO((String) r[0], (Long) r[1]))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApoderadoAlumnosDTO> findApoderadosConMasAlumnos() {
        return apoderadoRepository.findApoderadosConMasAlumnos().stream()
                .map(r -> {
                    Apoderado ap = (Apoderado) r[0];
                    return new ApoderadoAlumnosDTO(ap.getId(), ap.getNombre() + " " + ap.getApellido(), (Long) r[1]);
                })
                .toList();
    }

    // ------------------------- Cuota -----------------------------

    @Override
    @Transactional(readOnly = true)
    public List<CuotaApoderadoDTO> getDashboardByApoderado(Long apoderadoId) {
        if (!apoderadoRepository.existsById(apoderadoId)) {
            throw new ResourceNotFoundException("Apoderado no encontrado con ID: " + apoderadoId);
        }

        return alumnoRepository.findAlumnosByApoderadoId(apoderadoId).stream()
                .map(alumno -> {
                    String nombreGrupo = "Sin grupo asignado";
                    String estadoCuota = "PENDIENTE";
                    int monto = 0;

                    Optional<Inscripcion> insc = inscripcionRepository
                        .findFirstByAlumnoIdAndEstadoIgnoreCaseOrderByFechInscripcionDesc(alumno.getId(), "activa");
                    if (insc.isPresent()) {
                        Inscripcion i = insc.get();
                        if (i.getGrupo() != null) {
                            nombreGrupo = i.getGrupo().getNombre();
                            if (i.getGrupo().getPrecioPorClase() != null) {
                                monto = i.getGrupo().getPrecioPorClase().intValue();
                            }
                        }
                        estadoCuota = "PAGADA"; // TODO: reemplazar por la lógica real de pagos
                    }

                    return new CuotaApoderadoDTO(
                        alumno.getId(),
                        alumno.getUsuario().getNombre() + " " + alumno.getUsuario().getApellido(),
                        alumno.getRut(),
                        nombreGrupo,
                        estadoCuota,
                        monto
                    );
                })
                .toList();
    }   
}
