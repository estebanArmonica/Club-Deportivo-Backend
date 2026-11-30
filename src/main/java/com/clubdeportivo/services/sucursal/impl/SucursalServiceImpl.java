package com.clubdeportivo.services.sucursal.impl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.sucursal.EstadisticasSucursalDTO;
import com.clubdeportivo.dtos.sucursal.SucursalFiltro;
import com.clubdeportivo.dtos.sucursal.SucursalRequestDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Club;
import com.clubdeportivo.models.Sucursal;
import com.clubdeportivo.repositories.IClubRepository;
import com.clubdeportivo.repositories.ISucursalRepository;
import com.clubdeportivo.services.sucursal.ISucursalService;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class SucursalServiceImpl implements ISucursalService {
    private final ISucursalRepository sucursalRepository;
    private final IClubRepository clubRepository;

    // ---------------- Helpers privados ----------------
    private Club resolverClub(Long clubId) {
        Club c = clubRepository.findById(clubId)
                .orElseThrow(() -> new ResourceNotFoundException("Club no encontrado con ID: " + clubId));
        if (!Boolean.TRUE.equals(c.getActivo())) {
            throw new BusinessRuleException("No se puede asignar una sucursal a un club inactivo");
        }
        return c;
    }

    /** Una sucursal solo se desactiva sin grupos, canchas ni encargados activos (vale para DELETE y PUT). */
    private void validarPuedeDesactivar(Long id) {
        if (Boolean.TRUE.equals(sucursalRepository.hasGruposActivos(id))) {
            throw new ConflictException("No se puede desactivar la sucursal porque tiene grupos activos");
        }
        if (Boolean.TRUE.equals(sucursalRepository.hasCanchasDisponibles(id))) {
            throw new ConflictException("No se puede desactivar la sucursal porque tiene canchas disponibles");
        }
        if (Boolean.TRUE.equals(sucursalRepository.hasEncargadosActivos(id))) {
            throw new ConflictException("No se puede desactivar la sucursal porque tiene encargados activos");
        }
    }

    // ---------------- CRUD ----------------
    @Override
    public Sucursal create(SucursalRequestDTO req) {
        String nombre = req.nombre().trim();
        Club club = resolverClub(req.clubId());

        if (sucursalRepository.existsByNombreIgnoreCaseAndClubId(nombre, club.getId())) {
            throw new ConflictException("Ya existe una sucursal '" + nombre + "' en este club");
        }

        Sucursal sucursal = Sucursal.builder()
            .nombre(nombre)
            .direccion(req.direccion().trim())
            .telefono(req.telefono().trim())
            .activo(req.activo() != null ? req.activo() : true)
            .club(club)
        .build();

        return sucursalRepository.save(sucursal);
    }

    @Override
    public Sucursal update(Long id, SucursalRequestDTO req) {
        Sucursal existente = findById(id);
        String nombre = req.nombre().trim();

        boolean activoActual = Boolean.TRUE.equals(existente.getActivo());
        boolean quedaActivo = req.activo() != null ? req.activo() : activoActual;
        boolean reactivando = quedaActivo && !activoActual;
        boolean desactivando = !quedaActivo && activoActual;
        boolean cambiaClub = !existente.getClub().getId().equals(req.clubId());

        // El club se revalida si cambió o si se reactiva la sucursal
        Club club = (reactivando || cambiaClub) ? resolverClub(req.clubId()) : existente.getClub();

        if (sucursalRepository.existsByNombreIgnoreCaseAndClubIdAndIdNot(nombre, club.getId(), id)) {
            throw new ConflictException("Ya existe otra sucursal '" + nombre + "' en este club");
        }
        if (desactivando) {
            validarPuedeDesactivar(id);
        }
        // Mover una sucursal con grupos, canchas o encargados activos dejaría datos colgando
        if (cambiaClub) {
            validarPuedeDesactivar(id);
        }

        existente.setNombre(nombre);
        existente.setDireccion(req.direccion().trim());
        existente.setTelefono(req.telefono().trim());
        existente.setClub(club);
        existente.setActivo(quedaActivo);

        return sucursalRepository.save(existente);
    }

    @Override
    public void delete(Long id) {
        Sucursal sucursal = findById(id);
        if (Boolean.TRUE.equals(sucursal.getActivo())) {
            validarPuedeDesactivar(id);
            sucursal.setActivo(false);
            sucursalRepository.save(sucursal);
        }
    }

    // ---------------- Búsquedas ----------------
    @Override
    @Transactional(readOnly = true)
    public Sucursal findById(Long id) {
        return sucursalRepository.findByIdWithClub(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Sucursal> search(SucursalFiltro f) {
        Specification<Sucursal> spec = (root, query, cb) -> {
            // Trae el club en la misma consulta (evita N+1), salvo en consultas de conteo
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("club", JoinType.LEFT);
            }

            List<Predicate> p = new ArrayList<>();
            if (f.clubId() != null) {
                p.add(cb.equal(root.get("club").get("id"), f.clubId()));
            }
            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }
            if (f.nombre() != null && !f.nombre().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nombre")), "%" + f.nombre().trim().toLowerCase() + "%"));
            }
            if (f.direccion() != null && !f.direccion().isBlank()) {
                p.add(cb.like(cb.lower(root.get("direccion")), "%" + f.direccion().trim().toLowerCase() + "%"));
            }
            if (f.telefono() != null && !f.telefono().isBlank()) {
                p.add(cb.equal(root.get("telefono"), f.telefono().trim()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return sucursalRepository.findAll(spec, Sort.by("nombre").ascending());
    }

    // ---------------- Estadísticas ----------------
    @Override
    @Transactional(readOnly = true)
    public EstadisticasSucursalDTO getEstadisticas() {
        return new EstadisticasSucursalDTO(
            sucursalRepository.count(),
            sucursalRepository.countSucursalesActivas(),
            sucursalRepository.countSucursalesInactivas(),
            toConteos(sucursalRepository.countSucursalesByClub()),
            toConteos(sucursalRepository.countSucursalesActivasByClub())
        );
    }

    private List<ConteoDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
            .map(r -> new ConteoDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
        .toList();
    }
    
}
