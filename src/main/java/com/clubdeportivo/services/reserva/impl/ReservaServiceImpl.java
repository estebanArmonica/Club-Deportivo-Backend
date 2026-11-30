package com.clubdeportivo.services.reserva.impl;

import java.time.LocalDate;
import java.time.LocalTime;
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
import com.clubdeportivo.dtos.reserva.EstadisticasReservaDTO;
import com.clubdeportivo.dtos.reserva.ReservaCreateDTO;
import com.clubdeportivo.dtos.reserva.ReservaFiltro;
import com.clubdeportivo.dtos.reserva.ReservaUpdateDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Cancha;
import com.clubdeportivo.models.Equipo;
import com.clubdeportivo.models.Reserva;
import com.clubdeportivo.repositories.ICanchaRepository;
import com.clubdeportivo.repositories.IEquipoRepository;
import com.clubdeportivo.repositories.IReservaRepository;
import com.clubdeportivo.services.reserva.IReservaService;

import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class ReservaServiceImpl implements IReservaService {
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private static final String PENDIENTE  = "pendiente";
    private static final String CONFIRMADA = "confirmada";
    private static final String CANCELADA  = "cancelada";
    private static final String COMPLETADA = "completada";

    /** Transiciones permitidas. cancelada y completada son estados finales. */
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
        PENDIENTE,  Set.of(CONFIRMADA, CANCELADA),
        CONFIRMADA, Set.of(COMPLETADA, CANCELADA),
        CANCELADA,  Set.of(),
        COMPLETADA, Set.of()
    );

    private final IReservaRepository reservaRepository;
    private final IEquipoRepository equipoRepository;
    private final ICanchaRepository canchaRepository;

    // ---------------- Helpers privados ----------------
    private void validarHorario(LocalTime inicio, LocalTime fin) {
        if (!inicio.isBefore(fin)) {
            throw new BusinessRuleException("La hora de inicio debe ser anterior a la hora de fin");
        }
    }

    private void validarFechaNoPasada(LocalDate fecha) {
        if (fecha.isBefore(LocalDate.now(ZONA))) {
            throw new BusinessRuleException("No se puede reservar en una fecha pasada");
        }
    }

    private Equipo resolverEquipo(Long id) {
        Equipo e = equipoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipo no encontrado con ID: " + id));
        if (!Boolean.TRUE.equals(e.getActivo())) {
            throw new BusinessRuleException("No se puede reservar para un equipo inactivo");
        }
        return e;
    }

    private Cancha resolverCancha(Long id) {
        Cancha c = canchaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cancha no encontrada con ID: " + id));
        if (!Boolean.TRUE.equals(c.getDisponible())) {
            throw new BusinessRuleException("No se puede reservar una cancha no disponible");
        }
        return c;
    }

    /** excluirId = -1L al crear (ningún ID es negativo; null rompería la consulta). */
    private void validarCanchaLibre(Long canchaId, LocalDate fecha, LocalTime inicio, LocalTime fin, Long excluirId) {
        if (Boolean.TRUE.equals(reservaRepository.existsReservaEnHorario(
                canchaId, fecha, inicio, fin, excluirId))) {
            throw new ConflictException("La cancha no está disponible en el horario solicitado");
        }
    }

    private String normalizarEstado(String estado) {
        String e = estado.trim().toLowerCase();
        if (!TRANSICIONES.containsKey(e)) {
            throw new BusinessRuleException(
                    "Estado no válido. Debe ser: pendiente, confirmada, cancelada o completada");
        }
        return e;
    }

    // ---------------- CRUD ----------------
    @Override
    public Reserva create(ReservaCreateDTO req) {
        validarHorario(req.horaReserva(), req.horaFin());
        validarFechaNoPasada(req.fechReserva());
        Equipo equipo = resolverEquipo(req.equipoId());
        Cancha cancha = resolverCancha(req.canchaId());
        validarCanchaLibre(cancha.getId(), req.fechReserva(), req.horaReserva(), req.horaFin(), -1L);

        Reserva reserva = Reserva.builder()
                .fechReserva(req.fechReserva())
                .horaReserva(req.horaReserva())
                .horaFin(req.horaFin())
                .estado(PENDIENTE)                           // siempre nace pendiente
                .fechCreacion(LocalDate.now(ZONA))
                .observaciones(req.observaciones() != null ? req.observaciones() : "")
                .equipo(equipo)
                .cancha(cancha)
                .build();

        return reservaRepository.save(reserva);
    }

    @Override
    public Reserva update(Long id, ReservaUpdateDTO req) {
        Reserva existente = findById(id);

        if (CANCELADA.equals(existente.getEstado()) || COMPLETADA.equals(existente.getEstado())) {
            throw new ConflictException("No se puede modificar una reserva " + existente.getEstado());
        }
        validarHorario(req.horaReserva(), req.horaFin());

        // Solo se exige fecha futura si la fecha cambió
        if (!existente.getFechReserva().equals(req.fechReserva())) {
            validarFechaNoPasada(req.fechReserva());
        }

        // Equipo y cancha se revalidan solo si cambiaron
        Equipo equipo = existente.getEquipo().getId().equals(req.equipoId())
                ? existente.getEquipo()
                : resolverEquipo(req.equipoId());
        Cancha cancha = existente.getCancha().getId().equals(req.canchaId())
                ? existente.getCancha()
                : resolverCancha(req.canchaId());

        // Excluye la propia reserva: antes chocaba consigo misma
        validarCanchaLibre(cancha.getId(), req.fechReserva(), req.horaReserva(), req.horaFin(), id);

        existente.setFechReserva(req.fechReserva());
        existente.setHoraReserva(req.horaReserva());
        existente.setHoraFin(req.horaFin());
        existente.setEquipo(equipo);
        existente.setCancha(cancha);
        existente.setObservaciones(req.observaciones() != null ? req.observaciones() : "");

        return reservaRepository.save(existente);
    }

    @Override
    public Reserva cambiarEstado(Long id, String nuevoEstado) {
        Reserva reserva = findById(id);
        String destino = normalizarEstado(nuevoEstado);
        String actual = reserva.getEstado().toLowerCase();

        if (!TRANSICIONES.getOrDefault(actual, Set.of()).contains(destino)) {
            throw new ConflictException("No se puede pasar de '" + actual + "' a '" + destino + "'");
        }

        reserva.setEstado(destino);
        return reservaRepository.save(reserva);
    }

    @Override
    public void delete(Long id) {
        Reserva reserva = findById(id);

        // Las reservas confirmadas o completadas son historial: se cancelan, no se borran
        String estado = reserva.getEstado().toLowerCase();
        if (!PENDIENTE.equals(estado) && !CANCELADA.equals(estado)) {
            throw new ConflictException("No se puede eliminar una reserva " + estado
                    + "; cancélela en su lugar");
        }
        reservaRepository.delete(reserva);
    }

    // ---------------- Búsquedas ----------------
    @Override
    @Transactional(readOnly = true)
    public Reserva findById(Long id) {
        return reservaRepository.findByIdWithEquipoAndCancha(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Reserva> search(ReservaFiltro f) {
        return reservaRepository.findAll(buildSpec(f),
                Sort.by(Sort.Order.desc("fechReserva"), Sort.Order.asc("horaReserva")));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Reserva> search(ReservaFiltro f, Pageable pageable) {
        return reservaRepository.findAll(buildSpec(f), pageable);
    }

    private Specification<Reserva> buildSpec(ReservaFiltro f) {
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
            // Trae equipo y cancha en la misma consulta (evita N+1), salvo en consultas de conteo
            if (query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("equipo", JoinType.LEFT);
                root.fetch("cancha", JoinType.LEFT);
            }

            List<Predicate> p = new ArrayList<>();
            if (f.equipoId() != null) {
                p.add(cb.equal(root.get("equipo").get("id"), f.equipoId()));
            }
            if (f.canchaId() != null) {
                p.add(cb.equal(root.get("cancha").get("id"), f.canchaId()));
            }
            if (f.sucursalId() != null) {
                p.add(cb.equal(root.get("cancha").get("sucursal").get("id"), f.sucursalId()));
            }
            if (f.clubId() != null) {
                p.add(cb.equal(root.get("cancha").get("sucursal").get("club").get("id"), f.clubId()));
            }
            if (f.estado() != null && !f.estado().isBlank()) {
                p.add(cb.equal(root.get("estado"), f.estado().trim().toLowerCase()));
            }
            if (f.fecha() != null) {
                p.add(cb.equal(root.get("fechReserva"), f.fecha()));
            }
            if (f.desde() != null) {
                p.add(cb.between(root.<LocalDate>get("fechReserva"), f.desde(), f.hasta()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isCanchaDisponible(Long canchaId, LocalDate fecha, LocalTime inicio, LocalTime fin) {
        validarHorario(inicio, fin);
        if (!canchaRepository.existsById(canchaId)) {
            throw new ResourceNotFoundException("Cancha no encontrada con ID: " + canchaId);
        }
        return !Boolean.TRUE.equals(reservaRepository.existsReservaEnHorario(canchaId, fecha, inicio, fin, -1L));
    }

    // ---------------- Estadísticas ----------------
    @Override
    @Transactional(readOnly = true)
    public EstadisticasReservaDTO getEstadisticas() {
        return new EstadisticasReservaDTO(
            reservaRepository.count(),
            toConteos(reservaRepository.countReservasByEstado()),
            toConteos(reservaRepository.countReservasByCancha()),
            toConteos(reservaRepository.countReservasByEquipo()),
            reservaRepository.countReservasByMes().stream()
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
