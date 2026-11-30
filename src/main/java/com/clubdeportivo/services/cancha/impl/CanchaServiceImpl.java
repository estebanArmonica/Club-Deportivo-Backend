package com.clubdeportivo.services.cancha.impl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.cancha.CanchaFiltro;
import com.clubdeportivo.dtos.cancha.CanchaRequestDTO;
import com.clubdeportivo.dtos.cancha.ConteoCanchaDTO;
import com.clubdeportivo.dtos.cancha.EstadisticasCanchaDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Cancha;
import com.clubdeportivo.models.Sucursal;
import com.clubdeportivo.repositories.ICanchaRepository;
import com.clubdeportivo.repositories.ISucursalRepository;
import com.clubdeportivo.services.cancha.ICanchaService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class CanchaServiceImpl implements ICanchaService {
    private final ICanchaRepository canchaRepository;
    private final ISucursalRepository sucursalRepository;

    // ---------------------------------- Helpers privados ---------------------------------------
    private Sucursal resolverSucursal(Long sucursalId) {
        Sucursal s = sucursalRepository.findById(sucursalId)
            .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada con ID: " + sucursalId));
        if (!Boolean.TRUE.equals(s.getActivo())) {
            throw new BusinessRuleException("No se puede asignar una cancha a una sucursal inactiva");
        }
        return s;
    }

    // ----------------------------------- CRUD ------------------------------------------------

    @Override
    public Cancha create(CanchaRequestDTO req) {
        Sucursal sucursal = resolverSucursal(req.sucursalId());

        if (canchaRepository.existsByNombreIgnoreCaseAndSucursalId(req.nombre(), sucursal.getId())) {
            throw new ConflictException("Ya existe una cancha '" + req.nombre() + "' en esta sucursal");
        }

        Cancha cancha = Cancha.builder()
            .nombre(req.nombre())
            .tipo(req.tipo())
            .capacidad(req.capacidad())
            .disponible(req.disponible() != null ? req.disponible() : true)
            .sucursal(sucursal)
        .build();

        return canchaRepository.save(cancha);
    }

    @Override
    public Cancha update(Long id, CanchaRequestDTO req) {
        Cancha existente = findById(id);

        // Solo se valida la sucursal (existe y está activa) si cambió
        Sucursal sucursal = existente.getSucursal().getId().equals(req.sucursalId())
                ? existente.getSucursal()
                : resolverSucursal(req.sucursalId());

        if (canchaRepository.existsByNombreIgnoreCaseAndSucursalIdAndIdNot(req.nombre(), sucursal.getId(), id)) {
            throw new ConflictException("Ya existe otra cancha '" + req.nombre() + "' en esta sucursal");
        }

        existente.setNombre(req.nombre());
        existente.setTipo(req.tipo());
        existente.setCapacidad(req.capacidad());
        existente.setSucursal(sucursal);
        if (req.disponible() != null) existente.setDisponible(req.disponible());

        return canchaRepository.save(existente);
    }

    @Override
    public Cancha cambiarDisponibilidad(Long id, boolean disponible) {
        Cancha cancha = findById(id);
        cancha.setDisponible(disponible);
        return canchaRepository.save(cancha);
    }

    @Override
    public void delete(Long id) {
        Cancha cancha = findById(id);
        if (Boolean.TRUE.equals(canchaRepository.hasReservasAsociadas(id))) {
            throw new ConflictException("No se puede desactivar la cancha porque tiene reservas asociadas");
        }
        cancha.setDisponible(false);
        canchaRepository.save(cancha);
    }

    // ------------------- Busquedas ------------------------------------

    @Override
    @Transactional(readOnly = true)
    public Cancha findById(Long id) {
        return canchaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cancha no encontrada con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Cancha> search(CanchaFiltro f) {
        if (f.capacidadMin() != null && f.capacidadMax() != null && f.capacidadMin() > f.capacidadMax()) {
            throw new BusinessRuleException("La capacidad mínima no puede ser mayor a la máxima");
        }

        Specification<Cancha> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.sucursalId() != null) {
                p.add(cb.equal(root.get("sucursal").get("id"), f.sucursalId()));
            }
            if (f.tipo() != null && !f.tipo().isBlank()) {
                p.add(cb.equal(cb.lower(root.get("tipo")), f.tipo().trim().toLowerCase()));
            }
            if (f.disponible() != null) {
                p.add(cb.equal(root.get("disponible"), f.disponible()));
            }
            if (f.nombre() != null && !f.nombre().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nombre")), "%" + f.nombre().trim().toLowerCase() + "%"));
            }
            if (f.capacidadMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Integer>get("capacidad"), f.capacidadMin()));
            }
            if (f.capacidadMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<Integer>get("capacidad"), f.capacidadMax()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return canchaRepository.findAll(spec, Sort.by("nombre").ascending());
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getTiposDisponibles() {
        return canchaRepository.findDistinctTiposByDisponibleTrue();
    }

    // ------------------------------ Estadistica ----------------------------------------
    
    @Override
    @Transactional(readOnly = true)
    public EstadisticasCanchaDTO getEstadisticas() {
        return new EstadisticasCanchaDTO(
                canchaRepository.count(),
                canchaRepository.countCanchasDisponibles(),
                canchaRepository.countCanchasNoDisponibles(),
                toConteos(canchaRepository.countCanchasByTipo()),
                toConteos(canchaRepository.countCanchasDisponiblesByTipo()),
                toConteos(canchaRepository.countCanchasBySucursal()),
                toConteos(canchaRepository.countCanchasDisponiblesBySucursal()),
                canchaRepository.avgCapacidadCanchasDisponibles(),
                canchaRepository.sumCapacidadTotalCanchasDisponibles()
        );
    }

    private List<ConteoCanchaDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
                .map(r -> new ConteoCanchaDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
                .toList();
    }
}
