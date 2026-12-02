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

import com.clubdeportivo.dtos.sucursal.EstadisticasSucursalDTO;
import com.clubdeportivo.dtos.sucursal.SucursalFiltro;
import com.clubdeportivo.dtos.sucursal.SucursalOpcionDTO;
import com.clubdeportivo.dtos.sucursal.SucursalRequestDTO;
import com.clubdeportivo.dtos.sucursal.SucursalResponseDTO;
import com.clubdeportivo.mappers.sucursal.SucursalMapper;
import com.clubdeportivo.models.Sucursal;
import com.clubdeportivo.services.sucursal.ISucursalService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("api/v1/sucursales")
@RequiredArgsConstructor
@Tag(name = "Sucursales", description = "Gestión de sucursales de los clubes")
public class SucursalController {
    private final ISucursalService sucursalService;
    private final SucursalMapper sucursalMapper;

    /**
     * ============================================================
     * Métodos GET
     * ============================================================
    */

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN', 'APODERADO')")
    public ResponseEntity<List<SucursalResponseDTO>> getAll(SucursalFiltro filtro) {
        return ResponseEntity.ok(sucursalMapper.toResponseList(sucursalService.search(filtro)));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN', 'APODERADO')")
    public ResponseEntity<SucursalResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(sucursalMapper.toResponse(sucursalService.findById(id)));
    }

    /** Lista liviana para combos/selects: solo sucursales activas. */
    @GetMapping("/opciones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN', 'APODERADO')")
    public ResponseEntity<List<SucursalOpcionDTO>> getOpciones(@RequestParam(required = false) Long clubId) {
        var filtro = new SucursalFiltro(clubId, true, null, null, null);
        return ResponseEntity.ok(sucursalMapper.toOpcionesList(sucursalService.search(filtro)));
    }

    /**
     * ============================================================
     * Método POST
     * ============================================================
    */

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SucursalResponseDTO> create(@Valid @RequestBody SucursalRequestDTO request) {
        Sucursal created = sucursalService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(sucursalMapper.toResponse(created));
    }

    /**
     * ============================================================
     * Método PUT
     * ============================================================
    */

    @PutMapping("/{id}")
    @PreAuthorize(
        "hasRole('ADMIN') or " +
        "(hasRole('ENCARGADO_SUCURSAL') and @authz.esEncargadoDeSucursal(#id))"
    )
    public ResponseEntity<SucursalResponseDTO> update(@PathVariable Long id, @Valid @RequestBody SucursalRequestDTO request) {
        return ResponseEntity.ok(sucursalMapper.toResponse(sucursalService.update(id, request)));
    }

    /**
     * ============================================================
     * Método DELETE
     * ============================================================
    */

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        sucursalService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ============================================================
     * Método GET de estadistica
     * ============================================================
    */

    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasSucursalDTO> getEstadisticas() {
        return ResponseEntity.ok(sucursalService.getEstadisticas());
    }
}
