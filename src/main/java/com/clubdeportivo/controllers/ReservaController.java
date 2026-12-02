package com.clubdeportivo.controllers;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalTime;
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

import com.clubdeportivo.dtos.reserva.DisponibilidadDTO;
import com.clubdeportivo.dtos.reserva.EstadisticasReservaDTO;
import com.clubdeportivo.dtos.reserva.ReservaCreateDTO;
import com.clubdeportivo.dtos.reserva.ReservaFiltro;
import com.clubdeportivo.dtos.reserva.ReservaPatchDTO;
import com.clubdeportivo.dtos.reserva.ReservaResponseDTO;
import com.clubdeportivo.dtos.reserva.ReservaUpdateDTO;
import com.clubdeportivo.mappers.reserva.ReservaMapper;
import com.clubdeportivo.models.Reserva;
import com.clubdeportivo.services.reserva.IReservaService;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("api/v1/reservas")
@RequiredArgsConstructor
@Tag(name = "Reservas", description = "Reserva de cancha por equipos")
public class ReservaController {
    private final IReservaService reservaService;
    private final ReservaMapper reservaMapper;

    /**
     * ======================================================
     * Métodos GET
     * =======================================================
    */

    /**
     * Realiza busquedas con filtros combinados opcionales
     * @param filtro -> filtros opcionales
     * @return       -> devuelve un objeto json
    */
    @GetMapping
    @PreAuthorize(
        "hasRole('ADMIN') or " +
        "(hasRole('ENCARGADO_SUCURSAL') and #filtro.sucursalId() != null and @authz.esEncargadoDeSucursal(#filtro.sucursalId())) or " +
        "(hasRole('CAPITAN') and #filtro.equipoId() != null and @authz.esCapitanDeEquipo(#filtro.equipoId()))"
    )
    public ResponseEntity<List<ReservaResponseDTO>> getAll(ReservaFiltro filtro) {
        return ResponseEntity.ok(reservaMapper.toResponseList(reservaService.search(filtro)));
    }

    /**
     * Realiza una busqueda completa, con filtro y paginado
     * @param filtro   -> filtro opcional 
     * @param pageable -> paginacion
     * @return         -> devuelve un objeto json
    */
    @GetMapping(params = "page")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<Page<ReservaResponseDTO>> getPage(
            ReservaFiltro filtro,
            @PageableDefault(size = 20, sort = "fechReserva", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(reservaService.search(filtro, pageable).map(reservaMapper::toResponse));
    }

    /**
     * Busca una reserva por su id 
     * @param id -> identificador de la reserva a buscar
     * @return   -> devuelve un objeto json
    */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esEncargadoDeReserva(#id) or @authz.esCapitanDeReserva(#id)")
    public ResponseEntity<ReservaResponseDTO> getById(@PathVariable Long id) {
        return ResponseEntity.ok(reservaMapper.toResponse(reservaService.findById(id)));
    }

    /**
     * Valida la disponibilidad de la cancha antes de realizar al reserva
     * @param canchaId   -> id de la cancha a reservar
     * @param fecha      -> fecha en la cual se quiere reservar
     * @param horaInicio -> la hora de inicio
     * @param horaFin    -> la hora de termino
     * @return           -> devuelve un objeto json
    */
    @GetMapping("/disponibilidad")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL', 'CAPITAN', 'PROFESOR_GRUPO')")
    public ResponseEntity<DisponibilidadDTO> getDisponibilidad(
            @RequestParam Long canchaId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin) {
        return ResponseEntity.ok(new DisponibilidadDTO(reservaService.isCanchaDisponible(canchaId, fecha, horaInicio, horaFin)));
    }

    /**
     * ======================================================
     * Método POST
     * =======================================================
    */

    /**
     * Creamos una reserva 
     * @param request -> datos necesarios para crear la reserva
     * @return        -> devuelve un objeto json
    */
    @PostMapping
    @PreAuthorize(
        "hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL') or " +
        "(hasRole('CAPITAN') and @authz.esCapitanDeEquipo(#request.equipoId()))"
    )
    public ResponseEntity<ReservaResponseDTO> create(@Valid @RequestBody ReservaCreateDTO request) {
        Reserva created = reservaService.create(request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(created.getId())
        .toUri();

        return ResponseEntity.created(location).body(reservaMapper.toResponse(created));
    }

    /**
     * ======================================================
     * Método PUT
     * =======================================================
    */

    /**
     * Actualiza una reserva buscado por su id
     * @param id      -> identificador de la reserva 
     * @param request -> datos opcionales 
     * @return        -> devuelve un objeto json
    */
    @PutMapping("/{id}")
    @PreAuthorize(
        "hasRole('ADMIN') or @authz.esEncargadoDeReserva(#id) or " +
        "(hasRole('CAPITAN') and @authz.esCapitanDeReserva(#id) and @authz.esCapitanDeEquipo(#request.equipoId()))"
    )
    public ResponseEntity<ReservaResponseDTO> update(@PathVariable Long id, @Valid @RequestBody ReservaUpdateDTO request) {
        return ResponseEntity.ok(reservaMapper.toResponse(reservaService.update(id, request)));
    }

    /**
     * Cambia el estado de una reserva 
     * @param id      -> identificador de la reserva
     * @param request -> dato de estado (ocupado, disponible, reservado, etc)
     * @return        -> devuelve un objeto json
    */
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esEncargadoDeReserva(#id)")
    public ResponseEntity<ReservaResponseDTO> patch(@PathVariable Long id, @Valid @RequestBody ReservaPatchDTO request) {
        return ResponseEntity.ok(reservaMapper.toResponse(reservaService.cambiarEstado(id, request.estado())));
    }

    /**
     * ======================================================
     * Método DELETE
     * =======================================================
    */

    /**
     * Eliminamos una reserva por su id
     * @param id -> identificador de la reserva
     * @return   -> devuelve un objeto json
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @authz.esEncargadoDeReserva(#id)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reservaService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * ======================================================
     * Método GET de estadistica
     * =======================================================
    */

    /**
     * genera una estadistica de conteo de reservas 
     * @return -> devuelve un conteo de reservas
    */
    @GetMapping("/estadisticas")
    @PreAuthorize("hasAnyRole('ADMIN', 'ENCARGADO_SUCURSAL')")
    public ResponseEntity<EstadisticasReservaDTO> getEstadisticas() {
        return ResponseEntity.ok(reservaService.getEstadisticas());
    }
}
