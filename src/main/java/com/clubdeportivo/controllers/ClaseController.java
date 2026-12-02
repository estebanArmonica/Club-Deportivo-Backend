package com.clubdeportivo.controllers;

import java.net.URI;
import java.util.List;

import org.springframework.data.domain.Sort;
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

import com.clubdeportivo.dtos.clase.ClaseFiltro;
import com.clubdeportivo.dtos.clase.ClasePatchDTO;
import com.clubdeportivo.dtos.clase.ClaseRequestDTO;
import com.clubdeportivo.dtos.clase.ClaseResponseDTO;
import com.clubdeportivo.dtos.clase.EstadisticasClaseDTO;
import com.clubdeportivo.mappers.clase.ClaseMapper;
import com.clubdeportivo.models.Clase;
import com.clubdeportivo.services.clase.IClaseService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController 
@RequestMapping("api/v1/clases")
@RequiredArgsConstructor 
@Tag(name = "Clases", description = "Endpoints for clases")
public class ClaseController {
    private final IClaseService claseService;
    private final ClaseMapper claseMapper;

    /**
     * ==============================================================
     * Métodos GET
     * ==============================================================
    */

    /**
     * Lista todas las clases pero a su vez tiene filtros que son opcionales pero estos 
     * se pueden combinar
     * @param filtro -> filtros opcionales 
     * @return       -> devuelve una lista json
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<List<ClaseResponseDTO>> getAll(ClaseFiltro filtro) {
        return ResponseEntity.ok(claseMapper.toResponseList(claseService.search(filtro)));
    }

    /**
     * deuelve una lista paginadas de todas las clases
     * @param filtro   -> filtros opcionales
     * @param pageable -> page min y max de muestra de datos
     * @return         -> devuelve una lista paginada 
    */
    @GetMapping(params = "page")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<Page<ClaseResponseDTO>> getPage(ClaseFiltro filtro, @PageableDefault(size = 20, sort = "fechClase", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(claseService.search(filtro, pageable).map(claseMapper::toResponse));
    }

    /**
     * Busca una clase por su ID 
     * @param id -> identificador de la clase a buscar
     * @return   -> devuelve una lista del id 
    */
    @GetMapping("/{id}")
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeClase(#id))"
    )
    public ResponseEntity<ClaseResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(claseMapper.toResponse(claseService.findById(id)));
    }

    /**
     * ==============================================================
     * Método POST
     * ==============================================================
    */

    /**
     * creamos una nueva clase para los alumnos
     * @param request -> datos para crear una clase
     * @return        -> devuelve un nuevo objeto json creado
    */
    @PostMapping
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeGrupo(#request.grupoId()))"
    )
    public ResponseEntity<ClaseResponseDTO> create(@Valid @RequestBody ClaseRequestDTO request) {
        Clase created = claseService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(claseMapper.toResponse(created));
    }

    /**
     * ==============================================================
     * Método PUT
     * ==============================================================
    */

    /**
     * Actualiza los datos de una clase registrada
     * @param id      -> identificador de la clase a modificar
     * @param request -> datos opcionales 
     * @return        -> devuelve una clase nueva y actualizada.
    */
    @PutMapping("/{id}")
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeClase(#id))"
    )
    public ResponseEntity<ClaseResponseDTO> update(@PathVariable Long id, @Valid @RequestBody ClaseRequestDTO request) {
        return ResponseEntity.ok(claseMapper.toResponse(claseService.update(id, request)));
    }

    /**
     * Actualiza el estado del curso { "estado": "en_curso" }  (iniciar / completar / cancelar)
     * @param id      -> id de la clase
     * @param request -> dato a cambiar 
     * @return        -> devuelve el estado de la clase
    */
    @PatchMapping("/{id}")
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeClase(#id))"
    )
    public ResponseEntity<ClaseResponseDTO> patch(@PathVariable Long id, @Valid @RequestBody ClasePatchDTO request) {
        return ResponseEntity.ok(claseMapper.toResponse(claseService.cambiarEstado(id, request.estado())));
    }

    /**
     * ==============================================================
     * Método DELETE
     * ==============================================================
    */

    /**
     * Eliminamos un registro de clase
     * @param id -> id de la clase a borrar
     * @return   -> devuelve un objeto json
    */
    @DeleteMapping("/{id}")
    @PreAuthorize(
        "hasRole('ADMIN') or " +
        "(hasRole('PROFESOR_GRUPO') and @authz.esProfesorDeClase(#id))"
    )
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        claseService.deleteLogical(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ==============================================================
     * Método GET de estadistica
     * ==============================================================
    */

    /**
     * genera una estadistica de repostes de clases 
     * @return -> devuelve una lista de reportes de las clases
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO')")
    public ResponseEntity<EstadisticasClaseDTO> getEstadisticas() {
        return ResponseEntity.ok(claseService.getEstadisticas());
    }

}
