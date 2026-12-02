package com.clubdeportivo.controllers;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.clubdeportivo.dtos.grupo.CuposGrupoDTO;
import com.clubdeportivo.dtos.grupo.EstadisticasGrupoDTO;
import com.clubdeportivo.dtos.grupo.GrupoFiltro;
import com.clubdeportivo.dtos.grupo.GrupoOpcionDTO;
import com.clubdeportivo.dtos.grupo.GrupoRequestDTO;
import com.clubdeportivo.dtos.grupo.GrupoResponseDTO;
import com.clubdeportivo.mappers.grupo.GrupoMapper;
import com.clubdeportivo.models.Grupo;
import com.clubdeportivo.services.grupo.IGrupoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController
@RequestMapping("api/v1/grupos")
@RequiredArgsConstructor 
@Tag(name = "Grupos", description = "Endpoints for grupo")
public class GrupoController {
    private final IGrupoService grupoService;
    private final GrupoMapper grupoMapper;
   
    /**
     * ================================================================
     * Métodos GET
     * ================================================================
    */

    /**
     * Realiza busquedas personalizadas con filtros combinados
     * @param filtro -> filtros personalizados 
     * @return       -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO')")
    public ResponseEntity<List<GrupoResponseDTO>> getAll(GrupoFiltro filtro) {
        return ResponseEntity.ok(grupoMapper.toResponseList(grupoService.search(filtro)));
    }

    /**
     * Buscamos un grupo por su identificador
     * @param id -> identificador del grupo
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO')")
    public ResponseEntity<GrupoResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(grupoMapper.toResponse(grupoService.findById(id)));
    }

    /**
     * muestra los grupos que tienen cupos disponibles, inactivos o activos 
     * @param id -> identificador del grupo
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}/cupos")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO')")
    public ResponseEntity<CuposGrupoDTO> getCupos(@PathVariable Long id) {
        return ResponseEntity.ok(grupoService.getCupos(id));
    }

    /**
     * Realiza busquesas con filtros de categorias y sucursales de grupos activos
     * @param categoriaId -> categoria del grupo
     * @param sucursalId  -> sucursal del grupo
     * @return            -> devuelve un objeto json
    */
    @GetMapping("/opciones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO')")
    public ResponseEntity<List<GrupoOpcionDTO>> getOpciones(@RequestParam(required = false) Long categoriaId,@RequestParam(required = false) Long sucursalId) {
        var filtro = new GrupoFiltro(sucursalId, categoriaId, true, null, null, null, null, null, null, null);
        return ResponseEntity.ok(grupoMapper.toOpcionesList(grupoService.search(filtro)));
    }

    /**
     * ================================================================
     * Método POST
     * ================================================================
    */

    /**
     * Creamos un nuevo grupo 
     * @param request -> datos necesarios para crear la nueva entidad
     * @return        -> devuelve un objeto json nuevo del grupo
    */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<GrupoResponseDTO> create(@Valid @RequestBody GrupoRequestDTO request) {
        Grupo created = grupoService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(grupoMapper.toResponse(created));
    }

    /**
     * ================================================================
     * Método PUT
     * ================================================================
    */

    /**
     * Actualizamos un grupo existente buscando por su identificador
     * @param id      -> identificador único del grupo a buscar
     * @param request -> datos opcionales a modificar dle grupo
     * @return        -> devuelve un objeto json
    */
    @PutMapping("/{id}")
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeGrupo(#id))"
    )
    public ResponseEntity<GrupoResponseDTO> update(@PathVariable Long id, @Valid @RequestBody GrupoRequestDTO request) {
        return ResponseEntity.ok(grupoMapper.toResponse(grupoService.update(id, request)));
    }

    /**
     * ================================================================
     * Método DELETE
     * ================================================================
    */

    /**
     * Eliminamos un objeto de grupo 
     * @param id -> identificador del grupo a borrar 
     * @return   -> devuelve un objeto json
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        grupoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ================================================================
     * Métodos GET de estadistica
     * ================================================================
    */

    /**
     * genera un reporte de conteos de grupos activos
     * @return -> devuelve un conteo de json de grupos activos
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<EstadisticasGrupoDTO> getEstadisticas() {
        return ResponseEntity.ok(grupoService.getEstadisticas());
    }
}
