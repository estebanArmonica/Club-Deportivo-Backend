package com.clubdeportivo.services.grupo.utils;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.grupo.CuposGrupoDTO;
import com.clubdeportivo.dtos.grupo.EstadisticasGrupoDTO;
import com.clubdeportivo.dtos.grupo.GrupoFiltro;
import com.clubdeportivo.dtos.grupo.GrupoRequestDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Categoria;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.Sucursal;
import com.clubdeportivo.repositories.ICategoriaRepository;
import com.clubdeportivo.repositories.IGrupoRepository;
import com.clubdeportivo.repositories.ISucursalRepository;
import com.clubdeportivo.services.grupo.IGrupoService;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class GrupoServiceImpl implements IGrupoService {
    
    private final IGrupoRepository grupoRepository;
    private final ICategoriaRepository categoriaRepository;
    private final ISucursalRepository sucursalRepository;

    // ---------------- Helpers privados ----------------
    private void validarHorario(LocalTime inicio, LocalTime fin) {
        if (!inicio.isBefore(fin)) {
            throw new BusinessRuleException("La hora de inicio debe ser anterior a la hora de fin");
        }
    }

    private Categoria resolverCategoria(Long id) {
        Categoria c = categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con ID: " + id));
        if (!Boolean.TRUE.equals(c.getActivo())) {
            throw new BusinessRuleException("No se puede asignar un grupo a una categoría inactiva");
        }
        return c;
    }

    private Sucursal resolverSucursal(Long id) {
        Sucursal s = sucursalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada con ID: " + id));
        if (!Boolean.TRUE.equals(s.getActivo())) {
            throw new BusinessRuleException("No se puede asignar un grupo a una sucursal inactiva");
        }
        return s;
    }

    /** excluirId = -1L al crear (ningún ID es negativo; null rompería la consulta). */
    private void validarHorarioLibre(Long sucursalId, Long categoriaId,
                                     LocalTime inicio, LocalTime fin, Long excluirId) {
        if (Boolean.TRUE.equals(grupoRepository.existsGrupoEnHorario(
                sucursalId, categoriaId, inicio, fin, excluirId))) {
            throw new ConflictException(
                    "Ya existe un grupo activo con horario solapado en esta sucursal y categoría");
        }
    }

    /** Un grupo solo se desactiva sin inscripciones activas ni clases pendientes (vale para DELETE y PUT). */
    private void validarPuedeDesactivar(Long id) {
        if (grupoRepository.countInscripcionesActivas(id) > 0) {
            throw new ConflictException("No se puede desactivar el grupo porque tiene inscripciones activas");
        }
        if (Boolean.TRUE.equals(grupoRepository.hasClasesPendientes(id))) {
            throw new ConflictException("No se puede desactivar el grupo porque tiene clases pendientes");
        }
    }

    
    // ---------------- CRUD ----------------
    @Override
    public Grupo create(GrupoRequestDTO req) {
        String nombre = req.nombre().trim();
        validarHorario(req.horaInicio(), req.horaFin());
        Categoria categoria = resolverCategoria(req.categoriaId());
        Sucursal sucursal = resolverSucursal(req.sucursalId());
        boolean activo = req.activo() != null ? req.activo() : true;

        if (grupoRepository.existsByNombreIgnoreCaseAndSucursalId(nombre, sucursal.getId())) {
            throw new ConflictException("Ya existe un grupo '" + nombre + "' en esta sucursal");
        }
        if (activo) {
            validarHorarioLibre(sucursal.getId(), categoria.getId(), req.horaInicio(), req.horaFin(), -1L);
        }

        Grupo grupo = Grupo.builder()
            .nombre(nombre)
            .diasSemana(req.diasSemana().trim())
            .horaInicio(req.horaInicio())
            .horaFin(req.horaFin())
            .capacidadMax(req.capacidadMax())
            .precioPorClase(req.precioPorClase())
            .activo(activo)
            .cate(categoria)
            .sucursal(sucursal)
        .build();

        return grupoRepository.save(grupo);
    }

    @Override
    public Grupo update(Long id, GrupoRequestDTO req) {
        Grupo existente = findById(id);
        String nombre = req.nombre().trim();
        validarHorario(req.horaInicio(), req.horaFin());

        boolean activoActual = Boolean.TRUE.equals(existente.getActivo());
        boolean quedaActivo = req.activo() != null ? req.activo() : activoActual;
        boolean reactivando = quedaActivo && !activoActual;
        boolean desactivando = !quedaActivo && activoActual;

        // Categoría y sucursal se revalidan si cambiaron o si se está reactivando el grupo
        Categoria categoria = (reactivando || !existente.getCate().getId().equals(req.categoriaId()))
            ? resolverCategoria(req.categoriaId())
        : existente.getCate();
        
        Sucursal sucursal = (reactivando || !existente.getSucursal().getId().equals(req.sucursalId()))
            ? resolverSucursal(req.sucursalId())
        : existente.getSucursal();

        if (grupoRepository.existsByNombreIgnoreCaseAndSucursalIdAndIdNot(nombre, sucursal.getId(), id)) {
            throw new ConflictException("Ya existe otro grupo '" + nombre + "' en esta sucursal");
        }
        if (quedaActivo) {
            validarHorarioLibre(sucursal.getId(), categoria.getId(), req.horaInicio(), req.horaFin(), id);
        }
        if (desactivando) {
            validarPuedeDesactivar(id);
        }
        // No se puede bajar la capacidad por debajo de los inscritos activos
        if (req.capacidadMax() < existente.getCapacidadMax()) {
            long inscritos = grupoRepository.countInscripcionesActivas(id);
            if (req.capacidadMax() < inscritos) {
                throw new ConflictException("La capacidad no puede ser menor a los " + inscritos
                        + " inscritos activos");
            }
        }

        existente.setNombre(nombre);
        existente.setDiasSemana(req.diasSemana().trim());
        existente.setHoraInicio(req.horaInicio());
        existente.setHoraFin(req.horaFin());
        existente.setCapacidadMax(req.capacidadMax());
        existente.setPrecioPorClase(req.precioPorClase());
        existente.setCate(categoria);
        existente.setSucursal(sucursal);
        existente.setActivo(quedaActivo);

        return grupoRepository.save(existente);
    }

    @Override
    public void delete(Long id) {
        Grupo grupo = findById(id);
        if (Boolean.TRUE.equals(grupo.getActivo())) {
            validarPuedeDesactivar(id);
            grupo.setActivo(false);
            grupoRepository.save(grupo);
        }
    }

    // ---------------- Búsquedas ----------------
    @Override
    @Transactional(readOnly = true)
    public Grupo findById(Long id) {
        return grupoRepository.findByIdWithCategoriaAndSucursal(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public CuposGrupoDTO getCupos(Long id) {
        Grupo g = findById(id);
        long inscritos = grupoRepository.countInscripcionesActivas(id);
        long disponibles = Math.max(0, g.getCapacidadMax() - inscritos);
        return new CuposGrupoDTO(g.getCapacidadMax(), inscritos, disponibles, disponibles > 0);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Grupo> search(GrupoFiltro f) {
        if (f.precioMin() != null && f.precioMax() != null && f.precioMin().compareTo(f.precioMax()) > 0) {
            throw new BusinessRuleException("El precio mínimo no puede ser mayor al máximo");
        }
        if (f.capacidadMin() != null && f.capacidadMax() != null && f.capacidadMin() > f.capacidadMax()) {
            throw new BusinessRuleException("La capacidad mínima no puede ser mayor a la máxima");
        }
        if (f.horaDesde() != null && f.horaHasta() != null && !f.horaDesde().isBefore(f.horaHasta())) {
            throw new BusinessRuleException("'horaDesde' debe ser anterior a 'horaHasta'");
        }

        Specification<Grupo> spec = (root, query, cb) -> {
            // Trae categoría y sucursal en la misma consulta (evita N+1), salvo en consultas de conteo
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("cate", JoinType.LEFT);
                root.fetch("sucursal", JoinType.LEFT);
            }

            List<Predicate> p = new ArrayList<>();
            if (f.sucursalId() != null) {
                p.add(cb.equal(root.get("sucursal").get("id"), f.sucursalId()));
            }
            if (f.categoriaId() != null) {
                p.add(cb.equal(root.get("cate").get("id"), f.categoriaId()));
            }
            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }
            if (f.nombre() != null && !f.nombre().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nombre")), "%" + f.nombre().trim().toLowerCase() + "%"));
            }
            if (f.precioMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("precioPorClase"), f.precioMin()));
            }
            if (f.precioMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("precioPorClase"), f.precioMax()));
            }
            if (f.capacidadMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Integer>get("capacidadMax"), f.capacidadMin()));
            }
            if (f.capacidadMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<Integer>get("capacidadMax"), f.capacidadMax()));
            }
            if (f.horaDesde() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalTime>get("horaInicio"), f.horaDesde()));
            }
            if (f.horaHasta() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalTime>get("horaFin"), f.horaHasta()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return grupoRepository.findAll(spec, Sort.by("nombre").ascending());
    }

    // ---------------- Estadísticas ----------------

    @Override
    @Transactional(readOnly = true)
    public EstadisticasGrupoDTO getEstadisticas() {
        return new EstadisticasGrupoDTO(
                grupoRepository.count(),
                grupoRepository.countGruposActivos(),
                grupoRepository.countGruposInactivos(),
                toConteos(grupoRepository.countGruposByCategoria()),
                toConteos(grupoRepository.countGruposActivosByCategoria()),
                toConteos(grupoRepository.countGruposBySucursal()),
                toConteos(grupoRepository.countGruposActivosBySucursal()),
                grupoRepository.avgPrecioGruposActivos(),
                grupoRepository.sumCapacidadTotalGruposActivos()
        );
    }

    private List<ConteoDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
                .map(r -> new ConteoDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
                .toList();
    }
}
