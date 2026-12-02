package com.clubdeportivo.controllers;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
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

import com.clubdeportivo.dtos.pago.CalculoMontoPagoDTO;
import com.clubdeportivo.dtos.pago.EstadisticasPagoDTO;
import com.clubdeportivo.dtos.pago.PagoCreateDTO;
import com.clubdeportivo.dtos.pago.PagoFiltro;
import com.clubdeportivo.dtos.pago.PagoPatchDTO;
import com.clubdeportivo.dtos.pago.PagoResponseDTO;
import com.clubdeportivo.dtos.pago.PagoUpdateDTO;
import com.clubdeportivo.dtos.pago.ResumenDiarioDTO;
import com.clubdeportivo.dtos.pago.TotalPagosDTO;
import com.clubdeportivo.mappers.pagos.PagoMapper;
import com.clubdeportivo.models.Pago;
import com.clubdeportivo.services.pago.IPagoService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@RestController
@RequestMapping("api/v1/pagos")
@RequiredArgsConstructor 
@Tag(name = "Pagos", description = "Endpoints for Pagos")
public class PagoController {
    private final IPagoService pagoService;
    private final PagoMapper pagoMapper;
    
    /**
     * ================================================================
     * Métodos GET
     * ================================================================ 
    */

    /**
     * Realiza una busqueda completa de los pagos y agrega filtros opcionales combinados
     * @param filtro -> filtros opcionales
     * @return       -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize(
        "hasRole('ADMIN') or " +
        "(hasRole('ENCARGADO_SUCURSAL') and #filtro.sucursalId() != null and @authz.esEncargadoDeSucursal(#filtro.sucursalId())) or " +
        "(hasRole('APODERADO') and ((#filtro.apoderadoId() != null and @authz.esApoderado(#filtro.apoderadoId())) or " +
        "(#filtro.alumnoId() != null and @authz.esApoderadoDeAlumno(#filtro.alumnoId()))))"
    )
    public ResponseEntity<List<PagoResponseDTO>> getAll(PagoFiltro filtro) {
        return ResponseEntity.ok(pagoMapper.toResponseList(pagoService.search(filtro)));
    }

    /**
     * Realiza un listado completo con filtros opcionales pero paginados
     * @param filtro   -> filtros opcionales
     * @param pageable -> paginacion 
     * @return         -> devuelve un objeto json
    */
    @GetMapping(params = "page")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<Page<PagoResponseDTO>> getPage(PagoFiltro filtro, @PageableDefault(size = 20, sort = "fechPago", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(pagoService.search(filtro, pageable).map(pagoMapper::toResponse));
    }

    /**
     * Realiza una busqueda de un pago a traves de su id
     * @param id -> identificador del pago a buscar
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esEncargadoDePago(#id)")
    public ResponseEntity<PagoResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(pagoMapper.toResponse(pagoService.findById(id)));
    }

    /**
     * genera un calculo sugerido para realizar pagos de matricula 
     * @param inscripcionId -> id de la inscripcion
     * @param apoderadoId   -> id del apoderado
     * @return              -> devuelve un objeto jsons
    */
    @GetMapping("/calcular-monto")
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('APODERADO') and @authz.esApoderadoDeInscripcion(#inscripcionId))"
    )
    public ResponseEntity<CalculoMontoPagoDTO> calcularMonto(@RequestParam Long inscripcionId, @RequestParam(required = false) Long apoderadoId, @RequestParam(defaultValue = "1") Integer cantidadClases) {
        return ResponseEntity.ok(pagoService.calcularMontoSugerido(inscripcionId, apoderadoId, cantidadClases));
    }

    /**
     * ================================================================
     * Método POST
     * ================================================================ 
    */

    /**
     * creamos un nuevo pago correspondiente para un alumno y apoderado
     * @param request -> datos necesario para crear el nuevo pago de matricula
     * @return        -> devuelve un objeto json
    */
    @PostMapping
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('APODERADO') and @authz.esApoderadoDeAlumno(#request.alumnoId()))"
    )
    public ResponseEntity<PagoResponseDTO> create(@Valid @RequestBody PagoCreateDTO request) {
        Pago created = pagoService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(pagoMapper.toResponse(created));
    }

    /**
     * ================================================================
     * Método PUT/PATCH
     * ================================================================ 
    */

    /**
     * Actualizamos un pago correspondiente 
     * @param id      -> identificador del pago a modificar
     * @param request -> datos opcionales a modificar
     * @return        -> devuelve un objeto json
    */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esEncargadoDePago(#id)")
    public ResponseEntity<PagoResponseDTO> update(@PathVariable Long id, @Valid @RequestBody PagoUpdateDTO request) {
        return ResponseEntity.ok(pagoMapper.toResponse(pagoService.update(id, request)));
    }

    /**
     * Cambia el estado de un pago a "pendiente", "pagado"
     * @param id      -> identificador del pago a cambiar
     * @param request -> datos: {"estado": "cambio_estado"}
     * @return        -> devuelve el cambio del estado
    */
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esEncargadoDePago(#id)")
    public ResponseEntity<PagoResponseDTO> patch(@PathVariable Long id, @Valid @RequestBody PagoPatchDTO request) {
        return ResponseEntity.ok(pagoMapper.toResponse(pagoService.cambiarEstado(id, request.estado())));
    }

    /**
     * ================================================================
     * Método DELETE
     * ================================================================ 
    */

    /**
     * Eliminamos un pago correspondiente en caso de error 
     * @param id -> identificador del pago a borrar
     * @return   -> devuelve un objeto json
    */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        pagoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ================================================================
     * Método GET de estadistica
     * ================================================================ 
    */

    /**
     * Genera un reporte de estadistica de pagos pagados o pendientes
     * @return -> devuelve un objeto json
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasPagoDTO> getEstadisticas() {
        return ResponseEntity.ok(pagoService.getEstadisticas());
    }

    /** Recaudación (pagos en estado pagado) agrupada por día. */
    @GetMapping("/resumen-diario")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<List<ResumenDiarioDTO>> getResumenDiario(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(pagoService.getResumenDiario(desde, hasta));
    }

    /** Suma de montos en un rango. Por defecto solo cuenta los pagados. */
    @GetMapping("/total")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<TotalPagosDTO> getTotal(
            @RequestParam(defaultValue = "pagado") String estado,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return ResponseEntity.ok(pagoService.getTotal(estado, desde, hasta));
    }
}
