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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalCreateDTO;
import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalFiltro;
import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalResponseDTO;
import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalUpdateDTO;
import com.clubdeportivo.dtos.encargadosucursal.EstadisticasEncargadoSucursalDTO;
import com.clubdeportivo.mappers.encargadosucursal.EncargadoSucursalMapper;
import com.clubdeportivo.models.EncargadoSucursal;
import com.clubdeportivo.services.encargadosucursal.IEncargadoSucursalService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController
@RequestMapping("api/v1/encargado-sucursal")
@RequiredArgsConstructor 
@Tag(name = "EncargadosSucursales", description = "Endpoints for Encargados Sucursales")
public class EncargadoSucursalController {
    private final IEncargadoSucursalService encargadoService;
    private final EncargadoSucursalMapper encargadoMapper;

    private EncargadoSucursal.EncargadoSucursalId id(Long sucursalId, Long usuarioId) {
        return new EncargadoSucursal.EncargadoSucursalId(sucursalId, usuarioId);
    }
    
    /**
     * ========================================================================
     * Métodos GET
     * ========================================================================
    */

    /**
     * Realiza una busqueda completa de los encargados de sucursales y tambien por busquedas con filtros
     * @param filtro -> filtro opcional aplicar para busquedas
     * @return       -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PROFESOR_GRUPO')")
    public ResponseEntity<List<EncargadoSucursalResponseDTO>> getAll(EncargadoSucursalFiltro filtro) {
        return ResponseEntity.ok(encargadoMapper.toResponseList(encargadoService.search(filtro)));
    }

    /**
     * Realiza busqueda especifica de usuario (encargado/a) y la sucursal la cual revisa
     * @param sucursalId -> identificador de la sucursal a cargo
     * @param usuarioId  -> usuario a buscar
     * @return           -> devuelve un objeto json
    */
    @GetMapping("/{sucursalId}/{usuarioId}")
    @PreAuthorize(
        "hasRole('ADMIN') or " +
        "(hasRole('ENCARGADO_SUCURSAL') and @authz.esEncargadoDeSucursal(#sucursalId))"
    )
    public ResponseEntity<EncargadoSucursalResponseDTO> getById(@PathVariable Long sucursalId, @PathVariable Long usuarioId) {
        return ResponseEntity.ok(encargadoMapper.toResponse(encargadoService.findById(id(sucursalId, usuarioId))));
    }

    /**
     * ========================================================================
     * Método POST
     * ========================================================================
    */

    /**
     * Creamos un nuevo usuario con el rol de encargado 
     * @param request -> datos necesarios para el usuario de encargado
     * @return        -> devuelve un objeto json
    */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EncargadoSucursalResponseDTO> create(@Valid @RequestBody EncargadoSucursalCreateDTO request) {
        EncargadoSucursal created = encargadoService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{sucursalId}/{usuarioId}")
            .buildAndExpand(request.sucursalId(), request.usuarioId())
        .toUri();

        return ResponseEntity.created(location).body(encargadoMapper.toResponse(created));
    }

    /**
     * ========================================================================
     * Método PUT
     * ========================================================================
    */

    /**
     * Actualizamos un encargado de sucursal si esté necesita modificar sus datos
     * @param sucursalId -> identificador de la sucursal 
     * @param usuarioId  -> identificador del usuario a actualizar
     * @param request    -> datos opcionales que se pueden modificar
     * @return           -> devuelve un objeto json
    */
    @PutMapping("/{sucursalId}/{usuarioId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EncargadoSucursalResponseDTO> update(@PathVariable Long sucursalId, @PathVariable Long usuarioId, @Valid @RequestBody EncargadoSucursalUpdateDTO request) {
        return ResponseEntity.ok(encargadoMapper.toResponse(encargadoService.update(id(sucursalId, usuarioId), request)));
    }

    /**
     * ========================================================================
     * Método DELETE
     * ========================================================================
    */

    /**
     * Eliminamos un objeto de encargado 
     * @param sucursalId -> identificador de la sucursal a buscar
     * @param usuarioId  -> identificador del usuario a buscar 
     * @return           -> devuelve un objeto json eliminado
    */
    @DeleteMapping("/{sucursalId}/{usuarioId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long sucursalId, @PathVariable Long usuarioId) {
        encargadoService.deleteLogical(id(sucursalId, usuarioId));
        return ResponseEntity.noContent().build();
    }

    /**
     * ========================================================================
     * Método GET de estadistica
     * ========================================================================
    */

    /**
     * genera un reporte de estadisticas de las suscursales asociadas a los
     * encargados
     * @return -> devuelve un objeto json
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EstadisticasEncargadoSucursalDTO> getEstadisticas() {
        return ResponseEntity.ok(encargadoService.getEstadisticas());
    }
}
