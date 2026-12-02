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

import com.clubdeportivo.dtos.deporte.DeporteFiltro;
import com.clubdeportivo.dtos.deporte.DeporteResponseDTO;
import com.clubdeportivo.dtos.deporte.EstadisticasDeporteDTO;
import com.clubdeportivo.dtos.deporte.DeporteOpcionDTO;
import com.clubdeportivo.dtos.deporte.DeporteRequestDTO;
import com.clubdeportivo.mappers.deporte.DeporteMapper;
import com.clubdeportivo.models.Deporte;
import com.clubdeportivo.services.deporte.IDeporteService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController
@RequestMapping("api/v1/deportes")
@RequiredArgsConstructor 
@Tag (name = "Deportes", description = "Endpoints for deportes")
public class DeporteController {

    private final IDeporteService deporteService;
    private final DeporteMapper deporteMapper;

    /**
     * =====================================================================
     * Métodos GET
     * =====================================================================  
    */

    /**
     * Listamos todos los deportes disponibles y también realizamos busquedas por filtros
     * @param filtro -> filtros opcionales para buscar x deporte
     * @return       -> devuelve un objeto json 
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO', 'CAPITAN')")
    public ResponseEntity<List<DeporteResponseDTO>> getAll(DeporteFiltro filtro) {
        return ResponseEntity.ok(deporteMapper.toResponseList(deporteService.search(filtro)));
    }

    /**
     * Buscamos un deporte por su ID
     * @param id -> identificador del deporte que necesitamos buscar
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO', 'CAPITAN')")
    public ResponseEntity<DeporteResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(deporteMapper.toResponse(deporteService.findById(id)));
    }

    /**
     * busca deportes que solo estén activos 
     * @param soloActivos -> solo deportes activos
     * @return            -> devuelve un objeto json 
    */
    @GetMapping("/opciones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO', 'CAPITAN')")
    public ResponseEntity<List<DeporteOpcionDTO>> getOpciones(@RequestParam(defaultValue = "true") boolean soloActivos) {
        var filtro = new DeporteFiltro(soloActivos ? true : null, null);
        return ResponseEntity.ok(deporteMapper.toOpcionesList(deporteService.search(filtro)));
    }

    /**
     * =====================================================================
     * Método POST
     * =====================================================================  
    */

    /**
     * creamos un nuevo deporte
     * @param request -> datos obligatorios para crear un nuevo deporte
     * @return        -> devuelve un objeto json con los datos nuevos del deporte.
    */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DeporteResponseDTO> create(@Valid @RequestBody DeporteRequestDTO request) {
        Deporte created = deporteService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(deporteMapper.toResponse(created));
    }

    /**
     * =====================================================================
     * Método PUT
     * =====================================================================  
    */

    /**
     * Actualizamos un deporte existente buscando por su identificador único
     * @param id      -> identificador a buscar del deporte existente
     * @param request -> datos opcionales que se pueden modificar del deporte 
     * @return        -> devuelve un objeto json
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DeporteResponseDTO> update(@PathVariable Long id, @Valid @RequestBody DeporteRequestDTO request) {
        return ResponseEntity.ok(deporteMapper.toResponse(deporteService.update(id, request)));
    }

    /**
     * =====================================================================
     * Método DELETE
     * =====================================================================  
    */

    /**
     * Eliminamos un objeto existente de un deporte que ya no se utilice
     * @param id -> identificador del deporte a eliminar
     * @return   -> devuelve un objeto del deporte eliminado.
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        deporteService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * =====================================================================
     * Métodos GET de estadistica
     * =====================================================================  
    */

    /**
     * Realiza un reporte de estadisticas de deportes activos
     * @return -> devuelve un objeto de lista de deportes activos con estadistica de conteos
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasDeporteDTO> getEstadisticas() {
        return ResponseEntity.ok(deporteService.getEstadisticas());
    }
}
