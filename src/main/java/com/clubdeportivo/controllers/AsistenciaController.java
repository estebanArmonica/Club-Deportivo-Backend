package com.clubdeportivo.controllers;

import com.clubdeportivo.dtos.asistencia.AsistenciaCreateDTO;
import com.clubdeportivo.dtos.asistencia.AsistenciaFiltro;
import com.clubdeportivo.dtos.asistencia.AsistenciaPatchDTO;
import com.clubdeportivo.dtos.asistencia.AsistenciaResponseDTO;
import com.clubdeportivo.dtos.asistencia.AsistenciaUpdateDTO;
import com.clubdeportivo.dtos.asistencia.EstadisticasAsistenciaDTO;
import com.clubdeportivo.mappers.asistencia.AsistenciaMapper;
import com.clubdeportivo.models.Asistencia;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.clubdeportivo.services.asistencia.IAsistenciaService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController 
@RequestMapping("api/v1/asistencia")
@RequiredArgsConstructor 
@Tag(name = "Asistencias", description = "Endpoints for Asistencias")
public class AsistenciaController {
    private final IAsistenciaService asistenciaService;
    private final AsistenciaMapper asistenciaMapper;

    /**
     * ========================================================
     *  Métodos GET
     * ========================================================
    */

    /**
     * Buscamos todas las asistencias o de forma especifica
     * @param claseId  -> buscamos por el clase 
     * @param grupoId  -> buscamos por le grupo
     * @param pagoId   -> buscamos por pagos pendientes o pagados
     * @param alumnoId -> buscamos por el alumno
     * @param asistio  -> buscamos por asistencias
     * @param fecha    -> buscamos por fecha 
     * @param desde    -> fecha de inicio
     * @param hasta    -> fecha de termino
     * @return         -> devuelve un objeto json 
    */
    @GetMapping
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and #grupoId != null and @authz.esProfesorDeGrupo(#grupoId)) or " +
        "(hasRole('PROFESOR_GRUPO') and #claseId != null and @authz.esProfesorDeClase(#claseId)) or " +
        "(hasAnyRole('ALUMNO', 'APODERADO') and #alumnoId != null and @authz.puedeVerAlumno(#alumnoId))"
    )
    public ResponseEntity<List<AsistenciaResponseDTO>> getAll(
        @RequestParam(required = false) Long claseId,
        @RequestParam(required = false) Long grupoId,
        @RequestParam(required = false) Long pagoId,
        @RequestParam(required = false) Long alumnoId,
        @RequestParam(required = false) Boolean asistio,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta
    ) {
        var filtro = new AsistenciaFiltro(claseId, grupoId, pagoId, alumnoId, asistio, fecha, desde, hasta);
        return ResponseEntity.ok(asistenciaMapper.toResponseList(asistenciaService.search(filtro)));
    }

    /**
     * buscamos a todas las asistencias de forma paginada
     * @param pageable -> configuracion de paginacion
     * @return         -> devuelve un objeto json
    */
    @GetMapping(params = "page")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<Page<AsistenciaResponseDTO>> getPage(
            @PageableDefault(size = 20, sort = "fechRegistro", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(asistenciaService.findAll(pageable).map(asistenciaMapper::toResponse));
    }

    /**
     * buscamos por le ID de la asistencia 
     * @param id -> identificador a buscar
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or @authz.esProfesorDeAsistencia(#id)")
    public ResponseEntity<AsistenciaResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(asistenciaMapper.toResponse(asistenciaService.findById(id)));
    }

    /**
     * =========================================================
     * Método POST
     * =========================================================
    */
    
    /**
     * creamos una asistencia para un alumno
     * @param request -> asistencia para el alumno "presente o ausente"
     * @return        -> devuelve un objeto json
    */
    @PostMapping
    @PreAuthorize(
        "hasRole('ADMIN') or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeClase(#request.claseId()))"
    )
    public ResponseEntity<AsistenciaResponseDTO> create(@Valid @RequestBody AsistenciaCreateDTO request) {
        Asistencia created = asistenciaService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(asistenciaMapper.toResponse(created));
    }

    /**
     * ======================================================================
     * Métodos PUT/PATCH
     * ====================================================================== 
    */

    /**
     * Actualiza una asistencia de un alumno
     * @param id      -> identificador a buscar de la asistencia
     * @param request -> presente o ausente para la asistencia 
     * @return        -> devuelve un objeto json
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esProfesorDeAsistencia(#id)")
    public ResponseEntity<AsistenciaResponseDTO> update(@PathVariable Long id, @Valid @RequestBody AsistenciaUpdateDTO request) {
        return ResponseEntity.ok(asistenciaMapper.toResponse(asistenciaService.update(id, request)));
    }

    /**
     * realizamo lo mismo que put
    */
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esProfesorDeAsistencia(#id)")
    public ResponseEntity<AsistenciaResponseDTO> patch(@PathVariable Long id, @Valid @RequestBody AsistenciaPatchDTO request) {
        return ResponseEntity.ok(asistenciaMapper.toResponse(asistenciaService.marcarAsistencia(id, request.asistio())));
    }

    /**
     * =========================================================================
     * Método DELETE
     * =========================================================================
    */

    /**
     * Elimina una asistencia
     * @param id -> id de la asistencia a buscar y borrar
     * @return   -> devuelve un objeto json eliminado
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esProfesorDeAsistencia(#id)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        asistenciaService.deletePhysical(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * =========================================================================
     * Método GET de estadistica
     * =========================================================================
    */

    /**
     * registra y devuelve de forma estadistca las asistencia
     * @return -> devuelve un objeto json
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<EstadisticasAsistenciaDTO> getEstadisticas() {
        return ResponseEntity.ok(asistenciaService.getEstadisticas());
    }
}
