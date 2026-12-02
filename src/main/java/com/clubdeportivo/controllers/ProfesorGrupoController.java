package com.clubdeportivo.controllers;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.clubdeportivo.dtos.profesorgrupo.EstadisticasProfesorGrupoDTO;
import com.clubdeportivo.dtos.profesorgrupo.GrupoResumenProfesorDTO;
import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoCreateDTO;
import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoFiltro;
import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoPatchDTO;
import com.clubdeportivo.dtos.profesorgrupo.ProfesorGrupoResponseDTO;
import com.clubdeportivo.mappers.profesorgrupo.ProfesorGrupoMapper;
import com.clubdeportivo.models.ProfesorGrupo;
import com.clubdeportivo.services.profesorgrupo.IProfesorGrupoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController 
@RequestMapping("api/v1/profesor-grupos")
@RequiredArgsConstructor 
@Tag(name = "ProfesorGrupo", description = "Endpoints for Profesor Grupos")
public class ProfesorGrupoController {
    private final IProfesorGrupoService profesorGrupoService;
    private final ProfesorGrupoMapper profesorGrupoMapper;

    private ProfesorGrupo.ProfesorGrupoId id(Long profesorId, Long grupoId) {
        return new ProfesorGrupo.ProfesorGrupoId(profesorId, grupoId);
    }

    /**
     * ==============================================================================
     * Métodos GET
     * ==============================================================================
    */

    /**
     * Realiza una busqueda general con filtros combinados
     * @param filtro -> filtros opcionales combinados
     * @return       -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<List<ProfesorGrupoResponseDTO>> getAll(ProfesorGrupoFiltro filtro) {
        return ResponseEntity.ok(profesorGrupoMapper.toResponseList(profesorGrupoService.search(filtro)));
    }

    /**
     * Realiza una busqueda por profesor y grupo
     * @param profesorId -> identificador del profesor
     * @param grupoId    -> indentificador del grupo
     * @return           -> devuelve un objeto json
    */
    @GetMapping("/{profesorId}/{grupoId}")
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeGrupo(#grupoId))"
    )
    public ResponseEntity<ProfesorGrupoResponseDTO> getById(@PathVariable Long profesorId, @PathVariable Long grupoId) {
        return ResponseEntity.ok(profesorGrupoMapper.toResponse(profesorGrupoService.findById(id(profesorId, grupoId))));
    }

    /** Resumen de los grupos activos de un profesor, con inscritos y capacidad. */
    @GetMapping("/resumen")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<List<GrupoResumenProfesorDTO>> getResumen(@RequestParam Long profesorId) {
        return ResponseEntity.ok(profesorGrupoService.getResumenByProfesor(profesorId));
    }

    /**
     * ==============================================================================
     * Método POST
     * ==============================================================================
    */

    /**
     * Crea un nuevo usuario de profesor 
     * @param request -> datos necesarios para crear al profesor
     * @return        -> devuelve un objeto json
    */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<ProfesorGrupoResponseDTO> create(@Valid @RequestBody ProfesorGrupoCreateDTO request) {
        ProfesorGrupo created = profesorGrupoService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{profesorId}/{grupoId}")
            .buildAndExpand(request.profesorId(), request.grupoId())
        .toUri();

        return ResponseEntity.created(location).body(profesorGrupoMapper.toResponse(created));
    }

    /**
     * ==============================================================================
     * Método PATCH
     * ==============================================================================
    */

    /**
     * Busca profesores y grupos con estado activo 
     * @param profesorId -> identificador del profesor
     * @param grupoId    -> indentificador del gruopo
     * @param request    -> dato de estado "activo o no activo"
     * @return           -> devuelve el estado
    */
    @PatchMapping("/{profesorId}/{grupoId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<ProfesorGrupoResponseDTO> patch(@PathVariable Long profesorId, @PathVariable Long grupoId, @Valid @RequestBody ProfesorGrupoPatchDTO request) {
        return ResponseEntity.ok(profesorGrupoMapper.toResponse(profesorGrupoService.cambiarActivo(id(profesorId, grupoId), request.activo())));
    }

    /**
     * ==============================================================================
     * Método DELETE
     * ==============================================================================
    */

    /**
     * Elimina un profesor y grupo 
     * @param profesorId -> id del profe a eliminar 
     * @param grupoId    -> grupo a desactivar
     * @return           -> devuelve un objeto json
    */
    @DeleteMapping("/{profesorId}/{grupoId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long profesorId, @PathVariable Long grupoId) {
        profesorGrupoService.deleteLogical(id(profesorId, grupoId));
        return ResponseEntity.noContent().build();
    }

    /**
     * ==============================================================================
     * Método GET de estadistica
     * ==============================================================================
    */

    /**
     * genera un reporte de estados activos de profesores
     * @return
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasProfesorGrupoDTO> getEstadisticas() {
        return ResponseEntity.ok(profesorGrupoService.getEstadisticas());
    }
}
