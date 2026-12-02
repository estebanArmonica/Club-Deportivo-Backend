package com.clubdeportivo.services.equipo.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.equipo.EquipoFiltro;
import com.clubdeportivo.dtos.equipo.EquipoRequestDTO;
import com.clubdeportivo.dtos.equipo.EstadisticasEquipoDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Equipo;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IEquipoRepository;
import com.clubdeportivo.repositories.IGrupoRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.services.equipo.IEquipoService;
import com.clubdeportivo.utils.RoleNames;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class EquipoServiceImpl implements IEquipoService {

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    // realizamos injección de dependencias
    private final IEquipoRepository equipoRepository;
    private final IGrupoRepository grupoRepository;
    private final IUsuarioRepository usuarioRepository;

    // ---------------- Helpers privados ----------------
    private Grupo resolverGrupo(Long grupoId) {
        Grupo g = grupoRepository.findById(grupoId)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + grupoId));
        if (!Boolean.TRUE.equals(g.getActivo())) {
            throw new BusinessRuleException("No se puede asignar un equipo a un grupo inactivo");
        }
        return g;
    }

    private Usuario resolverUsuario(Long usuarioId) {
        Usuario u = usuarioRepository.findById(usuarioId).orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + usuarioId));
        
        if(!RoleNames.tiene(u, "CAPITAN")){
            throw new BusinessRuleException("El usuario no tiene rol de capitán");
        }

        if (!Boolean.TRUE.equals(u.getIsActive())) {
            throw new BusinessRuleException("No se puede asignar un capitán inactivo al equipo");
        }
        return u;
    }

    /** Un usuario es capitán de un solo equipo activo por grupo. excluirId = -1L al crear (null rompería la consulta). */
    private void validarCapitanLibre(Long usuarioId, Long grupoId, Long excluirId) {
        if (Boolean.TRUE.equals(equipoRepository.existsUsuarioCapitanEnGrupo(usuarioId, grupoId, excluirId))) {
            throw new ConflictException("El usuario ya es capitán de un equipo activo en este grupo");
        }
    }

    /** Un equipo solo se desactiva si no tiene reservas (vale para DELETE y PUT). */
    private void validarPuedeDesactivar(Long id) {
        if (Boolean.TRUE.equals(equipoRepository.hasReservasAsociadas(id))) {
            throw new ConflictException("No se puede desactivar el equipo porque tiene reservas asociadas");
        }
    }

    // ---------------- CRUD ----------------

    @Override
    public Equipo create(EquipoRequestDTO req) {
        String nombre = req.nombre().trim();
        Grupo grupo = resolverGrupo(req.grupoId());
        Usuario capitan = resolverUsuario(req.capitanId());
        boolean activo = req.activo() != null ? req.activo() : true;

        if (equipoRepository.existsByNombreIgnoreCaseAndGrupoId(nombre, grupo.getId())) {
            throw new ConflictException("Ya existe un equipo '" + nombre + "' en este grupo");
        }
        if (activo) {
            validarCapitanLibre(capitan.getId(), grupo.getId(), -1L);
        }

        Equipo equipo = Equipo.builder()
            .nombre(nombre)
            .activo(activo)
            .fechCreacion(LocalDate.now(ZONA))
            .grupo(grupo)
            .user(capitan)
        .build();

        return equipoRepository.save(equipo);
    }

    @Override
    public Equipo update(Long id, EquipoRequestDTO req) {
        Equipo existente = findById(id);
        String nombre = req.nombre().trim();

        boolean activoActual = Boolean.TRUE.equals(existente.getActivo());
        boolean quedaActivo = req.activo() != null ? req.activo() : activoActual;
        boolean reactivando = quedaActivo && !activoActual;
        boolean desactivando = !quedaActivo && activoActual;

        // Grupo y capitán se revalidan si cambiaron o si se está reactivando el equipo
        Grupo grupo = (reactivando || !existente.getGrupo().getId().equals(req.grupoId()))
            ? resolverGrupo(req.grupoId())
        : existente.getGrupo();
        
        Usuario capitan = (reactivando || !existente.getUser().getId().equals(req.capitanId()))
            ? resolverUsuario(req.capitanId())
        : existente.getUser();

        if (equipoRepository.existsByNombreIgnoreCaseAndGrupoIdAndIdNot(nombre, grupo.getId(), id)) {
            throw new ConflictException("Ya existe otro equipo '" + nombre + "' en este grupo");
        }
        if (quedaActivo) {
            validarCapitanLibre(capitan.getId(), grupo.getId(), id);
        }
        if (desactivando) {
            validarPuedeDesactivar(id);
        }

        existente.setNombre(nombre);
        existente.setGrupo(grupo);
        existente.setUser(capitan);
        existente.setActivo(quedaActivo);

        return equipoRepository.save(existente);
    }

    @Override
    public Equipo asignarCapitan(Long equipoId, Long capitanId) {
        Equipo equipo = findById(equipoId);
        Usuario capitan = resolverUsuario(capitanId);

        if (Boolean.TRUE.equals(equipo.getActivo())) {
            validarCapitanLibre(capitanId, equipo.getGrupo().getId(), equipoId);
        }

        equipo.setUser(capitan);
        return equipoRepository.save(equipo);
    }

    @Override
    public void deleteLogical(Long id) {
        Equipo equipo = findById(id);
        if (Boolean.TRUE.equals(equipo.getActivo())) {
            validarPuedeDesactivar(id);
            equipo.setActivo(false);
            equipoRepository.save(equipo);
        }
    }

    // ---------------- Búsquedas ----------------

    @Override
    @Transactional(readOnly = true)
    public Equipo findById(Long id) {
        return equipoRepository.findByIdWithUsuarioAndGrupo(id).orElseThrow(() -> new ResourceNotFoundException("Equipo no encontrado con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Equipo> search(EquipoFiltro f) {
        Specification<Equipo> spec = (root, query, cb) -> {
            // Trae capitán y grupo en la misma consulta (evita N+1), salvo en consultas de conteo
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("user", JoinType.LEFT);
                root.fetch("grupo", JoinType.LEFT);
            }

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
            if (f.capitanId() != null) {
                p.add(cb.equal(root.get("user").get("id"), f.capitanId()));
            }
            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }
            if (f.nombre() != null && !f.nombre().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nombre")), "%" + f.nombre().trim().toLowerCase() + "%"));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return equipoRepository.findAll(spec, Sort.by("nombre").ascending());
    }

    // ---------------- Estadísticas ----------------

    @Override
    @Transactional(readOnly = true)
    public EstadisticasEquipoDTO getEstadisticas() {
        return new EstadisticasEquipoDTO(
            equipoRepository.count(),
            equipoRepository.countEquiposActivos(),
            equipoRepository.countEquiposInactivos(),
            toConteos(equipoRepository.countEquiposByGrupo()),
            toConteos(equipoRepository.countEquiposActivosByGrupo()),
            toConteos(equipoRepository.countEquiposByUsuario()),
            toConteos(equipoRepository.countEquiposByCategoria()),
            toConteos(equipoRepository.countEquiposBySucursal())
        );
    }

    private List<ConteoDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
            .map(r -> new ConteoDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
        .toList();
    }

}
