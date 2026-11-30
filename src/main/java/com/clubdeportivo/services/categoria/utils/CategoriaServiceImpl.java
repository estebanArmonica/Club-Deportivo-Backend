package com.clubdeportivo.services.categoria.utils;

import com.clubdeportivo.dtos.categoria.CategoriaFiltro;
import com.clubdeportivo.dtos.categoria.CategoriaRequestDTO;
import com.clubdeportivo.dtos.categoria.EstadisticasCategoriaDTO;
import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Categoria;
import com.clubdeportivo.models.Deporte;

import com.clubdeportivo.repositories.ICategoriaRepository;
import com.clubdeportivo.repositories.IDeporteRepository;

import com.clubdeportivo.services.categoria.ICategoriaService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@Transactional 
@RequiredArgsConstructor
public class CategoriaServiceImpl implements ICategoriaService {

    private final IDeporteRepository deporteRepository;
    private final ICategoriaRepository categoriaRepository;

    // ---------------- Helpers privados ----------------
    private void validarRangoEdad(int min, int max) {
        if (min > max) {
            throw new BusinessRuleException("La edad mínima no puede ser mayor que la edad máxima");
        }
    }

    private Deporte resolverDeporte(Long deporteId) {
        Deporte d = deporteRepository.findById(deporteId)
                .orElseThrow(() -> new ResourceNotFoundException("Deporte no encontrado con ID: " + deporteId));
        if (!Boolean.TRUE.equals(d.getActivo())) {
            throw new BusinessRuleException("No se puede asignar una categoría a un deporte inactivo");
        }
        return d;
    }

    // ---------------- CRUD --------------

    @Override
    public Categoria create(CategoriaRequestDTO req) {
        validarRangoEdad(req.edadMinima(), req.edadMaxima());
        Deporte deporte = resolverDeporte(req.deporteId());

        if (categoriaRepository.existsByNombreIgnoreCaseAndDeporteId(req.nombre(), deporte.getId())) {
            throw new ConflictException("Ya existe la categoría '" + req.nombre() + "' en este deporte");
        }

        Categoria categoria = Categoria.builder()
                .nombre(req.nombre())
                .edadMinima(req.edadMinima())
                .edadMaxima(req.edadMaxima())
                .activo(req.activo() != null ? req.activo() : true)
                .deporte(deporte)
                .build();

        return categoriaRepository.save(categoria);
    }

    @Override
    public Categoria update(Long id, CategoriaRequestDTO req) {
        Categoria existente = findById(id);
        validarRangoEdad(req.edadMinima(), req.edadMaxima());

        // Solo se valida el deporte (existe y está activo) si cambió
        Deporte deporte = existente.getDeporte().getId().equals(req.deporteId())
                ? existente.getDeporte()
                : resolverDeporte(req.deporteId());

        if (categoriaRepository.existsByNombreIgnoreCaseAndDeporteIdAndIdNot(req.nombre(), deporte.getId(), id)) {
            throw new ConflictException("Ya existe otra categoría '" + req.nombre() + "' en este deporte");
        }

        existente.setNombre(req.nombre());
        existente.setEdadMinima(req.edadMinima());
        existente.setEdadMaxima(req.edadMaxima());
        existente.setDeporte(deporte);
        if (req.activo() != null) existente.setActivo(req.activo());

        return categoriaRepository.save(existente);
    }

    @Override
    public void deleteLogical(Long id) {
        Categoria categoria = findById(id);
        if (Boolean.TRUE.equals(categoriaRepository.hasGruposAsociados(id))) {
            throw new ConflictException("No se puede desactivar la categoría porque tiene grupos asociados");
        }
        categoria.setActivo(false);
        categoriaRepository.save(categoria);
    }
   
    // ---------------- Búsquedas ----------------

    @Override
    @Transactional(readOnly = true)
    public Categoria findById(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Categoria> search(CategoriaFiltro f) {
        Specification<Categoria> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.deporteId() != null) {
                p.add(cb.equal(root.get("deporte").get("id"), f.deporteId()));
            }
            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }
            if (f.nombre() != null && !f.nombre().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nombre")), "%" + f.nombre().trim().toLowerCase() + "%"));
            }
            if (f.edad() != null) {
                p.add(cb.lessThanOrEqualTo(root.<Integer>get("edadMinima"), f.edad()));
                p.add(cb.greaterThanOrEqualTo(root.<Integer>get("edadMaxima"), f.edad()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return categoriaRepository.findAll(spec, Sort.by("nombre").ascending());
    }

    // ---------------- Estadísticas ----------------

    @Override
    @Transactional(readOnly = true)
    public EstadisticasCategoriaDTO getEstadisticas() {
        return new EstadisticasCategoriaDTO(
                categoriaRepository.count(),
                categoriaRepository.countCategoriasActivas(),
                categoriaRepository.countCategoriasInactivas(),
                toConteos(categoriaRepository.countCategoriasByDeporte()),
                toConteos(categoriaRepository.countCategoriasActivasByDeporte())
        );
    }

    private List<ConteoDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
                .map(r -> new ConteoDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
                .toList();
    }  
}
