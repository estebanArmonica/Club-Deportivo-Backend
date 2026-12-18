package com.clubdeportivo.controllers;

import java.net.URI;
import java.util.List;

import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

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
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.clubdeportivo.dtos.inscripcion.EstadisticasInscripcionDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionCreateDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionFiltro;
import com.clubdeportivo.dtos.inscripcion.InscripcionPatchDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionResponseDTO;
import com.clubdeportivo.dtos.inscripcion.InscripcionUpdateDTO;

import com.clubdeportivo.mappers.inscripcion.InscripcionMapper;

import com.clubdeportivo.models.Inscripcion;

import com.clubdeportivo.services.inscripcion.IInscripcionService;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController 
@RequestMapping("api/v1/inscripciones")
@RequiredArgsConstructor 
@Tag(name = "Inscripciones", description = "Endpoints for inscripciones")
public class InscripcionController {
    private final IInscripcionService inscripcionService;
    private final InscripcionMapper inscripcionMapper;
    
    /**
     * ========================================================================
     * Métodos GET
     * ========================================================================
    */

    /**
     * Realiza busquedas de inscripciones y filtros combinados
     * @param filtro -> filtro combinado y opcional para busquedas
     * @return       -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize(
        "hasRole('ADMIN') or " +
        "(hasRole('ENCARGADO_SUCURSAL') and #filtro.sucursalId() != null and @authz.esEncargadoDeSucursal(#filtro.sucursalId())) or " +
        "(hasRole('PROFESOR_GRUPO') and #filtro.grupoId() != null and @authz.esProfesorDeGrupo(#filtro.grupoId())) or " +
        "(hasRole('APODERADO') and #filtro.alumnoId() != null and @authz.esApoderadoDeAlumno(#filtro.alumnoId()))"
    )
    public ResponseEntity<List<InscripcionResponseDTO>> getAll(InscripcionFiltro filtro) {
        return ResponseEntity.ok(inscripcionMapper.toResponseList(inscripcionService.search(filtro)));
    }

    /**
     * Realiza busqueda de inscripciones con entrega de forma paginada 
     * @param filtro   -> filtros de combinacion para busquedas
     * @param pageable -> paginacion de muestra de resultado final
     * @return         -> devuelve un objeto json
    */
    @GetMapping(params = "page")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<Page<InscripcionResponseDTO>> getPage(
            InscripcionFiltro filtro,
            @PageableDefault(size = 20, sort = "fechInscripcion", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(inscripcionService.search(filtro, pageable).map(inscripcionMapper::toResponse));
    }

    /**
     * Realiza busqueda de una inscripcion por su id 
     * @param id -> identificador de la inscripcion a buscar
     * @return   -> devuelve un objeto json
     */
    @GetMapping("/{id}")
    @PreAuthorize(
        "hasRole('ADMIN') or " +
        "@authz.esEncargadoDeInscripcion(#id) or " +
        "@authz.esApoderadoDeInscripcion(#id)"
    )
    public ResponseEntity<InscripcionResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(inscripcionMapper.toResponse(inscripcionService.findById(id)));
    }

    /**
     * ========================================================================
     * Método POST
     * ========================================================================
    */

    /**
     * Creamos una nueva inscripcion 
     * @param request -> datos obligatorios para crear la inscripcion
     * @return        -> devuelve un objeto json
    */
    @PostMapping
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('APODERADO') and @authz.esApoderadoDeAlumno(#request.alumnoId()))"
    )
    public ResponseEntity<InscripcionResponseDTO> create(@Valid @RequestBody InscripcionCreateDTO request, boolean esAdmin) {
        Inscripcion created = inscripcionService.create(request, esAdmin);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(inscripcionMapper.toResponse(created));
    }

    /**
     * ========================================================================
     * Método PUT
     * ========================================================================
    */

    /**
     * Actualizamos una inscripcion existente 
     * @param id      -> indentificador de la inscripcion a buscar
     * @param request -> datos opcionales a modificar
     * @return        -> devuelve un objeto json
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esEncargadoDeInscripcion(#id)")
    public ResponseEntity<InscripcionResponseDTO> update(@PathVariable Long id, @Valid @RequestBody InscripcionUpdateDTO request) {
        return ResponseEntity.ok(inscripcionMapper.toResponse(inscripcionService.update(id, request)));
    }

    /**
     * Actualiza el estado de la inscripcion
     * @param id      -> identificador de la inscripcion a modificar
     * @param request -> dato de estado de la inscripcion
     * @return        -> devuelve un objeto json
    */
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esEncargadoDeInscripcion(#id)")
    public ResponseEntity<InscripcionResponseDTO> patch(@PathVariable Long id, @Valid @RequestBody InscripcionPatchDTO request) {
        return ResponseEntity.ok(inscripcionMapper.toResponse(inscripcionService.cambiarEstado(id, request.estado())));
    }

    /**
     * ========================================================================
     * Método DELETE
     * ========================================================================
    */

    /**
     * Eliminamos una inscripcion por su id
     * @param id -> identificador a buscar
     * @return   -> devuelve un objeto json
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        inscripcionService.deletePhysical(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ========================================================================
     * Métodos GET de estadistica
     * ========================================================================
    */

    /**
     * Realiza un reporte de inscripciones activas, desactivadas, copadas etc.
     * @return
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasInscripcionDTO> getEstadisticas() {
        return ResponseEntity.ok(inscripcionService.getEstadisticas());
    }
}
