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

import com.clubdeportivo.dtos.equipo.EquipoCapitanDTO;
import com.clubdeportivo.dtos.equipo.EquipoFiltro;
import com.clubdeportivo.dtos.equipo.EquipoOpcionDTO;
import com.clubdeportivo.dtos.equipo.EquipoRequestDTO;
import com.clubdeportivo.dtos.equipo.EquipoResponseDTO;
import com.clubdeportivo.dtos.equipo.EstadisticasEquipoDTO;
import com.clubdeportivo.mappers.equipo.EquipoMapper;
import com.clubdeportivo.models.Equipo;
import com.clubdeportivo.services.equipo.IEquipoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController
@RequestMapping("api/v1/equipos")
@RequiredArgsConstructor 
@Tag (name = "Equipos", description = "Endpoints for equipos")
public class EquipoController {
    private final IEquipoService equipoService;
    private final EquipoMapper equipoMapper;

    /**
     * ====================================================================
     * Métodos GET
     * ====================================================================
    */

    /**
     * Realiza busquedas con filtros personalizadas y combinadas
     * @param filtro -> filtros para buscar
     * @return       -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<List<EquipoResponseDTO>> getAll(EquipoFiltro filtro) {
        return ResponseEntity.ok(equipoMapper.toResponseList(equipoService.search(filtro)));
    }

    /**
     * Realiza busqueda de un equipo por su identificador único
     * @param id -> identificador a buscar del equipo
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<EquipoResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(equipoMapper.toResponse(equipoService.findById(id)));
    }

    /**
     * realiza busqueda con filtros de equipos activos
     * @param grupoId   -> buscqueda del grupo
     * @param capitanId -> busqueda del usuario capitan del equipo
     * @return          -> devuelve un objeto json
    */
    @GetMapping("/opciones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<List<EquipoOpcionDTO>> getOpciones(@RequestParam(required = false) Long grupoId, @RequestParam(required = false) Long capitanId) {
        var filtro = new EquipoFiltro(grupoId, null, null, capitanId, true, null);
        return ResponseEntity.ok(equipoMapper.toOpcionesList(equipoService.search(filtro)));
    }

    /**
     * ====================================================================
     * Método POST
     * ====================================================================
    */

    /**
     * Creamos un nuevo equpipo 
     * @param request -> datos necesarios para crear una nueva entidad json del equipo 
     * @return        -> devuelve un objeto json
    */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EquipoResponseDTO> create(@Valid @RequestBody EquipoRequestDTO request) {
        Equipo created = equipoService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(equipoMapper.toResponse(created));
    }

    /**
     * ====================================================================
     * Método PUT / PATCH
     * ====================================================================
    */

    /**
     * Actualizamos un equipo correspondiente buscando por su id
     * @param id      -> identificar a buscar
     * @param request -> datos opcionales a modificar 
     * @return        -> devuelve un objeto json
    */
    @PutMapping("/{id}")
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('CAPITAN') and @authz.esCapitanDeEquipo(#id))"
    )
    public ResponseEntity<EquipoResponseDTO> update(@PathVariable Long id, @Valid @RequestBody EquipoRequestDTO request) {
        return ResponseEntity.ok(equipoMapper.toResponse(equipoService.update(id, request)));
    }

    /**
     * cambia el id del capitan
     * @param id      -> id del usuario capitan
     * @param request -> cambio de infor
     * @return        -> devuelve un objeto json
    */
    @PatchMapping("/{id}/capitan")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EquipoResponseDTO> asignarCapitan(@PathVariable Long id, @Valid @RequestBody EquipoCapitanDTO request) {
        return ResponseEntity.ok(equipoMapper.toResponse(equipoService.asignarCapitan(id, request.capitanId())));
    }

    /**
     * ====================================================================
     * Método DELETE
     * ====================================================================
    */

    /**
     * Eliminamos un equipo correspondiente
     * @param id -> identificador del equipo
     * @return   -> devuelve un objeto json
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        equipoService.deleteLogical(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ====================================================================
     * Métodos GET de estadistica
     * ====================================================================
    */

    /**
     * registra un conteo de equipos activos
     * @return -> devuelve un objeto json
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasEquipoDTO> getEstadisticas() {
        return ResponseEntity.ok(equipoService.getEstadisticas());
    }
}
