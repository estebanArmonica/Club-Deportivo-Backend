package com.clubdeportivo.services.deporte.utils;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.deporte.DeporteFiltro;
import com.clubdeportivo.dtos.deporte.DeporteRequestDTO;
import com.clubdeportivo.dtos.deporte.EstadisticasDeporteDTO;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Deporte;
import com.clubdeportivo.repositories.IDeporteRepository;
import com.clubdeportivo.services.deporte.IDeporteService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class DeporteServiceImpl implements IDeporteService {

    private final IDeporteRepository deporteRepository;

    // ---------------- Helpers privados ----------------

    /** Un deporte solo se desactiva si no tiene categorías activas (vale para DELETE y PUT). */
    private void validarPuedeDesactivar(Long id) {
        if (Boolean.TRUE.equals(deporteRepository.hasCategoriasActivas(id))) {
            throw new ConflictException("No se puede desactivar el deporte porque tiene categorías activas");
        }
    }

    // ---------------- Logica del negocio ----------------

    @Override
    public Deporte create(DeporteRequestDTO req) {
        String nombre = req.nombre().trim();

        if (deporteRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictException("Ya existe un deporte con el nombre: " + nombre);
        }

        Deporte deporte = Deporte.builder()
                .nombre(nombre)
                .descripcion(req.descripcion().trim())
                .activo(req.activo() != null ? req.activo() : true)
                .build();

        return deporteRepository.save(deporte);
    }

    @Override
    public Deporte update(Long id, DeporteRequestDTO req) {
        Deporte existente = findById(id);
        String nombre = req.nombre().trim();

        if (deporteRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictException("Ya existe otro deporte con el nombre: " + nombre);
        }

        // Si este PUT desactiva el deporte, se aplican las mismas reglas que el DELETE
        if (Boolean.FALSE.equals(req.activo()) && Boolean.TRUE.equals(existente.getActivo())) {
            validarPuedeDesactivar(id);
        }

        existente.setNombre(nombre);
        existente.setDescripcion(req.descripcion().trim());
        if (req.activo() != null) existente.setActivo(req.activo());

        return deporteRepository.save(existente);
    }

    @Override
    public void delete(Long id) {
        Deporte deporte = findById(id);
        if (Boolean.TRUE.equals(deporte.getActivo())) {
            validarPuedeDesactivar(id);
            deporte.setActivo(false);
            deporteRepository.save(deporte);
        }
    }

    // ---------------- Búsquedas ----------------

    @Override
    @Transactional(readOnly = true)
    public Deporte findById(Long id) {
        return deporteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deporte no encontrado con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Deporte> search(DeporteFiltro f) {
        Specification<Deporte> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }
            if (f.nombre() != null && !f.nombre().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nombre")), "%" + f.nombre().trim().toLowerCase() + "%"));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return deporteRepository.findAll(spec, Sort.by("nombre").ascending());
    }

    // ---------------- Estadísticas ----------------
    @Override
    @Transactional(readOnly = true)
    public EstadisticasDeporteDTO getEstadisticas() {
        return new EstadisticasDeporteDTO(
                deporteRepository.countTotalDeportes(),
                deporteRepository.countDeportesActivos(),
                deporteRepository.countDeportesInactivos()
        );
    }
}