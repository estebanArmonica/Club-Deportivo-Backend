package com.clubdeportivo.services.inscripcion.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;
import com.clubdeportivo.dtos.inscripcion.EstadisticasInscripcionDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionCreateDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionFiltro;
import com.clubdeportivo.dtos.inscripcion.InscripcionUpdateDTO;
import com.clubdeportivo.enums.pago.PlazoPago;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Alumno;
import com.clubdeportivo.models.Apoderado;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.Inscripcion;
import com.clubdeportivo.repositories.IAlumnoRepository;
import com.clubdeportivo.repositories.IGrupoRepository;
import com.clubdeportivo.repositories.IInscripcionRepository;
import com.clubdeportivo.services.inscripcion.IInscripcionService;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class InscripcionServiceImpl implements IInscripcionService {
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private static final String ACTIVA     = "activa";
    private static final String INACTIVA   = "inactiva";
    private static final String SUSPENDIDA = "suspendida";
    private static final String FINALIZADA = "finalizada";

    /** Una inscripción "vigente" ocupa el par alumno-grupo: no se puede duplicar. */
    private static final List<String> VIGENTES = List.of(ACTIVA, SUSPENDIDA);

    /** Transiciones permitidas. finalizada es un estado final. */
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
        ACTIVA,     Set.of(SUSPENDIDA, INACTIVA, FINALIZADA),
        SUSPENDIDA, Set.of(ACTIVA, INACTIVA, FINALIZADA),
        INACTIVA,   Set.of(ACTIVA, FINALIZADA),
        FINALIZADA, Set.of()
    );

    private final IInscripcionRepository inscripcionRepository;
    private final IAlumnoRepository alumnoRepository;
    private final IGrupoRepository grupoRepository;

    // ---------------- Helpers privados ----------------
    private void validarFechas(LocalDate inicio, LocalDate fin) {
        if (fin.isBefore(inicio)) {
            throw new BusinessRuleException("La fecha de fin no puede ser anterior a la fecha de inicio");
        }
    }

    private Alumno resolverAlumno(Long id) {
        Alumno a = alumnoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Alumno no encontrado con ID: " + id));
        if (!Boolean.TRUE.equals(a.getActivo())) {
            throw new BusinessRuleException("No se puede inscribir a un alumno inactivo");
        }
        return a;
    }

    private Grupo resolverGrupo(Long id) {
        Grupo g = grupoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + id));
        if (!Boolean.TRUE.equals(g.getActivo())) {
            throw new BusinessRuleException("No se puede inscribir en un grupo inactivo");
        }
        return g;
    }

    private void validarCupos(Grupo grupo) {
        long inscritos = grupoRepository.countInscripcionesActivas(grupo.getId());
        if (inscritos >= grupo.getCapacidadMax()) {
            throw new ConflictException("El grupo no tiene cupos disponibles");
        }
    }

    private void validarNoDuplicada(Long alumnoId, Long grupoId, Long excluirId) {
        boolean existe = (excluirId == null)
            ? inscripcionRepository.existsByAlumnoIdAndGrupoIdAndEstadoIn(alumnoId, grupoId, VIGENTES)
        : inscripcionRepository.existsByAlumnoIdAndGrupoIdAndEstadoInAndIdNot(alumnoId, grupoId, VIGENTES, excluirId);
        
        if (existe) {
            throw new ConflictException("El alumno ya tiene una inscripción vigente en este grupo");
        }
    }

    private String normalizarEstado(String estado) {
        String e = estado.trim().toLowerCase();
        if (!TRANSICIONES.containsKey(e)) {
            throw new BusinessRuleException("Estado no válido. Debe ser: activa, inactiva, suspendida o finalizada");
        }
        return e;
    }

    // ---------------- CRUD ----------------
    @Override
    public Inscripcion create(InscripcionCreateDTO req, boolean esAdmin) {
        validarFechas(req.fechInicio(), req.fechFin());
        Alumno alumno = resolverAlumno(req.alumnoId());
        Grupo grupo = resolverGrupo(req.grupoId());

        validarNoDuplicada(alumno.getId(), grupo.getId(), null);
        validarCupos(grupo);

        LocalDate inicio = req.fechInicio();
        LocalDate fin    = (req.plazo() == PlazoPago.SEMESTRAL ? inicio.plusMonths(6) : inicio.plusYears(1)).minusDays(1);

        boolean requierePago = esAdmin ? (req.requierePago() == null || req.requierePago()) : true;
        Integer monto = esAdmin ? req.montoInscripcion() : null;
        if (requierePago && esAdmin && monto == null) {
            throw new BusinessRuleException("Indique el monto de la inscripción o desactive 'requierePago'");
        }

        Inscripcion inscripcion = Inscripcion.builder()
            .fechInscripcion(LocalDate.now(ZONA))
            .fechInicio(req.fechInicio())
            .fechFin(req.fechFin())
            .estado(ACTIVA)                              // siempre nace activa
            .metodoPago(req.metodoPago().trim())
            .alumno(alumno)
            .grupo(grupo)
            .plazoPago(req.plazo())
            .fechFin(fin)
            .requierePago(requierePago)
            .montoInscripcion(monto)
        .build();

        return inscripcionRepository.save(inscripcion);
    }

    @Override
    public Inscripcion update(Long id, InscripcionUpdateDTO req) {
        Inscripcion existente = findById(id);

        if (FINALIZADA.equals(existente.getEstado())) {
            throw new ConflictException("No se puede modificar una inscripción finalizada");
        }
        validarFechas(req.fechInicio(), req.fechFin());

        existente.setFechInicio(req.fechInicio());
        existente.setFechFin(req.fechFin());
        existente.setMetodoPago(req.metodoPago().trim());

        return inscripcionRepository.save(existente);
    }

    @Override
    public Inscripcion cambiarEstado(Long id, String nuevoEstado) {
        Inscripcion inscripcion = findById(id);
        String destino = normalizarEstado(nuevoEstado);
        String actual = inscripcion.getEstado().toLowerCase();

        if (!TRANSICIONES.getOrDefault(actual, Set.of()).contains(destino)) {
            throw new ConflictException("No se puede pasar de '" + actual + "' a '" + destino + "'");
        }

        // Al activar, alumno y grupo deben seguir activos, haber cupo y no existir otra vigente
        if (ACTIVA.equals(destino)) {
            resolverAlumno(inscripcion.getAlumno().getId());
            Grupo grupo = resolverGrupo(inscripcion.getGrupo().getId());
            validarNoDuplicada(inscripcion.getAlumno().getId(), grupo.getId(), id);
            validarCupos(grupo);
        }

        inscripcion.setEstado(destino);
        return inscripcionRepository.save(inscripcion);
    }

    @Override
    public void deletePhysical(Long id) {
        if (!inscripcionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Inscripción no encontrada con ID: " + id);
        }
        if (Boolean.TRUE.equals(inscripcionRepository.hasPagosAsociados(id))) {
            throw new ConflictException(
                    "No se puede eliminar la inscripción porque tiene pagos asociados; finalícela en su lugar");
        }
        inscripcionRepository.deleteById(id);
    }

    // ---------------- Búsquedas ----------------
    @Override
    @Transactional(readOnly = true)
    public Inscripcion findById(Long id) {
        return inscripcionRepository.findByIdWithAlumnoAndGrupo(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inscripción no encontrada con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Inscripcion> search(InscripcionFiltro f) {
        return inscripcionRepository.findAll(buildSpec(f), Sort.by("fechInscripcion").descending());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Inscripcion> search(InscripcionFiltro f, Pageable pageable) {
        return inscripcionRepository.findAll(buildSpec(f), pageable);
    }

    private Specification<Inscripcion> buildSpec(InscripcionFiltro f) {
        if (f.inscritoDesde() != null && f.inscritoHasta() != null
                && f.inscritoDesde().isAfter(f.inscritoHasta())) {
            throw new BusinessRuleException("'inscritoDesde' no puede ser posterior a 'inscritoHasta'");
        }

        return (root, query, cb) -> {
            // Trae alumno y grupo en la misma consulta (evita N+1), salvo en consultas de conteo
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("alumno", JoinType.LEFT);
                root.fetch("grupo", JoinType.LEFT);
            }

            List<Predicate> p = new ArrayList<>();
            if (f.alumnoId() != null) {
                p.add(cb.equal(root.get("alumno").get("id"), f.alumnoId()));
            }
            if (f.alumnoRut() != null && !f.alumnoRut().isBlank()) {
                p.add(cb.equal(root.get("alumno").get("rut"), f.alumnoRut().trim()));
            }
            if (f.grupoId() != null) {
                p.add(cb.equal(root.get("grupo").get("id"), f.grupoId()));
            }
            if (f.categoriaId() != null) {
                p.add(cb.equal(root.get("grupo").get("cate").get("id"), f.categoriaId()));
            }
            if (f.sucursalId() != null) {
                p.add(cb.equal(root.get("grupo").get("sucursal").get("id"), f.sucursalId()));
            }
            if (f.apoderadoId() != null) {
                // Subconsulta: evita duplicar filas al recorrer la colección de apoderados
                Subquery<Long> sq = query.subquery(Long.class);
                Root<Alumno> a = sq.from(Alumno.class);
                Join<Alumno, Apoderado> ap = a.join("apoderados");
                sq.select(a.get("id")).where(cb.equal(ap.get("id"), f.apoderadoId()));
                p.add(root.get("alumno").get("id").in(sq));
            }
            if (f.estado() != null && !f.estado().isBlank()) {
                p.add(cb.equal(root.get("estado"), f.estado().trim().toLowerCase()));
            }
            if (f.metodoPago() != null && !f.metodoPago().isBlank()) {
                p.add(cb.equal(cb.lower(root.get("metodoPago")), f.metodoPago().trim().toLowerCase()));
            }
            if (f.inscritoDesde() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("fechInscripcion"), f.inscritoDesde()));
            }
            if (f.inscritoHasta() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDate>get("fechInscripcion"), f.inscritoHasta()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    // ---------------- Estadísticas ----------------

    @Override
    @Transactional(readOnly = true)
    public EstadisticasInscripcionDTO getEstadisticas() {
        return new EstadisticasInscripcionDTO(
            inscripcionRepository.count(),
            inscripcionRepository.countInscripcionesActivas(),
            inscripcionRepository.countInscripcionesInactivas(),
            inscripcionRepository.countInscripcionesSuspendidas(),
            inscripcionRepository.countInscripcionesFinalizadas(),
            toConteos(inscripcionRepository.countInscripcionesByEstado()),
            toConteos(inscripcionRepository.countInscripcionesByMetodoPago()),
            inscripcionRepository.countInscripcionesByMes().stream()
                .map(r -> new ConteoMesDTO(
                    ((Number) r[0]).intValue(),
                    ((Number) r[1]).intValue(),
                    ((Number) r[2]).longValue())
                )
            .toList(),
            toConteos(inscripcionRepository.countInscripcionesByAlumno()),
            toConteos(inscripcionRepository.countInscripcionesByGrupo()),
            toConteos(inscripcionRepository.countInscripcionesActivasByGrupo()),
            toConteos(inscripcionRepository.countInscripcionesByCategoria()),
            toConteos(inscripcionRepository.countInscripcionesBySucursal())
        );
    }

    private List<ConteoDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
                .map(r -> new ConteoDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
                .toList();
    }
}
