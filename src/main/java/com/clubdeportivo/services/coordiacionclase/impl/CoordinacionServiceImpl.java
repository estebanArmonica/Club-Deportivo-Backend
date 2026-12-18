package com.clubdeportivo.services.coordiacionclase.impl;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.coordinacionclase.CoordinacionCreateDTO;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionFiltro;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionResponderDTO;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionResponseDTO;
import com.clubdeportivo.enums.coordinacion.EstadoCoordinacion;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Alumno;
import com.clubdeportivo.models.CoordinacionClase;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IAlumnoRepository;
import com.clubdeportivo.repositories.ICoordinacionClaseRepository;
import com.clubdeportivo.repositories.IEncargadoSucursalRepository;
import com.clubdeportivo.repositories.IGrupoRepository;
import com.clubdeportivo.repositories.IInscripcionRepository;
import com.clubdeportivo.repositories.IProfesorGrupoRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.services.coordiacionclase.ICoordinacionService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class CoordinacionServiceImpl implements ICoordinacionService {
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private final ICoordinacionClaseRepository coordinacionRepository;
    private final IEncargadoSucursalRepository encargadoRepository;
    private final IProfesorGrupoRepository profesorGrupoRepository;
    private final IGrupoRepository grupoRepository;
    private final IAlumnoRepository alumnoRepository;
    private final IUsuarioRepository usuarioRepository;
    private final IInscripcionRepository inscripcionRepository;

    @Override
    public CoordinacionResponseDTO crear(CoordinacionCreateDTO req) {
        Usuario profesor = obtenerUsuarioAutenticado();
        Grupo grupo = grupoRepository.findById(req.grupoId())
            .orElseThrow(() -> new ResourceNotFoundException("Grupo no encontrado con ID: " + req.grupoId()));
        if (!Boolean.TRUE.equals(grupo.getActivo())) {
            throw new BusinessRuleException("No se puede coordinar sobre un grupo inactivo");
        }

        Alumno alumno = null;
        if (req.alumnoId() != null) {
            alumno = alumnoRepository.findById(req.alumnoId()).orElseThrow(() -> new ResourceNotFoundException("Alumno no encontrado con ID: " + req.alumnoId()));

            boolean inscrito = inscripcionRepository.existsByAlumnoIdAndGrupoIdAndEstadoIn(
                alumno.getId(),
                grupo.getId(),
                List.of("activa", "suspendida", "inactiva", "finalizada")
            );
            if (!inscrito) {
                throw new BusinessRuleException("El alumno indicado no registra inscripción en el grupo seleccionado");
            }
        }

        CoordinacionClase entidad = CoordinacionClase.builder()
            .grupo(grupo).alumno(alumno).profesor(profesor)
            .tipo(req.tipo())
            .asunto(req.asunto().trim())
            .mensaje(req.mensaje().trim())
            .estado(EstadoCoordinacion.PENDIENTE)
            .fechCreacion(LocalDateTime.now(ZONA))
        .build();

        return toResponse(coordinacionRepository.save(entidad));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CoordinacionResponseDTO> listar(CoordinacionFiltro f, Pageable pageable) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName().toLowerCase();

        Specification<CoordinacionClase> alcance;
        if (tieneRol(auth.getAuthorities(), "ROLE_ENCARGADO_SUCURSAL")) {
            List<Long> ids = encargadoRepository.findSucursalIdsActivasByEmail(email);
            if (ids.isEmpty()) return Page.empty(pageable);
            alcance = (r, q, cb) -> r.get("grupo").get("sucursal").get("id").in(ids);
        } else if (tieneRol(auth.getAuthorities(), "ROLE_PROFESOR_GRUPO")) {
            List<Long> ids = profesorGrupoRepository.findGrupoIdsActivosByEmail(email);
            if (ids.isEmpty()) return Page.empty(pageable);
            alcance = (r, q, cb) -> r.get("grupo").get("id").in(ids);
        } else {
            throw new AccessDeniedException("Su rol no tiene acceso a las coordinaciones");
        }

        // restringimos los filtros para el cliente
        Specification<CoordinacionClase> filtros = (r, q, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.sucursalId() != null) p.add(cb.equal(r.get("grupo").get("sucursal").get("id"), f.sucursalId()));
            if (f.grupoId() != null)    p.add(cb.equal(r.get("grupo").get("id"), f.grupoId()));
            if (f.estado() != null)     p.add(cb.equal(r.get("estado"), f.estado()));
            if (f.tipo() != null)       p.add(cb.equal(r.get("tipo"), f.tipo()));
            return cb.and(p.toArray(new Predicate[0]));
        };

        return coordinacionRepository.findAll(alcance.and(filtros), pageable).map(this::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public CoordinacionResponseDTO obtenerPorId(Long id) {
        return toResponse(coordinacionRepository.findConRelaciones(id)
            .orElseThrow(() -> new ResourceNotFoundException("Coordinación no encontrada con ID: " + id)));
    }

    @Override
    public CoordinacionResponseDTO responder(Long id, CoordinacionResponderDTO req) {
        Usuario encargado = obtenerUsuarioAutenticado();
        CoordinacionClase c = coordinacionRepository.findConRelaciones(id)
            .orElseThrow(() -> new ResourceNotFoundException("Coordinación no encontrada con ID: " + id));

        if (req.estado() == EstadoCoordinacion.PENDIENTE) {
            throw new BusinessRuleException("La respuesta debe dejar la coordinación en APROBADO, OBSERVADO o RESUELTO");
        }
        if (c.getEstado() != EstadoCoordinacion.PENDIENTE) {
            throw new ConflictException("Esta coordinación ya fue respondida (" + c.getEstado() + ")");
        }

        c.setEncargado(encargado);
        c.setRespuestaEncargado(req.respuestaEncargado().trim());
        c.setEstado(req.estado());
        c.setFechRespuesta(LocalDateTime.now(ZONA));
        return toResponse(coordinacionRepository.save(c));
    }
    
    private Usuario obtenerUsuarioAutenticado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            throw new BusinessRuleException("No se pudo identificar al usuario autenticado");
        }
        return usuarioRepository.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));
    }

    private boolean tieneRol(Collection<? extends GrantedAuthority> authorities, String rol) {
        return authorities.stream().anyMatch(a -> rol.equals(a.getAuthority()));
    }

    private CoordinacionResponseDTO toResponse(CoordinacionClase c) {
        Grupo g = c.getGrupo();
        Alumno a = c.getAlumno();
        Usuario p = c.getProfesor();
        Usuario e = c.getEncargado();

        String nombreAlumno = null;
        if (a != null && a.getUsuario() != null) {
            nombreAlumno = (a.getUsuario().getNombre() + " " + a.getUsuario().getApellido()).trim();
        }

        String nombreEncargado = (e != null)
            ? (e.getNombre() + " " + e.getApellido()).trim()
        : null;

        return new CoordinacionResponseDTO(
            c.getId(),
            g != null ? g.getId() : null,
            g != null ? g.getNombre() : null,
            (g != null && g.getSucursal() != null) ? g.getSucursal().getId() : null,
            (g != null && g.getSucursal() != null) ? g.getSucursal().getNombre() : null,
            a != null ? a.getId() : null,
            nombreAlumno,
            p != null ? p.getId() : null,
            p != null ? (p.getNombre() + " " + p.getApellido()).trim() : null,
            e != null ? e.getId() : null,
            nombreEncargado,
            c.getTipo(),
            c.getAsunto(),
            c.getMensaje(),
            c.getRespuestaEncargado(),
            c.getEstado(),
            c.getFechCreacion(),
            c.getFechRespuesta()
        );
    }
}
