package com.clubdeportivo.controllers;

import com.clubdeportivo.dtos.apoderado.ApoderadoAlumnosDTO;
import com.clubdeportivo.dtos.apoderado.ApoderadoCreateDTO;
import com.clubdeportivo.dtos.apoderado.ApoderadoUpdateDTO;
import com.clubdeportivo.dtos.apoderado.CuotaApoderadoDTO;
import com.clubdeportivo.dtos.apoderado.ParentescoCountDTO;
import com.clubdeportivo.dtos.apoderado.ApoderadoResponseDTO;

import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.mappers.apoderado.ApoderadoMapper;
import com.clubdeportivo.models.Apoderado;
import com.clubdeportivo.services.apoderado.IApoderadoService;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;

import org.springframework.http.ResponseEntity
;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

@Slf4j
@RestController
@RequestMapping("api/v1/apoderados")
@RequiredArgsConstructor
@Tag(name = "Apoderados", description = "Endpoints for Apoderados")
public class ApoderadoController {
    private final IApoderadoService apoderadoService;
    private final ApoderadoMapper apoderadoMapper;

    /**
     * =============================================================
     * Metodos GET
     * ============================================================= 
    */

    /**
     * realizamos una busqueda general y especifica con filtros 
     * @param parentesco -> buscamos por parentestco
     * @param contacto   -> buscamos por contacto
     * @param alumnoId   -> buscamos por su alumno 
     * @param alumnoRut  -> buscamos por el rut del alumno
     * @param grupoId    -> buscamos por el grupo del alumno
     * @return           -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('PROFESOR_GRUPO') and #grupoId != null and @authz.esProfesorDeGrupo(#grupoId))"
    )
    public ResponseEntity<List<ApoderadoResponseDTO>> getAll(
        @RequestParam(required = false) String parentesco,
        @RequestParam(required = false) String contacto,
        @RequestParam(required = false) Long alumnoId,
        @RequestParam(required = false) String alumnoRut,
        @RequestParam(required = false) Long grupoId
    ) {
        // creamos filtros de busquedas
        long filtros = Stream.of(parentesco, contacto, alumnoId, alumnoRut, grupoId).filter(Objects::nonNull).count();
        if (filtros > 1) {
            throw new BusinessRuleException("Use solo un filtro a la vez");
        }

        List<Apoderado> apoderados;
        if (parentesco != null) {
            apoderados = apoderadoService.findByParentesco(parentesco);
        } else if (contacto != null) {
            apoderados = apoderadoService.searchByContacto(contacto);
        } else if (alumnoId != null) {
            apoderados = apoderadoService.findByAlumno(alumnoId);
        } else if (alumnoRut != null) {
            apoderados = apoderadoService.findByAlumnoRut(alumnoRut);
        } else if (grupoId != null) {
            apoderados = apoderadoService.findByGrupo(grupoId);
        } else {
            apoderados = apoderadoService.findAllWithAlumnos();
        }

        return ResponseEntity.ok(apoderadoMapper.toResponseList(apoderados));
    }

    /**
     * genera una lista completo de los alumnos registrados de forma paginada
     * @param pageable -> forma paginada con un minimo de 10 o se aumente
     * @return         -> devuelve un listado completo con orden por apellido
    */
    @GetMapping(params = "page")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<Page<ApoderadoResponseDTO>> getPage(@PageableDefault(size = 10, sort = "apellido") Pageable pageable) {
        return ResponseEntity.ok(apoderadoService.findAll(pageable).map(apoderadoMapper::toResponse));
    } 
    
    /**
     * buscamos por el id del apoderado
     * @param id -> identificador del apoderado
     * @return   -> devuelve a un solo apoderado
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or @authz.esApoderado(#id)")
    public ResponseEntity<ApoderadoResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(apoderadoMapper.toResponse(apoderadoService.findByIdWithAlumnos(id)));
    }

    /** Cuotas de los alumnos a cargo del apoderado */

    /**
     * busca el pago correspondiente del alumno para el apoderado
     * @param id -> id del alumno con el pago correspondiente
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}/cuotas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or @authz.esApoderado(#id)")
    public ResponseEntity<List<CuotaApoderadoDTO>> getCuotas(@PathVariable Long id) {
        return ResponseEntity.ok(apoderadoService.getDashboardByApoderado(id));
    }

    /**
     * =============================================================
     * Metodo POST
     * ============================================================= 
    */

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<ApoderadoResponseDTO> create(@Valid @RequestBody ApoderadoCreateDTO request) {
        Apoderado created = apoderadoService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(apoderadoMapper.toResponse(created));
    }

    /**
     * =============================================================
     * Metodo PUT
     * ============================================================= 
    */

    /**
     * Actualizamos los datos de un apoderado buscando por su id
     * @param id      -> identificador del apoderado para actualizar
     * @param request -> datos necesarios y opcionales a actualizar
     * @return        -> devuelve un objeto con los datos actualizados del apoderado
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or @authz.esApoderado(#id)")
    public ResponseEntity<ApoderadoResponseDTO> update(@PathVariable Long id, @Valid @RequestBody ApoderadoUpdateDTO request) {
        return ResponseEntity.ok(apoderadoMapper.toResponse(apoderadoService.update(id, request)));
    }
    
    /**
     * =============================================================
     * Metodo DELETE
     * ============================================================= 
    */

    /**
     * Borramos un apoderado buscando por su id
     * @param id -> identificador del apoderado a borrar
     * @return   -> devuelve un objeto del apoderado borrado
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        apoderadoService.deletePhysical(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * =============================================================
     * Metodo de estadisticas con GET
     * ============================================================= 
    */

    /**
     * registra una estadisticas de conteo de parentestco "padre, madre, tio, tia, hermana, etc"
     * @return -> devuelve un conteo final 
    */
    @GetMapping("/estadisticas/parentesco")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<List<ParentescoCountDTO>> countByParentesco() {
        return ResponseEntity.ok(apoderadoService.countApoderadosByParentesco());
    }

    /**
     * registra los top alumnos 
     * @return -> devuelve un json
    */
    @GetMapping("/estadisticas/top-alumnos")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<List<ApoderadoAlumnosDTO>> topAlumnos() {
        return ResponseEntity.ok(apoderadoService.findApoderadosConMasAlumnos());
    }
}
