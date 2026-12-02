package com.clubdeportivo.controllers;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import com.clubdeportivo.dtos.alumno.AlumnoAsistenciasDTO;
import com.clubdeportivo.dtos.alumno.AlumnoRequestDTO;
import com.clubdeportivo.dtos.alumno.AlumnoResponseDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.mappers.alumno.AlumnoMapper;
import com.clubdeportivo.models.Alumno;
import com.clubdeportivo.services.alumno.IAlumnoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController 
@RequestMapping ("/api/v1/alumnos")
@RequiredArgsConstructor 
@Tag (name = "Alumnos", description = "Gestión de alumnos del club")
public class AlumnoController {

    private final IAlumnoService alumnoService;
    private final AlumnoMapper alumnoMapper;

    // ============================================================
    // GET
    // ============================================================

    /**
     * Lista de forma general a todos los alumnos registrados y a la vez
     * no da la opción de generar una busqueda especifica
     * @param activo           -> buscamos alumnos activos o inactivos
     * @param nombre           -> buscamos por el nombre del alumno
     * @param apellido         -> buscamos por su apellido
     * @param apoderadoId      -> buscamos un alumno por el apoderado asigando
     * @param grupoId          -> buscamos un alumno por su grupo
     * @param edadMin          -> buscamos alumnos por edad minima
     * @param edadMax          -> buscamos alumnos por edad maxima
     * @param inscripcionDesde -> buscamos inscripciones de inicio
     * @param inscripcionHasta -> buscamos inscripciones de termino
     * @return                 -> devuelve un listado de busquedas o general list
    */
    @GetMapping 
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and #grupoId != null and @authz.esProfesorDeGrupo(#grupoId)) or " +
        "(hasRole('APODERADO') and #apoderadoId != null and @authz.esApoderado(#apoderadoId))"
    )
    public ResponseEntity<List<AlumnoResponseDTO>> getAll(
            @RequestParam (required = false) Boolean activo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) Long apoderadoId,
            @RequestParam(required = false) Long grupoId,
            @RequestParam(required = false) Integer edadMin,
            @RequestParam(required = false) Integer edadMax,
            @RequestParam(required = false) @DateTimeFormat (iso = DateTimeFormat.ISO.DATE) LocalDate inscripcionDesde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inscripcionHasta) {

        // Los rangos deben venir completos
        if ((edadMin == null) != (edadMax == null)) {
            throw new BusinessRuleException("Debe indicar edadMin y edadMax juntos");
        }
        if ((inscripcionDesde == null) != (inscripcionHasta == null)) {
            throw new BusinessRuleException("Debe indicar inscripcionDesde e inscripcionHasta juntos");
        }

        List<Alumno> alumnos;
        if (apoderadoId != null) {
            alumnos = alumnoService.findByApoderado(apoderadoId);
        } else if (grupoId != null) {
            alumnos = alumnoService.findAlumnosActivosByGrupo(grupoId);
        } else if (nombre != null || apellido != null) {
            alumnos = alumnoService.searchByNombreOrApellido(nombre, apellido);
        } else if (edadMin != null) {
            alumnos = alumnoService.findByRangoEdad(edadMin, edadMax);
        } else if (inscripcionDesde != null) {
            alumnos = alumnoService.findByFechInscripcionBetween(inscripcionDesde, inscripcionHasta);
        } else if (activo != null) {
            alumnos = activo ? alumnoService.findActivos() : alumnoService.findInactivos();
        } else {
            alumnos = alumnoService.findAllWithApoderados();
        }

        return ResponseEntity.ok(alumnoMapper.toResponseList(alumnos));
    }

    /**
     * Devuele un listado completo de todos los alumnos registrados de forma 
     * paginada si es que este se envia junto con REST 
     * @param pageable -> forma paginada
     * @return         -> devuelve una lista paginada de maximo 10/menos/max
    */
    @GetMapping(params = "page")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<Page<AlumnoResponseDTO>> getPage(
            @PageableDefault (size = 10, sort = "nombre") Pageable pageable) {
        return ResponseEntity.ok(alumnoService.findAll(pageable).map(alumnoMapper::toResponse));
    }

    /**
     * buscamos a un alumnos especifico por su identificador 
     * @param id -> identificador a buscar
     * @return   -> devuelve un alumno buscado por su ID
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or @authz.puedeVerAlumno(#id)")
    public ResponseEntity<AlumnoResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(alumnoMapper.toResponse(alumnoService.findByIdWithApoderados(id)));
    }

    /**
     * buscamos a un alumno por su rut
     * @param rut -> rut del alumno
     * @return    -> devuelve a un alumno especifico por su rut
    */
    @GetMapping("/rut/{rut}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<AlumnoResponseDTO> getByRut(@PathVariable String rut) {
        return ResponseEntity.ok(alumnoMapper.toResponse(alumnoService.findByRut(rut)));
    }

    // ============================================================
    // POST
    // ============================================================

    /**
     * registramos a un alumno nuevo en el sistema
     * @param request -> datos para registar a un alumno
     * @return        -> devuelve una lista completa del nuevo alumno registrado
    */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<AlumnoResponseDTO> create(@Valid @RequestBody AlumnoRequestDTO request) {
        Alumno created = alumnoService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(alumnoMapper.toResponse(created));
    }

    // ============================================================
    // PUT
    // ============================================================

    /**
     * actualiza los datos de un alumno buscando por su ID
     * @param id      -> identificador del alumno
     * @param request -> datos necesarios y opcionales que se pueden actualizar
     * @return        -> devuelve al alumno con datos actualizados
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<AlumnoResponseDTO> update(@PathVariable Long id, @Valid @RequestBody AlumnoRequestDTO request) {
        return ResponseEntity.ok(alumnoMapper.toResponse(alumnoService.update(id, request)));
    }

    // ============================================================
    // DELETE (borrado lógico)
    // ============================================================

    /**
     * borramos a un alumno del sistema (pero queda guardado en la base de datos)
     * Self delete
     * @param id -> identificador del alumno a buscar y eliminar
     * @return   -> devuelve un objeto dle alumno borrado
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        alumnoService.deleteLogical(id);
        return ResponseEntity.noContent().build();
    }

    // ============================================================
    // ESTADÍSTICAS
    // ============================================================

    /**
     * genera una estadisticas de conteo de alumnos activos 
     * @return -> devuelve el conteo de alumnos que son con activos
    */
    @GetMapping("/estadisticas/activos")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<Map<String, Long>> countActivos() {
        return ResponseEntity.ok(Map.of("activos", alumnoService.countAlumnosActivos()));
    }

    /**
     * genera un repotte de los alumnos con más asistencias
     * @return -> devuevle el conteo de alumnos con más asistencias
    */
    @GetMapping("/estadisticas/top-asistencias")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<List<AlumnoAsistenciasDTO>> topAsistencias() {
        return ResponseEntity.ok(alumnoService.findAlumnosConMasAsistencias());
    }
}