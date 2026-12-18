package com.clubdeportivo.controllers;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.data.domain.Sort;

import com.clubdeportivo.dtos.coordinacionclase.CoordinacionCreateDTO;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionFiltro;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionResponderDTO;
import com.clubdeportivo.dtos.coordinacionclase.CoordinacionResponseDTO;
import com.clubdeportivo.services.coordiacionclase.ICoordinacionService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/v1/coordinaciones")
@RequiredArgsConstructor
public class CoordinacionController {
    private final ICoordinacionService coordinacionService;

    /**
     * ======================================================================
     * Método POST
     * ====================================================================== 
    */

    @PostMapping
    @PreAuthorize("hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeGrupo(#req.grupoId())")
    public ResponseEntity<CoordinacionResponseDTO> crear(@Valid @RequestBody CoordinacionCreateDTO req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(coordinacionService.crear(req));
    }

    /**
     * ======================================================================
     * Métodos GET
     * ====================================================================== 
    */

    @GetMapping
    @PreAuthorize("hasAnyRole('ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<Page<CoordinacionResponseDTO>> listar(
        CoordinacionFiltro filtro,
        @PageableDefault(size = 20, sort = "fechCreacion", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return ResponseEntity.ok(coordinacionService.listar(filtro, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize(
        "(hasRole('ENCARGADO_SUCURSAL') and @authz.esEncargadoDeCoordinacion(#id)) or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeCoordinacion(#id))"
    )
    public ResponseEntity<CoordinacionResponseDTO> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(coordinacionService.obtenerPorId(id));
    }

    /**
     * ======================================================================
     * Método PATCH
     * ====================================================================== 
    */

    @PatchMapping("/{id}/responder")
    @PreAuthorize("hasRole('ENCARGADO_SUCURSAL') and @authz.esEncargadoDeCoordinacion(#id)")
    public ResponseEntity<CoordinacionResponseDTO> responder(@PathVariable Long id, @Valid @RequestBody CoordinacionResponderDTO req) {
        return ResponseEntity.ok(coordinacionService.responder(id, req));
    }
}
