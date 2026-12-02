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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.clubdeportivo.dtos.cancha.EstadisticasCanchaDTO;
import com.clubdeportivo.dtos.cancha.CanchaRequestDTO;
import com.clubdeportivo.dtos.cancha.CanchaPatchDTO;
import com.clubdeportivo.dtos.cancha.CanchaResponseDTO;
import com.clubdeportivo.dtos.cancha.CanchaOpcionDTO;
import com.clubdeportivo.dtos.cancha.CanchaFiltro;

import com.clubdeportivo.mappers.cancha.CanchaMapper;
import com.clubdeportivo.models.Cancha;
import com.clubdeportivo.services.cancha.ICanchaService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("api/v1/cancha")
@RequiredArgsConstructor
@Tag(name = "Canchas", description = "Endpoints for Canchas")
public class CanchaController {
    private final ICanchaService canchaService;
    private final CanchaMapper canchaMapper;

    /**
     * ==========================================================
     * Métodos GET
     * ========================================================== 
    */

    /**
     * Buscamos todas las canchas o a través de filtros 
     * @param sucursalId   -> id de la sucursal de la cancha
     * @param tipo         -> tipo de la cancha
     * @param disponible   -> si la cancha está disponible o ocupada
     * @param nombre       -> nombre de la cancha
     * @param capacidadMin -> la capacidad minima que puede tener esa cancha
     * @param capacidadMax -> la capacidad maxima que puede tener esa cancha
     * @return             -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<List<CanchaResponseDTO>> getAll(
        @RequestParam(required = false) Long sucursalId,
        @RequestParam(required = false) String tipo,
        @RequestParam(required = false) Boolean disponible,
        @RequestParam(required = false) String nombre,
        @RequestParam(required = false) Integer capacidadMin,
        @RequestParam(required = false) Integer capacidadMax) {

        var filtro = new CanchaFiltro(sucursalId, tipo, disponible, nombre, capacidadMin, capacidadMax);
        return ResponseEntity.ok(canchaMapper.toResponseList(canchaService.search(filtro)));
    }

    /**
     * buscamos una cancha por su identificador único
     * @param id -> identificador de la cancha
     * @return   -> devuelve una cancha en json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<CanchaResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(canchaMapper.toResponse(canchaService.findById(id)));
    }

    /**
     * Genera una lista liviana de canchas disponibles en un select
     * @param sucursalId -> id de la sucursal con cancha disponible
     * @return           -> deuvelve un objeto json
    */
    @GetMapping("/opciones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<List<CanchaOpcionDTO>> getOpciones(@RequestParam(required = false) Long sucursalId) {
        var filtro = new CanchaFiltro(sucursalId, null, true, null, null, null);
        return ResponseEntity.ok(canchaMapper.toOpcionesList(canchaService.search(filtro)));
    }

    /**
     * obtenemos los tipos de canchas disponibles
     * @return -> devuelve un objeto json 
    */
    @GetMapping("/tipos")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<List<String>> getTipos() {
        return ResponseEntity.ok(canchaService.getTiposDisponibles());
    }

    /**
     * ==========================================================
     * Método POST
     * ========================================================== 
    */

    /**
     * Creamos una nueva cancha a registrar
     * @param request -> creamos un objeto nuevo 
     * @return        -> deuvelve un objeto creado en json
    */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CanchaResponseDTO> create(@Valid @RequestBody CanchaRequestDTO request) {
        Cancha created = canchaService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(canchaMapper.toResponse(created));
    }

    /**
     * ==========================================================
     * Métodos PUT/PATCH
     * ========================================================== 
    */

    /**
     * Actualizamos una cancha buscando por su identificador
     * @param id      -> identificador de la cancha a actualizar
     * @param request -> datos opcionales que se pueden cambiar 
     * @return        -> deuvelve un objeto json con los datos actualizados.
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CanchaResponseDTO> update(@PathVariable Long id, @Valid @RequestBody CanchaRequestDTO request) {
        return ResponseEntity.ok(canchaMapper.toResponse(canchaService.update(id, request)));
    }

    /**
     * Nos cambia la disponibilidad de la cancha  { "disponible": true/false } 
     * @param id      -> identificador de la cancha a cambiar el estado
     * @param request -> dato necesario "disponiblidad" a cambiar
     * @return        -> devuelve un objeto json único
    */
    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<CanchaResponseDTO> patch(@PathVariable Long id, @Valid @RequestBody CanchaPatchDTO request) {
        return ResponseEntity.ok(canchaMapper.toResponse(canchaService.cambiarDisponibilidad(id, request.disponible())));
    }

    /**
     * ==========================================================
     * Método DELETE
     * ========================================================== 
    */

    /**
     * Eliminamos una cancha que ya no sea de utilidad
     * @param id -> identificador de la cancha
     * @return   -> devuelve un objeto json de la cancha eliminada
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        canchaService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ==========================================================
     * Métodos GET estadistica
     * ========================================================== 
    */

    /**
     * nos devuelve una estadistica de canchas disponibles y ocupadas 
     * @return -> devuelve un objeto json
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasCanchaDTO> getEstadisticas() {
        return ResponseEntity.ok(canchaService.getEstadisticas());
    }
}
