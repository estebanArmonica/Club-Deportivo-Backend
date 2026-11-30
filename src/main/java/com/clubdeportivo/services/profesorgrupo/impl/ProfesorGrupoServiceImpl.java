package com.clubdeportivo.services.profesorgrupo.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;
import com.clubdeportivo.dtos.profesorgrupo.EstadisticasProfesorGrupoDTO;
import com.clubdeportivo.dtos.profesorgrupo.GrupoResumenProfesorDTO;
import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoCreateDTO;
import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoFiltro;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.ProfesorGrupo;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IGrupoRepository;
import com.clubdeportivo.repositories.IProfesorGrupoRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.services.profesorgrupo.IProfesorGrupoService;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class ProfesorGrupoServiceImpl implements IProfesorGrupoService {
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private final IProfesorGrupoRepository profesorGrupoRepository;
    private final IUsuarioRepository usuarioRepository;
    private final IGrupoRepository grupoRepository;

    // ---------------- Helpers privados ----------------
    private Usuario resolverProfesor(Long usuarioId) {
        Usuario u = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + usuarioId));
        if (!Boolean.TRUE.equals(u.getIsActive())) {
            throw new BusinessRuleException("No se puede asignar un usuario inactivo como profesor");
        }
        return u;
    }

    private Grupo resolverGrupo(Long grupoId) {
        Grupo g = grupoRepository.findById(grupoId)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + grupoId));
        if (!Boolean.TRUE.equals(g.getActivo())) {
            throw new BusinessRuleException("No se puede asignar un profesor a un grupo inactivo");
        }
        return g;
    }


    // ---------------- CRUD ----------------

    @Override
    public ProfesorGrupo create(ProfesorGrupoCreateDTO req) {
        Usuario profesor = resolverProfesor(req.profesorId());
        Grupo grupo = resolverGrupo(req.grupoId());

        var id = new ProfesorGrupo.ProfesorGrupoId(profesor.getId(), grupo.getId());
        Optional<ProfesorGrupo> previa = profesorGrupoRepository.findById(id);

        if (previa.isPresent()) {
            if (Boolean.TRUE.equals(previa.get().getActivo())) {
                throw new ConflictException("El profesor ya está asignado activamente a este grupo");
            }
            // La PK impide crear otra fila: se reactiva la existente
            previa.get().setActivo(true);
            return profesorGrupoRepository.save(previa.get());
        }

        ProfesorGrupo asignacion = ProfesorGrupo.builder()
            .id(id)
            .user(profesor)
            .grupo(grupo)
            .fechCreacion(LocalDate.now(ZONA))
            .activo(true)
        .build();

        return profesorGrupoRepository.save(asignacion);
    }

    @Override
    public ProfesorGrupo cambiarActivo(ProfesorGrupo.ProfesorGrupoId id, boolean activo) {
        ProfesorGrupo existente = findById(id);

        // Al reactivar, profesor y grupo deben seguir activos
        if (activo && !Boolean.TRUE.equals(existente.getActivo())) {
            resolverProfesor(id.getIdProfesor());
            resolverGrupo(id.getIdGrupo());
        }

        existente.setActivo(activo);
        return profesorGrupoRepository.save(existente);
    }

    @Override
    public void deleteLogical(ProfesorGrupo.ProfesorGrupoId id) {
        ProfesorGrupo existente = findById(id);
        if (Boolean.TRUE.equals(existente.getActivo())) {
            existente.setActivo(false);
            profesorGrupoRepository.save(existente);
        }
    }

    // ---------------- Búsquedas ----------------

    @Override
    @Transactional(readOnly = true)
    public ProfesorGrupo findById(ProfesorGrupo.ProfesorGrupoId id) {
        return profesorGrupoRepository.findByIdWithUsuarioAndGrupo(id.getIdProfesor(), id.getIdGrupo())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Asignación no encontrada (profesor " + id.getIdProfesor()
                                + ", grupo " + id.getIdGrupo() + ")"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfesorGrupo> search(ProfesorGrupoFiltro f) {
        Specification<ProfesorGrupo> spec = (root, query, cb) -> {
            // Trae profesor y grupo en la misma consulta (evita N+1), salvo en consultas de conteo
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("user", JoinType.LEFT);
                root.fetch("grupo", JoinType.LEFT);
            }

            List<Predicate> p = new ArrayList<>();
            if (f.profesorId() != null) {
                p.add(cb.equal(root.get("id").get("idProfesor"), f.profesorId()));
            }
            if (f.grupoId() != null) {
                p.add(cb.equal(root.get("id").get("idGrupo"), f.grupoId()));
            }
            if (f.categoriaId() != null) {
                p.add(cb.equal(root.get("grupo").get("cate").get("id"), f.categoriaId()));
            }
            if (f.sucursalId() != null) {
                p.add(cb.equal(root.get("grupo").get("sucursal").get("id"), f.sucursalId()));
            }
            if (f.clubId() != null) {
                p.add(cb.equal(root.get("grupo").get("sucursal").get("club").get("id"), f.clubId()));
            }
            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return profesorGrupoRepository.findAll(spec, Sort.by("fechCreacion").descending());
    }

    @Override
    @Transactional(readOnly = true)
    public List<GrupoResumenProfesorDTO> getResumenByProfesor(Long profesorId) {
        if (!usuarioRepository.existsById(profesorId)) {
            throw new ResourceNotFoundException("Usuario no encontrado con ID: " + profesorId);
        }

        var filtro = new ProfesorGrupoFiltro(profesorId, null, null, null, null, true);
        return search(filtro).stream()
                .map(asig -> {
                    Grupo g = asig.getGrupo();
                    return new GrupoResumenProfesorDTO(
                            g.getId(), g.getNombre(),
                            g.getHoraInicio().toString(), g.getHoraFin().toString(),
                            g.getDiasSemana(),
                            grupoRepository.countInscripcionesActivas(g.getId()),
                            g.getCapacidadMax());
                })
                .toList();
    }

    // ---------------- Estadísticas ----------------

    @Override
    @Transactional(readOnly = true)
    public EstadisticasProfesorGrupoDTO getEstadisticas() {
        return new EstadisticasProfesorGrupoDTO(
            profesorGrupoRepository.count(),
            profesorGrupoRepository.countRegistrosActivos(),
            profesorGrupoRepository.countRegistrosInactivos(),
            toConteos(profesorGrupoRepository.countRegistrosByGrupo()),
            toConteos(profesorGrupoRepository.countRegistrosActivosByGrupo()),
            toConteos(profesorGrupoRepository.countRegistrosByUsuario()),
            toConteos(profesorGrupoRepository.countRegistrosActivosByUsuario()),
            toConteos(profesorGrupoRepository.countRegistrosByCategoria()),
            toConteos(profesorGrupoRepository.countRegistrosBySucursal()),
            profesorGrupoRepository.countRegistrosByMes().stream()
                .map(r -> new ConteoMesDTO(
                    ((Number) r[0]).intValue(),
                    ((Number) r[1]).intValue(),
                    ((Number) r[2]).longValue())
                )
            .toList()
        );
    }

    private List<ConteoDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
            .map(r -> new ConteoDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
        .toList();
    }
}
