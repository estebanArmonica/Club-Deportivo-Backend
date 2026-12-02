package com.clubdeportivo.controllers;

import java.net.URI;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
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

import com.clubdeportivo.dtos.user.UsuarioClubesDTO;
import com.clubdeportivo.dtos.user.UsuarioCreateDTO;
import com.clubdeportivo.dtos.user.UsuarioFiltro;
import com.clubdeportivo.dtos.user.UsuarioPasswordDTO;
import com.clubdeportivo.dtos.user.UsuarioPatchDTO;
import com.clubdeportivo.dtos.user.UsuarioResponseDTO;
import com.clubdeportivo.dtos.user.UsuarioRolesDTO;
import com.clubdeportivo.dtos.user.UsuarioUpdateDTO;
import com.clubdeportivo.mappers.usuario.UsuarioMapper;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.services.user.IUsuarioService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Endpoints for usuarios")
public class UsuarioController {
    private final IUsuarioService usuarioService;
    private final UsuarioMapper usuarioMapper;

    /**
     * ========================================================
     * Métodos GET
     * ========================================================
    */

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<UsuarioResponseDTO>> getAll(UsuarioFiltro filtro, @PageableDefault(size = 10, sort = "id") Pageable pageable) {
        return ResponseEntity.ok(usuarioService.search(filtro, pageable).map(usuarioMapper::toResponse));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esElMismo(#id)")
    public ResponseEntity<UsuarioResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioMapper.toResponse(usuarioService.findById(id)));
    }

    /**
     * ========================================================
     * Método POST
     * ========================================================
    */

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponseDTO> create(@Valid @RequestBody UsuarioCreateDTO request) {
        Usuario created = usuarioService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(usuarioMapper.toResponse(created));
    }

    /**
     * ========================================================
     * Método PUT/PATCH
     * ========================================================
    */
   
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esElMismo(#id)")
    public ResponseEntity<UsuarioResponseDTO> update(@PathVariable Long id, @Valid @RequestBody UsuarioUpdateDTO request) {
        return ResponseEntity.ok(usuarioMapper.toResponse(usuarioService.update(id, request)));
    }

    /** PATCH /usuarios/{id}  body: { "activo": false }  (activar / desactivar) */
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponseDTO> patch(@PathVariable Long id, @Valid @RequestBody UsuarioPatchDTO request) {
        return ResponseEntity.ok(usuarioMapper.toResponse(usuarioService.cambiarActivo(id, request.activo())));
    }

    /** PUT /usuarios/{id}/password  body: { "passwordActual": "...", "passwordNueva": "..." } */
    @PutMapping("/{id}/password")
    @PreAuthorize("hasRole('ADMIN') or @authz.esElMismo(#id)")
    public ResponseEntity<Void> changePassword(@PathVariable Long id, @Valid @RequestBody UsuarioPasswordDTO request) {
        usuarioService.changePassword(id, request);
        return ResponseEntity.noContent().build();
    }

    /** PUT /usuarios/{id}/roles  body: { "rolesIds": [1, 2] }  (reemplaza el conjunto completo) */
    @PutMapping("/{id}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponseDTO> asignarRoles(@PathVariable Long id, @Valid @RequestBody UsuarioRolesDTO request) {
        return ResponseEntity.ok(usuarioMapper.toResponse(usuarioService.asignarRoles(id, request.rolesIds())));
    }

    /** PUT /usuarios/{id}/clubes  body: { "clubesIds": [1] }  (reemplaza el conjunto completo) */
    @PutMapping("/{id}/clubes")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UsuarioResponseDTO> asignarClubes(@PathVariable Long id, @Valid @RequestBody UsuarioClubesDTO request) {
        return ResponseEntity.ok(usuarioMapper.toResponse(usuarioService.asignarClubes(id, request.clubesIds())));
    }

    /**
     * ========================================================
     * Métodos DELETE
     * ========================================================
    */

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        usuarioService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
