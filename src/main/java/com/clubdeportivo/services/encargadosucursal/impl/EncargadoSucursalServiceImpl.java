package com.clubdeportivo.services.encargadosucursal.impl;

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
import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalCreateDTO;
import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalFiltro;
import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalUpdateDTO;
import com.clubdeportivo.dtos.encargadosucursal.EstadisticasEncargadoSucursalDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.EncargadoSucursal;
import com.clubdeportivo.models.Sucursal;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IEncargadoSucursalRepository;
import com.clubdeportivo.repositories.ISucursalRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.services.encargadosucursal.IEncargadoSucursalService;
import com.clubdeportivo.utils.RoleNames;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@RequiredArgsConstructor 
@Transactional 
public class EncargadoSucursalServiceImpl implements IEncargadoSucursalService {

    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private final IEncargadoSucursalRepository encargadoRepository;
    private final IUsuarioRepository usuarioRepository;
    private final ISucursalRepository sucursalRepository;

    // ---------------- Helpers privados ----------------
    private Usuario resolverUsuario(Long usuarioId) {
        Usuario u = usuarioRepository.findById(usuarioId).orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + usuarioId));
        
        if(!RoleNames.tiene(u, "ENCARGADO_SUCURSAL")) {
            throw new BusinessRuleException("El usuario no tiene el rol de encargado");
        }
        
        if (!Boolean.TRUE.equals(u.getIsActive())) {
            throw new BusinessRuleException("No se puede asignar un usuario inactivo como encargado");
        }
        return u;
    }

    private Sucursal resolverSucursal(Long sucursalId) {
        Sucursal s = sucursalRepository.findById(sucursalId)
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada con ID: " + sucursalId));
        if (!Boolean.TRUE.equals(s.getActivo())) {
            throw new BusinessRuleException("No se puede asignar un encargado a una sucursal inactiva");
        }
        return s;
    }

    private String normalizarTurno(String turno) {
        return turno.trim().toLowerCase();
    }

    /** Una sucursal solo tiene un encargado activo por turno. idExcluir = null cuando es nuevo (-1L, no null). */
    private void validarTurnoLibre(Long sucursalId, String turno, EncargadoSucursal.EncargadoSucursalId idExcluir) {
        Long excluirSucursal  = idExcluir != null ? idExcluir.getIdSucursal()  : -1L;
        Long excluirEncargado = idExcluir != null ? idExcluir.getIdEncargado() : -1L;

        if (Boolean.TRUE.equals(encargadoRepository.existsSucursalConEncargadoTurno(
                sucursalId, turno, excluirSucursal, excluirEncargado))) {
            throw new ConflictException("La sucursal ya tiene un encargado activo para el turno " + turno);
        }
    }

    // ---------------- CRUD ----------------
    @Override
    public EncargadoSucursal create(EncargadoSucursalCreateDTO req) {
        String turno = normalizarTurno(req.turno());
        Usuario usuario = resolverUsuario(req.usuarioId());
        Sucursal sucursal = resolverSucursal(req.sucursalId());
        LocalDate fecha = req.fechAsignacion() != null ? req.fechAsignacion() : LocalDate.now(ZONA);

        var id = new EncargadoSucursal.EncargadoSucursalId(sucursal.getId(), usuario.getId());
        Optional<EncargadoSucursal> previa = encargadoRepository.findById(id);

        if (previa.isPresent() && Boolean.TRUE.equals(previa.get().getActivo())) {
            throw new ConflictException("Este usuario ya es encargado activo de esta sucursal");
        }

        validarTurnoLibre(sucursal.getId(), turno, previa.isPresent() ? id : null);

        // Si existía una asignación inactiva, se reactiva (la PK impide crear otra fila)
        EncargadoSucursal asignacion = previa.orElseGet(() -> EncargadoSucursal.builder()
            .id(id)
            .user(usuario)
            .sucursal(sucursal)
        .build());

        asignacion.setTurno(turno);
        asignacion.setFechAsignacion(fecha);
        asignacion.setActivo(true);

        return encargadoRepository.save(asignacion);
    }

    @Override
    public EncargadoSucursal update(EncargadoSucursal.EncargadoSucursalId id, EncargadoSucursalUpdateDTO req) {
        EncargadoSucursal existente = findById(id);
        String turno = normalizarTurno(req.turno());
        boolean quedaActivo = req.activo() != null ? req.activo() : existente.getActivo();

        if (quedaActivo) {
            // Si se está reactivando, usuario y sucursal deben seguir activos
            if (!Boolean.TRUE.equals(existente.getActivo())) {
                resolverUsuario(id.getIdEncargado());
                resolverSucursal(id.getIdSucursal());
            }
            validarTurnoLibre(id.getIdSucursal(), turno, id);
        }

        existente.setTurno(turno);
        if (req.fechAsignacion() != null) existente.setFechAsignacion(req.fechAsignacion());
        existente.setActivo(quedaActivo);

        return encargadoRepository.save(existente);
    }

    @Override
    public void deleteLogical(EncargadoSucursal.EncargadoSucursalId id) {
        EncargadoSucursal e = findById(id);
        if (Boolean.TRUE.equals(e.getActivo())) {
            e.setActivo(false);
            encargadoRepository.save(e);
        }
    }

    // ---------------- Búsquedas ----------------
    @Override
    @Transactional(readOnly = true)
    public EncargadoSucursal findById(EncargadoSucursal.EncargadoSucursalId id) {
        return encargadoRepository.findByIdWithUsuarioAndSucursal(id.getIdSucursal(), id.getIdEncargado())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Asignación no encontrada (sucursal " + id.getIdSucursal()
                                + ", usuario " + id.getIdEncargado() + ")"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EncargadoSucursal> search(EncargadoSucursalFiltro f) {
        Specification<EncargadoSucursal> spec = (root, query, cb) -> {
            // Trae usuario y sucursal en la misma consulta (evita N+1), salvo en consultas de conteo
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("user", JoinType.LEFT);
                root.fetch("sucursal", JoinType.LEFT);
            }

            List<Predicate> p = new ArrayList<>();
            if (f.sucursalId() != null) {
                p.add(cb.equal(root.get("id").get("idSucursal"), f.sucursalId()));
            }
            if (f.usuarioId() != null) {
                p.add(cb.equal(root.get("id").get("idEncargado"), f.usuarioId()));
            }
            if (f.clubId() != null) {
                p.add(cb.equal(root.get("sucursal").get("club").get("id"), f.clubId()));
            }
            if (f.turno() != null && !f.turno().isBlank()) {
                p.add(cb.equal(root.get("turno"), normalizarTurno(f.turno())));
            }
            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return encargadoRepository.findAll(spec, Sort.by("fechAsignacion").descending());
    }
    
    // ---------------- Estadísticas ----------------
    @Override
    @Transactional(readOnly = true)
    public EstadisticasEncargadoSucursalDTO getEstadisticas() {
        return new EstadisticasEncargadoSucursalDTO(
            encargadoRepository.count(),
            encargadoRepository.countRegistrosActivos(),
            encargadoRepository.countRegistrosInactivos(),
            toConteos(encargadoRepository.countRegistrosByTurno()),
            toConteos(encargadoRepository.countRegistrosActivosByTurno()),
            toConteos(encargadoRepository.countRegistrosBySucursal()),
            toConteos(encargadoRepository.countRegistrosActivosBySucursal()),
            toConteos(encargadoRepository.countRegistrosByUsuario()),
            encargadoRepository.countRegistrosByMes().stream()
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
