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

import com.clubdeportivo.dtos.categoria.CategoriaOpcionDTO;
import com.clubdeportivo.dtos.categoria.CategoriaRequestDTO;
import com.clubdeportivo.dtos.categoria.CategoriaResponseDTO;
import com.clubdeportivo.dtos.categoria.CategoriaFiltro;
import com.clubdeportivo.dtos.categoria.EstadisticasCategoriaDTO;

import com.clubdeportivo.mappers.categoria.CategoriaMapper;
import com.clubdeportivo.models.Categoria;
import com.clubdeportivo.services.categoria.ICategoriaService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController 
@RequestMapping("api/v1/categorias")
@RequiredArgsConstructor 
@Tag(name = "Categorias", description = "Endpoints for categorias")
public class CategoriaController {

    private final ICategoriaService categoriaService;
    private final CategoriaMapper categoriaMapper;

    /**
     * ======================================================================
     * Métodos GET
     * ====================================================================== 
    */

    /**
     * Realiza una busqueda general de las categorias y a través de filtros
     * @param deporteId -> buscamos por el deporte
     * @param activo    -> buscamos categorias con deportes activos
     * @param nombre    -> buscamos por el nombre de la categoria
     * @param edad      -> buscamos por rango de edad
     * @return          -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO')")
    public ResponseEntity<List<CategoriaResponseDTO>> getAll(
            @RequestParam(required = false) Long deporteId,
            @RequestParam(required = false) Boolean activo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Integer edad) {

        var filtro = new CategoriaFiltro(deporteId, activo, nombre, edad);
        return ResponseEntity.ok(categoriaMapper.toResponseList(categoriaService.search(filtro)));
    }

    /**
     * Buscamos por el id de una categoria
     * @param id -> identificador de la categoria
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO')")
    public ResponseEntity<CategoriaResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(categoriaMapper.toResponse(categoriaService.findById(id)));
    }

    /**
     * genera opciones para filtrar por categorias activas 
     * @param deporteId -> deporte con la categoria activa
     * @return          -> deuvelve un objeto json
    */
    @GetMapping("/opciones")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'PROFESOR_GRUPO', 'APODERADO')")
    public ResponseEntity<List<CategoriaOpcionDTO>> getOpciones(@RequestParam(required = false) Long deporteId) {
        var filtro = new CategoriaFiltro(deporteId, true, null, null);
        return ResponseEntity.ok(categoriaMapper.toOpcionesList(categoriaService.search(filtro)));
    }

    /**
     * ======================================================================
     * Método POST
     * ====================================================================== 
    */
    
    /**
     * registramos una nueva categoria 
     * @param request -> datos a rellenar para una nueva categoria 
     * @return        -> devuelve un objeto json
    */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoriaResponseDTO> create(@Valid @RequestBody CategoriaRequestDTO request) {
        Categoria created = categoriaService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId())
                .toUri();

        return ResponseEntity.created(location).body(categoriaMapper.toResponse(created));
    }

    /**
     * ======================================================================
     * Método PUT
     * ====================================================================== 
    */

    /**
     * Actualizamos una categoria correspondiente por su ID
     * @param id      -> identificador de la categoria a actualizar
     * @param request -> datos opcionales a modificar de la categoria
     * @return        -> devuelve un objeto json actualizado
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CategoriaResponseDTO> update(@PathVariable Long id, @Valid @RequestBody CategoriaRequestDTO request) {
        return ResponseEntity.ok(categoriaMapper.toResponse(categoriaService.update(id, request)));
    }

    /**
     * ======================================================================
     * Método DELETE
     * ====================================================================== 
    */

    /**
     * borra una categoria existente, tambien provoca un 409 
     * si este se encuentra con un deporte asociado
     * @param id -> identificador de la categoria
     * @return   -> devuelve un objeto json
     * @exception 409 -> devuelve un 409
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        categoriaService.deleteLogical(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ======================================================================
     * Método GET de estadistica
     * ====================================================================== 
    */

    /**
     * realiza un conteo de las categorias activadas
     * @return -> devuelve un objeto json
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasCategoriaDTO> getEstadisticas() {
        return ResponseEntity.ok(categoriaService.getEstadisticas());
    }
}
