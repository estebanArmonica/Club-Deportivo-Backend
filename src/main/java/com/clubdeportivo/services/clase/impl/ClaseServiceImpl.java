package com.clubdeportivo.services.clase.impl;

import java.time.LocalDate;
import java.time.LocalTime;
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

import com.clubdeportivo.dtos.clase.ClaseFiltro;
import com.clubdeportivo.dtos.clase.ClaseRequestDTO;
import com.clubdeportivo.dtos.clase.EstadisticasClaseDTO;
import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Clase;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.repositories.IClaseRepository;
import com.clubdeportivo.repositories.IGrupoRepository;
import com.clubdeportivo.services.clase.IClaseService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class ClaseServiceImpl implements IClaseService {

    // constantes
    private static final String PROGRAMADA = "programada";
    private static final String EN_CURSO   = "en_curso";
    private static final String COMPLETADA = "completada";
    private static final String CANCELADA  = "cancelada";

    // transiciones permitidas por las constantes
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
        PROGRAMADA, Set.of(EN_CURSO, CANCELADA),
        EN_CURSO,   Set.of(COMPLETADA, CANCELADA),
        COMPLETADA, Set.of(),
        CANCELADA,  Set.of()
    );

    // repos
    private final IClaseRepository claseRepository;
    private final IGrupoRepository grupoRepository;

    // ---------------- Helpers privados ----------------
    private void validarHorario(LocalTime inicio, LocalTime fin) {
        if (!inicio.isBefore(fin)) {
            throw new BusinessRuleException("La hora de inicio debe ser anterior a la hora de fin");
        }
    }

    private Grupo resolverGrupo(Long grupoId) {
        Grupo g = grupoRepository.findById(grupoId)
        .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + grupoId));
        
        if (!Boolean.TRUE.equals(g.getActivo())) {
            throw new BusinessRuleException("No se puede asignar una clase a un grupo inactivo");
        }
        return g;
    }

    /** excluirId = -1L cuando se crea (ningún ID es negativo; null rompería la consulta) */
    private void validarHorarioLibre(Long grupoId, ClaseRequestDTO req, Long excluirId) {
        if (Boolean.TRUE.equals(claseRepository.existsClaseEnHorario(grupoId, req.fechClase(), req.horaInicio(), req.horaFin(), excluirId))) {
            throw new ConflictException("Ya existe una clase en ese horario para este grupo");
        }
    }

    private String normalizarEstado(String estado) {
        String e = estado.trim().toLowerCase();
        if (!TRANSICIONES.containsKey(e)) {
            throw new BusinessRuleException("Estado no válido. Debe ser: programada, en_curso, completada o cancelada");
        }
        return e;
    }

    // --------------------------------------------- CRUD ---------------------------------------------

    @Override
    public Clase create(ClaseRequestDTO req) {
        validarHorario(req.horaInicio(), req.horaFin());
        Grupo grupo = resolverGrupo(req.grupoId());
        validarHorarioLibre(grupo.getId(), req, -1L);

        Clase clase = Clase.builder()
            .fechClase(req.fechClase())
            .horaInicio(req.horaInicio())
            .horaFin(req.horaFin())
            .estado(PROGRAMADA)                          // siempre nace programada
            .activo(req.activo() != null ? req.activo() : true)
            .grupo(grupo)
        .build();

        return claseRepository.save(clase);
    }

    @Override
    public Clase update(Long id, ClaseRequestDTO req) {
        Clase existente = findById(id);

        if (COMPLETADA.equals(existente.getEstado()) || CANCELADA.equals(existente.getEstado())) {
            throw new ConflictException("No se puede modificar una clase " + existente.getEstado());
        }

        validarHorario(req.horaInicio(), req.horaFin());

        // Solo se valida el grupo (existe y está activo) si cambió
        Grupo grupo = existente.getGrupo().getId().equals(req.grupoId())
            ? existente.getGrupo()
        : resolverGrupo(req.grupoId());

        validarHorarioLibre(grupo.getId(), req, id);

        existente.setFechClase(req.fechClase());
        existente.setHoraInicio(req.horaInicio());
        existente.setHoraFin(req.horaFin());
        existente.setGrupo(grupo);
        if (req.activo() != null) existente.setActivo(req.activo());

        return claseRepository.save(existente);
    }

    @Override
    public Clase cambiarEstado(Long id, String nuevoEstado) {
        Clase clase = findById(id);
        String destino = normalizarEstado(nuevoEstado);

        if (!TRANSICIONES.get(clase.getEstado()).contains(destino)) {
            throw new ConflictException("No se puede pasar de '" + clase.getEstado() + "' a '" + destino + "'");
        }

        clase.setEstado(destino);
        return claseRepository.save(clase);
    }

    @Override
    public void deleteLogical(Long id) {
        Clase clase = findById(id);
        if (Boolean.TRUE.equals(claseRepository.hasAsistenciasAsociadas(id))) {
            throw new ConflictException("No se puede desactivar la clase porque tiene asistencias asociadas");
        }
        clase.setActivo(false);
        claseRepository.save(clase);
    }

    // --------------------------------------------- Busquedas -------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public Clase findById(Long id) {
        return claseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Clase no encontrada con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Clase> search(ClaseFiltro f) {
        return claseRepository.findAll(buildSpec(f), Sort.by(Sort.Order.desc("fechClase"), Sort.Order.asc("horaInicio")));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Clase> search(ClaseFiltro f, Pageable pageable) {
        return claseRepository.findAll(buildSpec(f), pageable);
    }

    private Specification<Clase> buildSpec(ClaseFiltro f) {
        if ((f.desde() == null) != (f.hasta() == null)) {
            throw new BusinessRuleException("Debe indicar desde y hasta juntos");
        }

        if (f.desde() != null && f.desde().isAfter(f.hasta())) {
            throw new BusinessRuleException("'desde' no puede ser posterior a 'hasta'");
        }

        if (f.fecha() != null && f.desde() != null) {
            throw new BusinessRuleException("Use 'fecha' o 'desde+hasta', no ambos");
        }

        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.grupoId() != null) {
                p.add(cb.equal(root.get("grupo").get("id"), f.grupoId()));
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

            if (f.estado() != null && !f.estado().isBlank()) {
                p.add(cb.equal(root.get("estado"), f.estado().trim().toLowerCase()));
            }

            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }

            if (f.fecha() != null) {
                p.add(cb.equal(root.get("fechClase"), f.fecha()));
            }

            if (f.desde() != null) {
                p.add(cb.between(root.<LocalDate>get("fechClase"), f.desde(), f.hasta()));
            }

            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    // --------------------------------------------- Estadistica ------------------------------------------
    @Override
    @Transactional(readOnly = true)
    public EstadisticasClaseDTO getEstadisticas() {
        return new EstadisticasClaseDTO(
            claseRepository.count(),
            claseRepository.countClasesActivas(),
            claseRepository.countClasesInactivas(),
            toConteos(claseRepository.countClasesByEstado()),
            toConteos(claseRepository.countClasesByGrupo()),
            toConteos(claseRepository.countClasesActivasByGrupo()),
            toConteos(claseRepository.countClasesByCategoria()),
            toConteos(claseRepository.countClasesBySucursal()),
            claseRepository.countClasesByMes().stream()
                .map(r -> new ConteoMesDTO(
                    ((Number) r[0]).intValue(),
                    ((Number) r[1]).intValue(),
                    ((Number) r[2]).longValue()
                ))
                .toList(),
            claseRepository.countClasesByDiaSemana().stream()
                .map(r -> new ConteoDTO(
                    nombreDia(
                        ((Number) r[0]).intValue()),
                        ((Number) r[1]).longValue()
                    )
                )
                .toList()
        );
    }

    private List<ConteoDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
            .map(r -> new ConteoDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
        .toList();
    }

    private String nombreDia(int dow) {
        return List.of("domingo", "lunes", "martes", "miércoles", "jueves", "viernes", "sábado").get(dow);
    }
}
