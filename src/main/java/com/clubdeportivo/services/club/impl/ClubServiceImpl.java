package com.clubdeportivo.services.club.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.club.ClubFiltro;
import com.clubdeportivo.dtos.club.ClubRequestDTO;
import com.clubdeportivo.dtos.club.EstadisticasClubDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Club;
import com.clubdeportivo.repositories.IClubRepository;
import com.clubdeportivo.services.club.IClubService;
import com.clubdeportivo.utils.RutUtils;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class ClubServiceImpl implements IClubService {
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private final IClubRepository clubRepository;

    // ---------------- Helpers privados ----------------

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase();
    }

    /** Un club solo se desactiva si no tiene sucursales ni usuarios (vale para DELETE y PUT). */
    private void validarPuedeDesactivar(Long id) {
        if (Boolean.TRUE.equals(clubRepository.hasSucursalesAsociadas(id))) {
            throw new ConflictException("No se puede desactivar el club porque tiene sucursales asociadas");
        }
        if (Boolean.TRUE.equals(clubRepository.hasUsuariosAsociados(id))) {
            throw new ConflictException("No se puede desactivar el club porque tiene usuarios asociados");
        }
    }

    // ---------------- CRUD ----------------

    @Override
    public Club create(ClubRequestDTO req) {
        String nombre = req.nombre().trim();
        String rut   = req.rut().trim();
        String email  = normalizarEmail(req.email());

        if (clubRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictException("Ya existe un club con el nombre: " + nombre);
        }
        if (clubRepository.existsByRut(rut)) {
            throw new ConflictException("Ya existe un club con el RUT: " + rut);
        }
        if (clubRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Ya existe un club con el email: " + email);
        }

        Club club = Club.builder()
            .nombre(nombre)
            .rut(rut)
            .telefono(req.telefono().trim())
            .email(email)
            .direccion(req.direccion().trim())
            .activo(req.activo() != null ? req.activo() : true)
            .fechCreacion(LocalDate.now(ZONA))
        .build();

        return clubRepository.save(club);
    }

    @Override
    public Club update(Long id, ClubRequestDTO req) {
        Club existente = findById(id);

        String nombre = req.nombre().trim();
        String rut   = req.rut().trim();
        String email  = normalizarEmail(req.email());

        if (clubRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictException("Ya existe otro club con el nombre: " + nombre);
        }
        if (clubRepository.existsByRutAndIdNot(rut, id)) {
            throw new ConflictException("Ya existe otro club con el CUIT: " + rut);
        }
        if (clubRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Ya existe otro club con el email: " + email);
        }

        // Si este PUT desactiva el club, se aplican las mismas reglas que el DELETE
        if (Boolean.FALSE.equals(req.activo()) && Boolean.TRUE.equals(existente.getActivo())) {
            validarPuedeDesactivar(id);
        }

        existente.setNombre(nombre);
        existente.setRut(rut);
        existente.setTelefono(req.telefono().trim());
        existente.setEmail(email);
        existente.setDireccion(req.direccion().trim());
        if (req.activo() != null) existente.setActivo(req.activo());

        return clubRepository.save(existente);
    }

    @Override
    public void deleteLogical(Long id) {
        Club club = findById(id);
        if (Boolean.TRUE.equals(club.getActivo())) {
            validarPuedeDesactivar(id);
            club.setActivo(false);
            clubRepository.save(club);
        }
    }

    // ---------------- Búsquedas ----------------

    @Override
    @Transactional(readOnly = true)
    public Club findById(Long id) {
        return clubRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Club no encontrado con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Club> search(ClubFiltro f) {
        if (f.creadoDesde() != null && f.creadoHasta() != null && f.creadoDesde().isAfter(f.creadoHasta())) {
            throw new BusinessRuleException("'creadoDesde' no puede ser posterior a 'creadoHasta'");
        }

        Specification<Club> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.activo() != null) {
                p.add(cb.equal(root.get("activo"), f.activo()));
            }
            if (f.nombre() != null && !f.nombre().isBlank()) {
                p.add(cb.like(cb.lower(root.get("nombre")), "%" + f.nombre().trim().toLowerCase() + "%"));
            }
            if (f.direccion() != null && !f.direccion().isBlank()) {
                p.add(cb.like(cb.lower(root.get("direccion")), "%" + f.direccion().trim().toLowerCase() + "%"));
            }
            if (f.rut() != null && !f.rut().isBlank()) {
                p.add(cb.equal(root.get("rut"), RutUtils.formatear(f.rut())));
            }
            if (f.email() != null && !f.email().isBlank()) {
                p.add(cb.equal(root.get("email"), normalizarEmail(f.email())));
            }
            if (f.creadoDesde() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<LocalDate>get("fechCreacion"), f.creadoDesde()));
            }
            if (f.creadoHasta() != null) {
                p.add(cb.lessThanOrEqualTo(root.<LocalDate>get("fechCreacion"), f.creadoHasta()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return clubRepository.findAll(spec, Sort.by("nombre").ascending());
    }
    
    // ---------------- Estadísticas ----------------

    @Override
    @Transactional(readOnly = true)
    public EstadisticasClubDTO getEstadisticas() {
        return new EstadisticasClubDTO(
            clubRepository.countTotalClubes(),
            clubRepository.countClubesActivos(),
            clubRepository.countClubesInactivos(),
            clubRepository.countClubesByMesCreacion().stream()
                .map(r -> new ConteoMesDTO(
                    ((Number) r[0]).intValue(),
                    ((Number) r[1]).intValue(),
                    ((Number) r[2]).longValue())
                )
            .toList()
        );
    }
}
