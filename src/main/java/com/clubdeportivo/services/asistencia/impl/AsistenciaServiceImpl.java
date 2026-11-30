package com.clubdeportivo.services.asistencia.impl;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.asistencia.AsistenciaCreateDTO;
import com.clubdeportivo.dtos.asistencia.AsistenciaFiltro;
import com.clubdeportivo.dtos.asistencia.AsistenciaUpdateDTO;
import com.clubdeportivo.dtos.asistencia.ConteoAsistenciaDTO;
import com.clubdeportivo.dtos.common.ConteoMesDTO;
import com.clubdeportivo.dtos.asistencia.EstadisticasAsistenciaDTO;
import com.clubdeportivo.dtos.asistencia.PorcentajeAsistenciaDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Asistencia;
import com.clubdeportivo.models.Clase;
import com.clubdeportivo.models.Pago;
import com.clubdeportivo.repositories.IAsistenciaRepository;
import com.clubdeportivo.repositories.IClaseRepository;
import com.clubdeportivo.repositories.IPagoRepository;
import com.clubdeportivo.services.asistencia.IAsistenciaService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class AsistenciaServiceImpl implements IAsistenciaService {
    
    // zona horaria
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");  
    
    private final IAsistenciaRepository asistenciaRepository;
    private final IClaseRepository claseRepository;
    private final IPagoRepository pagoRepository;

    // -------------------- Helpers de forma privada --------------------------------

    /**
     * Método el cual nos permite observar la hora de llegada del alumno
     * @param llegada     -> la hora que llego el alumno
     * @param inicioClase -> la hora de inicio de la clase
     * @return -> devuelve hora de llegada temprano, atraso
    */
    private String generarObservacion(LocalTime llegada, LocalTime inicioClase) {
        if (inicioClase == null) {
            throw new BusinessRuleException("La clase no tiene hora de inicio definida");
        }
        long retraso = Duration.between(inicioClase, llegada).toMinutes();
        if (retraso <= 0)  return "Llegó puntual";
        if (retraso <= 15) return "Llegó con " + retraso + " minutos de retraso (dentro de tolerancia)";
        if (retraso <= 30) return "Llegó con " + retraso + " minutos de retraso (retraso significativo)";
        if (retraso <= 60) return "Llegó con " + retraso + " minutos de retraso (muy tarde)";
        return "Llegó con " + retraso + " minutos de retraso (extremadamente tarde - considerar ausente)";
    }

    /**
     * Método que nos permite observar si asistio el alumno, la hora de llegada y atraso
     * @param a             -> la asistencia del alumno
     * @param clase         -> la clase a la cual llega
     * @param asistio       -> si asistio o no el alumno
     * @param hora          -> la hora de llegada
     * @param observaciones -> observaciones concretas.
    */
    private void aplicarAsistencia(Asistencia a, Clase clase, boolean asistio, LocalTime hora, String observaciones) {
        boolean hayObs = observaciones != null && !observaciones.isBlank();
        a.setAsistio(asistio);

        if (asistio) {
            LocalTime llegada = hora != null ? hora : LocalTime.now(ZONA);
            a.setHoraLlegada(llegada);
            a.setObservaciones(hayObs ? observaciones : generarObservacion(llegada, clase.getHoraInicio()));
        } else {
            if (hora != null) {
                throw new BusinessRuleException("Un alumno ausente no puede tener hora de llegada");
            }
            a.setHoraLlegada(null);
            a.setObservaciones(hayObs ? observaciones : "Alumno ausente");
        }
    }

    // ----------------------- CRUD --------------------------------------------

    @Override
    public Asistencia create(AsistenciaCreateDTO req) {
        Clase clase = claseRepository.findById(req.claseId())
        .orElseThrow(() -> new ResourceNotFoundException("Clase no encontrada con ID: " + req.claseId()));
        
        if (!Boolean.TRUE.equals(clase.getActivo())) {
            throw new BusinessRuleException("No se puede registrar asistencia en una clase inactiva");
        }
        
        Pago pago = pagoRepository.findById(req.pagoId())
        .orElseThrow(() -> new ResourceNotFoundException("Pago no encontrado con ID: " + req.pagoId()));

        
        if (asistenciaRepository.existsByClaseIdAndPagoId(req.claseId(), req.pagoId())) {
            throw new ConflictException("Ya existe una asistencia para esta clase y pago");
        }

        Asistencia asistencia = Asistencia.builder()
            .clase(clase)
            .pago(pago)
            .fechRegistro(req.fechRegistro() != null ? req.fechRegistro() : LocalDate.now(ZONA))
        .build();

        aplicarAsistencia(asistencia, clase, req.asistio(), req.horaLlegada(), req.observaciones());
        return asistenciaRepository.save(asistencia);
    }

    @Override
    public Asistencia update(Long id, AsistenciaUpdateDTO req) {
        Asistencia existente = findById(id);

        LocalTime hora = req.horaLlegada() != null ? req.horaLlegada() : existente.getHoraLlegada();
        if (!req.asistio()) hora = req.horaLlegada();   // ausente: solo falla si el cliente manda hora

        aplicarAsistencia(existente, existente.getClase(), req.asistio(), hora, req.observaciones());
        existente.setFechRegistro(req.fechRegistro());
        return asistenciaRepository.save(existente);
    }

    @Override
    public Asistencia marcarAsistencia(Long id, boolean asistio) {
        Asistencia a = findById(id);
        LocalTime hora = asistio ? a.getHoraLlegada() : null;   // conserva hora previa o usa la actual
        aplicarAsistencia(a, a.getClase(), asistio, hora, null);
        return asistenciaRepository.save(a);
    }

    @Override
    public void deletePhysical(Long id) {
        if (!asistenciaRepository.existsById(id)) {
            throw new ResourceNotFoundException("Asistencia no encontrada con ID: " + id);
        }
        asistenciaRepository.deleteById(id);
    }

    // --------------------------------- Busquedas ----------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public Asistencia findById(Long id) {
        return asistenciaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Asistencia no encontrada con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Asistencia> findAll() {
        return asistenciaRepository.findAllByOrderByFechRegistroDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Asistencia> findAll(Pageable pageable) {
        return asistenciaRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Asistencia> search(AsistenciaFiltro f) {
        if ((f.desde() == null) != (f.hasta() == null)) {
            throw new BusinessRuleException("Debe indicar desde y hasta juntos");
        }
        long alcances = Stream.of(f.claseId(), f.grupoId(), f.pagoId(), f.alumnoId(), f.fecha())
        .filter(Objects::nonNull).count() + (f.desde() != null ? 1 : 0);
        
        if (alcances > 1) {
            throw new BusinessRuleException("Use solo un filtro a la vez (claseId, grupoId, pagoId, alumnoId, fecha o desde+hasta)");
        }

        Boolean as = f.asistio();

        if (f.claseId() != null) {
            return as == null ? asistenciaRepository.findByClaseIdOrderByFechaDesc(f.claseId())
                              : asistenciaRepository.findByClaseIdAndAsistio(f.claseId(), as);
        }
        if (f.grupoId() != null) {
            return as == null ? asistenciaRepository.findByGrupoIdOrderByFechaDesc(f.grupoId())
                              : asistenciaRepository.findByGrupoIdAndAsistio(f.grupoId(), as);
        }
        if (f.pagoId() != null) {
            return as == null ? asistenciaRepository.findByPagoId(f.pagoId())
                              : asistenciaRepository.findByPagoIdAndAsistio(f.pagoId(), as);
        }
        if (f.alumnoId() != null) {
            return as == null ? asistenciaRepository.findByAlumnoId(f.alumnoId())
                              : asistenciaRepository.findByAlumnoIdAndAsistio(f.alumnoId(), as);
        }

        // Filtros por fecha (o sin filtro): "asistio" se aplica en memoria
        List<Asistencia> base;
        if (f.fecha() != null) {
            base = asistenciaRepository.findByFechRegistro(f.fecha());
        } else if (f.desde() != null) {
            if (f.desde().isAfter(f.hasta())) {
                throw new BusinessRuleException("'desde' no puede ser posterior a 'hasta'");
            }
            base = asistenciaRepository.findByFechRegistroBetween(f.desde(), f.hasta());
        } else {
            base = findAll();
        }
        return as == null ? base : base.stream().filter(a -> as.equals(a.getAsistio())).toList();
    }

    // ------------------------------------- Estadistica ------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public EstadisticasAsistenciaDTO getEstadisticas() {
        return new EstadisticasAsistenciaDTO(
                asistenciaRepository.countTotalAsistencias(),
                asistenciaRepository.countAsistenciasPresentes(),
                asistenciaRepository.countAsistenciasAusentes(),
                toConteos(asistenciaRepository.countAsistenciasByClase()),
                toConteos(asistenciaRepository.countAsistenciasByGrupo()),
                asistenciaRepository.countAsistenciasByMes().stream()
                        .map(r -> new ConteoMesDTO(((Number) r[0]).intValue(),
                                                   ((Number) r[1]).intValue(),
                                                   ((Number) r[2]).longValue()))
                        .toList(),
                toPorcentajes(asistenciaRepository.calcularPorcentajeAsistenciaByClase()),
                toPorcentajes(asistenciaRepository.calcularPorcentajeAsistenciaByGrupo())
        );
    }

    private List<ConteoAsistenciaDTO> toConteos(List<Object[]> filas) {
        return filas.stream()
                .map(r -> new ConteoAsistenciaDTO(String.valueOf(r[0]), ((Number) r[1]).longValue()))
                .toList();
    }

    private List<PorcentajeAsistenciaDTO> toPorcentajes(List<Object[]> filas) {
        return filas.stream()
                .map(r -> new PorcentajeAsistenciaDTO(String.valueOf(r[0]),
                                                      ((Number) r[1]).longValue(),
                                                      ((Number) r[2]).longValue(),
                                                      ((Number) r[3]).doubleValue()))
                .toList();
    }
}
