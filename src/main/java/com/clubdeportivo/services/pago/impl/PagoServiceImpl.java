package com.clubdeportivo.services.pago.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.common.ConteoDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;
import com.clubdeportivo.dtos.pago.CalculoMontoPagoDTO;
import com.clubdeportivo.dtos.pago.EstadisticasPagoDTO;
import com.clubdeportivo.dtos.pago.PagoCreateDTO;
import com.clubdeportivo.dtos.pago.PagoFiltro;
import com.clubdeportivo.dtos.pago.PagoUpdateDTO;
import com.clubdeportivo.dtos.pago.ResumenDiarioDTO;
import com.clubdeportivo.dtos.pago.TotalPagosDTO;
import com.clubdeportivo.enums.pago.PlazoPago;
import com.clubdeportivo.enums.pago.TipoPago;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Apoderado;
import com.clubdeportivo.models.Inscripcion;
import com.clubdeportivo.models.Pago;
import com.clubdeportivo.repositories.IAsistenciaRepository;
import com.clubdeportivo.repositories.IInscripcionRepository;
import com.clubdeportivo.repositories.IPagoRepository;
import com.clubdeportivo.services.pago.IPagoService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class PagoServiceImpl implements IPagoService {
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private static final String PENDIENTE   = "pendiente";
    private static final String PAGADO      = "pagado";
    private static final String CANCELADO   = "cancelado";
    private static final String REEMBOLSADO = "reembolsado";
    private static final List<String> VIGENTES = List.of("pendiente", "pagado");
    private static final int RENOVACION_ANTICIPADA_DIAS = 30;

    /** Transiciones permitidas. cancelado y reembolsado son estados finales. */
    private static final Map<String, Set<String>> TRANSICIONES = Map.of(
        PENDIENTE,   Set.of(PAGADO, CANCELADO),
        PAGADO,      Set.of(REEMBOLSADO),
        CANCELADO,   Set.of(),
        REEMBOLSADO, Set.of()
    );

    private final IPagoRepository pagoRepository;
    private final IInscripcionRepository inscripcionRepository;
    private final IAsistenciaRepository asistenciaRepository;

    // ---------------- Helpers privados ----------------
    private String normalizarEstado(String estado) {
        String e = estado.trim().toLowerCase();

        if(estado == null || estado.isBlank()){
            throw new BusinessRuleException("El estado no puede estar vacío");
        }

        if (!TRANSICIONES.containsKey(e)) {
            throw new BusinessRuleException(
                    "Estado no válido. Debe ser: pendiente, pagado, cancelado o reembolsado");
        }
        return e;
    }

    private void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new BusinessRuleException("'desde' no puede ser posterior a 'hasta'");
        }
    }
    
    // ---------------- CRUD ----------------
    @Override
    public Pago create(PagoCreateDTO req) {
        Inscripcion inscripcion = inscripcionRepository.findById(req.inscripcionId())
            .orElseThrow(() -> new ResourceNotFoundException("Inscripción no encontrada con ID: " + req.inscripcionId()));

        if ("cancelada".equalsIgnoreCase(inscripcion.getEstado()) || "inactiva".equalsIgnoreCase(inscripcion.getEstado())) {
            throw new BusinessRuleException("No se puede registrar un pago para una inscripción " + inscripcion.getEstado());
        }

        String estado = req.estado() != null ? normalizarEstado(req.estado()) : PENDIENTE;
        
        if (PENDIENTE.equals(estado) && pagoRepository.existsPagoPendienteByInscripcionId(inscripcion.getId())) {
            throw new ConflictException("Ya existe un pago pendiente para esta inscripción; actualícelo en lugar de crear otro");
        }

        // cotiza la tarifa sugerida para 1 clase 
        CalculoMontoPagoDTO calculo = calcularMontoSugerido(inscripcion.getId(), null, 1);
        String obs = req.observaciones() != null ? req.observaciones().trim() : "";
        
        if (req.monto() != calculo.montoFinal() && obs.isBlank()) {
            throw new BusinessRuleException(
                "El monto ingresado (" + req.monto() + ") difiere del sugerido (" + calculo.montoFinal()
                + " - " + calculo.detalleRegla() + "). Debe indicar el motivo en observaciones"
            );
        }

        LocalDate fecha = req.fechPago() != null ? req.fechPago() : LocalDate.now(ZONA);

        LocalDate hoy = LocalDate.now(ZONA), desde, hasta;
        switch (req.tipo()) {
            case INSCRIPCION -> {
                if (!inscripcion.isRequierePago()) {
                    throw new BusinessRuleException("Esta inscripción no requiere pago");
                }
                if (pagoRepository.existsByInscripcionIdAndTipoAndEstadoIn(
                        inscripcion.getId(), TipoPago.INSCRIPCION, VIGENTES)) {
                    throw new ConflictException("La inscripción ya tiene un pago registrado (se paga una sola vez)");
                }
                desde = inscripcion.getFechInicio();
                hasta = inscripcion.getFechFin();
            }
            case MATRICULA -> {
                if (req.plazo() == null) throw new BusinessRuleException("Indique el plazo de la matrícula");
                Optional<Pago> previa = pagoRepository
                        .findFirstByInscripcionIdAndTipoAndEstadoInOrderByPeriodoHastaDesc(
                                inscripcion.getId(), TipoPago.MATRICULA, VIGENTES);
                desde = hoy;
                if (previa.isPresent() && !previa.get().getPeriodoHasta().isBefore(hoy)) {
                    LocalDate venceEl = previa.get().getPeriodoHasta();
                    if (ChronoUnit.DAYS.between(hoy, venceEl) > RENOVACION_ANTICIPADA_DIAS) {
                        throw new ConflictException("La matrícula está vigente hasta " + venceEl
                                + "; solo puede renovarse en los últimos " + RENOVACION_ANTICIPADA_DIAS + " días");
                    }
                    desde = venceEl.plusDays(1);               // la renovación continúa donde termina la anterior
                }
                hasta = (req.plazo() == PlazoPago.SEMESTRAL ? desde.plusMonths(6) : desde.plusYears(1)).minusDays(1);
            }
            case MENSUALIDAD -> {
                if (req.periodo() == null) throw new BusinessRuleException("Indique el mes que se paga");
                desde = req.periodo().atDay(1);
                hasta = req.periodo().atEndOfMonth();
            }
            default -> throw new IllegalStateException();
        }

        Pago pago = Pago.builder()
            .inscripcion(inscripcion)
            .monto(req.monto())
            .tipo(req.tipo())
            .periodoDesde(desde)
            .periodoHasta(hasta)
            .fechPago(fecha)
            .metodoPago(req.metodoPago().trim())
            .estado(estado)
            .observaciones(obs.isBlank() ? calculo.detalleRegla() : obs)
        .build();

        return pagoRepository.save(pago);
    }

    @Override
    public Pago update(Long id, PagoUpdateDTO req) {
        Pago existente = findById(id);

        // Un pago que ya no está pendiente solo admite cambiar observaciones
        if (!PENDIENTE.equals(existente.getEstado())) {
            boolean cambiaDatos = existente.getMonto() != req.monto()
                || !existente.getFechPago().equals(req.fechPago())
                || !existente.getMetodoPago().equalsIgnoreCase(req.metodoPago().trim());
            if (cambiaDatos) {
                throw new ConflictException("Un pago " + existente.getEstado()
                + " solo permite modificar las observaciones");
            }
        } else {
            existente.setMonto(req.monto());
            existente.setFechPago(req.fechPago());
            existente.setMetodoPago(req.metodoPago().trim());
        }

        existente.setObservaciones(req.observaciones() != null ? req.observaciones() : "");
        return pagoRepository.save(existente);
    }

    @Override
    public Pago cambiarEstado(Long id, String nuevoEstado) {
        Pago pago = findById(id);
        String destino = normalizarEstado(nuevoEstado);
        String actual = pago.getEstado().toLowerCase();

        if (!TRANSICIONES.getOrDefault(actual, Set.of()).contains(destino)) {
            throw new ConflictException("No se puede pasar de '" + actual + "' a '" + destino + "'");
        }

        if (PAGADO.equals(destino)) {
            pago.setFechPago(LocalDate.now(ZONA));   // la fecha de pago es cuando se cobra
        }

        pago.setEstado(destino);
        return pagoRepository.save(pago);
    }

    @Override
    public void delete(Long id) {
        Pago pago = findById(id);

        // Los pagos cobrados o reembolsados son registros contables: no se borran
        if (PAGADO.equals(pago.getEstado()) || REEMBOLSADO.equals(pago.getEstado())) {
            throw new ConflictException("No se puede eliminar un pago " + pago.getEstado()
            + "; use el estado 'reembolsado' en su lugar");
        }
        if (Boolean.TRUE.equals(asistenciaRepository.hasAsistenciasByPagoId(id))) {
            throw new ConflictException("No se puede eliminar el pago porque tiene asistencias asociadas");
        }
        pagoRepository.delete(pago);
    }

    // ---------------- Búsquedas ----------------

    @Override
    @Transactional(readOnly = true)
    public Pago findById(Long id) {
        return pagoRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Pago> search(PagoFiltro f) {
        return pagoRepository.findAll(buildSpec(f), Sort.by("fechPago").descending());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Pago> search(PagoFiltro f, Pageable pageable) {
        return pagoRepository.findAll(buildSpec(f), pageable);
    }

    private Specification<Pago> buildSpec(PagoFiltro f) {
        if ((f.desde() == null) != (f.hasta() == null)) {
            throw new BusinessRuleException("Debe indicar desde y hasta juntos");
        }
        if (f.desde() != null) validarRango(f.desde(), f.hasta());
        if (f.fecha() != null && f.desde() != null) {
            throw new BusinessRuleException("Use 'fecha' o 'desde+hasta', no ambos");
        }
        if (f.montoMin() != null && f.montoMax() != null && f.montoMin() > f.montoMax()) {
            throw new BusinessRuleException("El monto mínimo no puede ser mayor al máximo");
        }

        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.inscripcionId() != null) {
                p.add(cb.equal(root.get("inscripcion").get("id"), f.inscripcionId()));
            }
            if (f.alumnoId() != null) {
                p.add(cb.equal(root.get("inscripcion").get("alumno").get("id"), f.alumnoId()));
            }
            if (f.estado() != null && !f.estado().isBlank()) {
                p.add(cb.equal(root.get("estado"), f.estado().trim().toLowerCase()));
            }
            if (f.metodoPago() != null && !f.metodoPago().isBlank()) {
                p.add(cb.equal(cb.lower(root.get("metodoPago")), f.metodoPago().trim().toLowerCase()));
            }
            if (f.fecha() != null) {
                p.add(cb.equal(root.get("fechPago"), f.fecha()));
            }
            if (f.desde() != null) {
                p.add(cb.between(root.<LocalDate>get("fechPago"), f.desde(), f.hasta()));
            }
            if (f.montoMin() != null) {
                p.add(cb.greaterThanOrEqualTo(root.<Integer>get("monto"), f.montoMin()));
            }
            if (f.montoMax() != null) {
                p.add(cb.lessThanOrEqualTo(root.<Integer>get("monto"), f.montoMax()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }

    // ---------------- Reportes ----------------

    @Override
    @Transactional(readOnly = true)
    public EstadisticasPagoDTO getEstadisticas() {
        return new EstadisticasPagoDTO(
                pagoRepository.count(),
                pagoRepository.countByEstado(PENDIENTE),
                pagoRepository.countByEstado(PAGADO),
                pagoRepository.countByEstado(CANCELADO),
                pagoRepository.countByEstado(REEMBOLSADO),
                toConteos(pagoRepository.countPagosByEstado()),
                toConteos(pagoRepository.countPagosByMetodoPago()),
                pagoRepository.countPagosByMes().stream()
                        .map(r -> new ConteoMesDTO(((Number) r[0]).intValue(),
                                                   ((Number) r[1]).intValue(),
                                                   ((Number) r[2]).longValue()))
                        .toList(),
                toConteos(pagoRepository.sumPagosByEstado()),
                toConteos(pagoRepository.sumPagosByMetodoPago()),
                pagoRepository.findMaxMonto(),
                pagoRepository.findMinMonto()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenDiarioDTO> getResumenDiario(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return pagoRepository.getResumenDiario(desde, hasta).stream()
            .map(r -> new ResumenDiarioDTO(
                (LocalDate) r[0],
                ((Number) r[1]).longValue(),
                ((Number) r[2]).longValue())
            )
        .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public TotalPagosDTO getTotal(String estado, LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        return new TotalPagosDTO(pagoRepository.sumMontoByEstadoAndFechasBetween(
                normalizarEstado(estado), desde, hasta));
    }

    @Override
    @Transactional(readOnly = true)
    public CalculoMontoPagoDTO calcularMontoSugerido(Long inscripcionId, Long apoderadoId, Integer cantidadClases) {
        int clases = (cantidadClases != null && cantidadClases > 0) ? cantidadClases : 1;

        Inscripcion inscripcion = inscripcionRepository.findById(inscripcionId).orElseThrow(() -> new ResourceNotFoundException("Inscripción no encontrada con ID: " + inscripcionId));

        Apoderado apoderado = resolverApoderado(inscripcion, apoderadoId);
        List<Inscripcion> activas = inscripcionRepository.findInscripcionesActivasByApoderadoId(apoderado.getId());

        // Contar inscripciones activas (cargas) del apoderado
        long totalCargas = activas.stream().map(Inscripcion::getId).distinct().count();
        if (activas.stream().noneMatch(i -> i.getId().equals(inscripcion.getId()))) {
            totalCargas++;
        }

        Long deporteActualId = inscripcion.getGrupo().getCate().getDeporte().getId();
        boolean comparteDeporte = activas.stream()
            .filter(i -> !i.getId().equals(inscripcion.getId()))
        .anyMatch(i -> i.getGrupo().getCate().getDeporte().getId().equals(deporteActualId));

        BigDecimal precioClase = inscripcion.getGrupo().getPrecioPorClase();
        int precioUnitario = precioClase.setScale(0, RoundingMode.HALF_UP).intValue();
        int montoBase = precioClase.multiply(BigDecimal.valueOf(clases))
            .setScale(0, RoundingMode.HALF_UP)
        .intValue();

        // Ajusta estos porcentajes según la política comercial del club
        int descuentoPct = 0;
        String detalle = "Tarifa estándar (1 carga)";

        if (totalCargas >= 2 && comparteDeporte) {
            descuentoPct = 20;
            detalle = "Descuento 20% por " + totalCargas + " cargas en el mismo deporte ("
                    + inscripcion.getGrupo().getCate().getDeporte().getNombre() + ")";
        } else if (totalCargas >= 2) {
            descuentoPct = 10;
            detalle = "Descuento 10% por " + totalCargas + " cargas activas en distintos deportes";
        }

        int montoFinal = BigDecimal.valueOf(montoBase)
            .multiply(BigDecimal.valueOf(100 - descuentoPct))
            .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
        .intValue();

        return new CalculoMontoPagoDTO(
            inscripcion.getId(),
            apoderado.getId(),
            precioUnitario,
            clases,
            montoBase,
            (int) totalCargas,
            comparteDeporte,
            descuentoPct,
            montoFinal,
            detalle
        );
    }

    private List<ConteoDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
            .map(r -> new ConteoDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
        .toList();
    }

    private Apoderado resolverApoderado(Inscripcion inscripcion, Long apoderadoId) {
        var apoderados = inscripcion.getAlumno().getApoderados();
        if (apoderados == null || apoderados.isEmpty()) {
            throw new BusinessRuleException("El alumno no tiene un apoderado asociado para calcular tarifas");
        }
        if (apoderadoId != null) {
            return apoderados.stream()
                    .filter(ap -> ap.getId().equals(apoderadoId))
                    .findFirst()
                    .orElseThrow(() -> new BusinessRuleException("El apoderado indicado no corresponde al alumno de esta inscripción"));
        }
        return apoderados.iterator().next();
    }
}
