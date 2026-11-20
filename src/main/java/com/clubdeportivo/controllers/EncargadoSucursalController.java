package com.clubdeportivo.controllers;

import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalDTO;
import com.clubdeportivo.dtos.encargadosucursal.EstadisticasEncargadoSucursalDTO;
import com.clubdeportivo.models.EncargadoSucursal;
import com.clubdeportivo.models.Sucursal;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.ISucursalRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.services.encargadosucursal.IEncargadoSucursalService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("api/v1/encargado-sucursal")
@RequiredArgsConstructor
@Tag(name = "EncargadosSucursales", description = "Endpoints for Encargados Sucursales")
public class EncargadoSucursalController {
    private final IEncargadoSucursalService encargadoSucursalService;
    private final IUsuarioRepository usuarioRepository;
    private final ISucursalRepository sucursalRepository;

    /**
     * Crear una nueva asignación de encargado a sucursal
     */
    @PostMapping("/create-encargado")
    public ResponseEntity<EncargadoSucursal> create(@RequestBody EncargadoSucursalDTO dto) {
        
        // creamos una nueva entidad
        EncargadoSucursal encargado = new EncargadoSucursal();
        
        // campos necesarios para el DTO
        encargado.setTurno(dto.getTurno());
        encargado.setFechAsignacion(dto.getFechAsignacion() != null ? dto.getFechAsignacion() : LocalDate.now());
        encargado.setActivo(dto.getActivo() != null ? dto.getActivo() : true);

        // buscamos al usuario y la sucursal
        Usuario usuario = usuarioRepository.findById(dto.getIdUsuario())
            .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        
        Sucursal sucursal = sucursalRepository.findById(dto.getIdSucursal())
            .orElseThrow(() -> new RuntimeException("Sucursal no encontrada"));

        encargado.setUser(usuario);
        encargado.setSucursal(sucursal);

        // creamos la clave compuesta
        EncargadoSucursal.EncargadoSucursalId id = new EncargadoSucursal.EncargadoSucursalId(
            sucursal.getId(), usuario.getId()
        );

        encargado.setId(id);

        EncargadoSucursal created = encargadoSucursalService.create(encargado);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Actualizar una asignación existente
     */
    @PutMapping("/update-encargado/{idSucursal}/{idEncargado}")
    public ResponseEntity<EncargadoSucursal> update(@PathVariable Long idSucursal, @PathVariable Long idEncargado, @RequestBody EncargadoSucursalDTO dto) {
        EncargadoSucursal.EncargadoSucursalId id = new EncargadoSucursal.EncargadoSucursalId(idSucursal, idEncargado);

        EncargadoSucursal actualizado = new EncargadoSucursal();
        actualizado.setTurno(dto.getTurno());
        actualizado.setFechAsignacion(dto.getFechAsignacion());
        actualizado.setActivo(dto.getActivo());

        return ResponseEntity.ok(encargadoSucursalService.update(id, actualizado));
    }

    /**
     * Buscar asignación por ID
     */
    @GetMapping("/list-encargado/{idSucursal}/{idEncargado}")
    public ResponseEntity<EncargadoSucursal> getById(@PathVariable Long idSucursal, @PathVariable Long idEncargado) {
        var id = new EncargadoSucursal.EncargadoSucursalId(idSucursal, idEncargado);
        return ResponseEntity.ok(encargadoSucursalService.findByIdWithAllRelations(id));
    }

    /**
     * Listar todas las asignaciones
     */
    @GetMapping("/list-all")
    public ResponseEntity<List<EncargadoSucursal>> getAll() {
        return ResponseEntity.ok(encargadoSucursalService.findAllWithUsuarioAndSucursal());
    }

    /**
     * Listar asignaciones activas
     */
    @GetMapping("/activos")
    public ResponseEntity<List<EncargadoSucursal>> getActivos() {
        return ResponseEntity.ok(encargadoSucursalService.findActivosWithUsuarioAndSucursal());
    }

    /**
     * Buscar asignaciones por sucursal
     */
    @GetMapping("/sucursal/{sucursalId}")
    public ResponseEntity<List<EncargadoSucursal>> getBySucursal(@PathVariable Long sucursalId) {
        return ResponseEntity.ok(encargadoSucursalService.findActivosBySucursal(sucursalId));
    }

    /**
     * Buscar asignaciones por usuario (encargado)
     */
    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<List<EncargadoSucursal>> getByUsuario(@PathVariable Long usuarioId) {
        return ResponseEntity.ok(encargadoSucursalService.findActivosByUsuario(usuarioId));
    }

    /**
     * Buscar asignaciones por turno
     */
    @GetMapping("/turno/{turno}")
    public ResponseEntity<List<EncargadoSucursal>> getByTurno(@PathVariable String turno) {
        return ResponseEntity.ok(encargadoSucursalService.findByTurno(turno));
    }

    /**
     * Buscar asignaciones por sucursal y turno
     */
    @GetMapping("/sucursal/{sucursalId}/turno/{turno}")
    public ResponseEntity<List<EncargadoSucursal>> getBySucursalAndTurno(
            @PathVariable Long sucursalId,
            @PathVariable String turno) {
        return ResponseEntity.ok(encargadoSucursalService.findActivosBySucursalAndTurno(sucursalId, turno));
    }

    /**
     * Buscar asignaciones por club
     */
    @GetMapping("/club/{clubId}")
    public ResponseEntity<List<EncargadoSucursal>> getByClub(@PathVariable Long clubId) {
        return ResponseEntity.ok(encargadoSucursalService.findActivosByClub(clubId));
    }

    /**
     * Desactivar una asignación (borrado lógico)
     */
    @DeleteMapping("/delete-encargado/{idSucursal}/{idEncargado}")
    public ResponseEntity<Void> delete(@PathVariable Long idSucursal, @PathVariable Long idEncargado) {
        var id = new EncargadoSucursal.EncargadoSucursalId(idSucursal, idEncargado);
        encargadoSucursalService.deleteLogical(id);
        return ResponseEntity.noContent().build();
    }

    // ============================================================
    // VALIDACIONES
    // ============================================================

    /**
     * Verificar si una asignación existe
     */
    @GetMapping("/validar/{idSucursal}/{idEncargado}")
    public ResponseEntity<Boolean> existsById(@PathVariable Long idSucursal, @PathVariable Long idEncargado) {
        var id = new EncargadoSucursal.EncargadoSucursalId(idSucursal, idEncargado);
        return ResponseEntity.ok(encargadoSucursalService.existsById(id));
    }

    @GetMapping("/validar/{idSucursal}/{idEncargado}/activo")
    public ResponseEntity<Boolean> isActivo(@PathVariable Long idSucursal, @PathVariable Long idEncargado) {
        var id = new EncargadoSucursal.EncargadoSucursalId(idSucursal, idEncargado);
        return ResponseEntity.ok(encargadoSucursalService.isActivo(id));
    }

    /**
     * Verificar si un usuario ya está asignado a una sucursal con un turno específico
     */
    @GetMapping("/validar/asignacion")
    public ResponseEntity<Boolean> existsUsuarioAsignadoSucursalTurno(@RequestParam Long usuarioId, @RequestParam Long sucursalId, @RequestParam String turno) {
        return ResponseEntity.ok(encargadoSucursalService.existsUsuarioAsignadoSucursalTurno(usuarioId, sucursalId, turno));
    }

    // ============================================================
    // ESTADÍSTICAS
    // ============================================================

    /**
     * Obtener estadísticas de asignaciones
     */
    @GetMapping("/estadisticas")
    public ResponseEntity<EstadisticasEncargadoSucursalDTO> getEstadisticas() {
        return ResponseEntity.ok(encargadoSucursalService.getEstadisticas());
    }
}
