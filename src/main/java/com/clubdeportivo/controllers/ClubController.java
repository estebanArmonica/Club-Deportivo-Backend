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

import com.clubdeportivo.dtos.club.ClubFiltro;
import com.clubdeportivo.dtos.club.ClubOpcionDTO;
import com.clubdeportivo.dtos.club.ClubRequestDTO;
import com.clubdeportivo.dtos.club.ClubResponseDTO;
import com.clubdeportivo.dtos.club.EstadisticasClubDTO;
import com.clubdeportivo.mappers.club.ClubMapper;
import com.clubdeportivo.models.Club;
import com.clubdeportivo.services.club.IClubService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController 
@RequestMapping("api/v1/clubes")
@RequiredArgsConstructor 
@Tag(name = "Clubes", description = "Endpoints for clubes")
public class ClubController {
    private final IClubService clubService;
    private final ClubMapper clubMapper;

    /**
     * ============================================================
     * Métodos GET
     * ============================================================
    */

    /**
     * Busca todos los clubes por filtros
     * @param filtro -> filros a buscar por club
     * @return       -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<List<ClubResponseDTO>> getAll(ClubFiltro filtro) {
        return ResponseEntity.ok(clubMapper.toResponseList(clubService.search(filtro)));
    }

    /**
     * Busca un Club especifico por su ID
     * @param id -> identificador del club
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<ClubResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(clubMapper.toResponse(clubService.findById(id)));
    }

    /** Lista liviana para combos/selects: solo clubes activos. */
    @GetMapping("/opciones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'CAPITAN')")
    public ResponseEntity<List<ClubOpcionDTO>> getOpciones() {
        var filtro = new ClubFiltro(true, null, null, null, null, null, null);
        return ResponseEntity.ok(clubMapper.toOpcionesList(clubService.search(filtro)));
    }

    /**
     * ============================================================
     * Método POST
     * ============================================================
    */
 
    /**
     * Creamos un nuevo club
     * @param request -> datos para crear un nuevo club
     * @return
    */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClubResponseDTO> create(@Valid @RequestBody ClubRequestDTO request) {
        Club created = clubService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(clubMapper.toResponse(created));
    }

    /**
     * ============================================================
     * Método PUT
     * ============================================================
    */

    /**
     * Actualizamos un club en especifico
     * @param id      -> identificador del club
     * @param request -> datos opcionales que se pueden modificar de un club
     * @return        -> devuelve un objeto json.
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ClubResponseDTO> update(@PathVariable Long id, @Valid @RequestBody ClubRequestDTO request) {
        return ResponseEntity.ok(clubMapper.toResponse(clubService.update(id, request)));
    }

    /**
     * ============================================================
     * Método DELETE
     * ============================================================
    */

    /**
     * Elimina un objeto json de club
     * @param id -> identificador a buscar
     * @return   -> devuelve un 200 con el objeto eliminado
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        clubService.deleteLogical(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ============================================================
     * Método GET de estadisticas
     * ============================================================
    */

    /**
     * genera una estadisticas de varios clubes los cuales estén activos
     * @return -> devuelve un objeto json
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasClubDTO> getEstadisticas() {
        return ResponseEntity.ok(clubService.getEstadisticas());
    }
}
