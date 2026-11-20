package com.clubdeportivo.services.encargadosucursal.impl;

import com.clubdeportivo.dtos.encargadosucursal.EstadisticasEncargadoSucursalDTO;
import com.clubdeportivo.models.EncargadoSucursal;
import com.clubdeportivo.models.Sucursal;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IEncargadoSucursalRepository;
import com.clubdeportivo.repositories.ISucursalRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.services.encargadosucursal.IEncargadoSucursalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class EncargadoSucursalServiceImpl implements IEncargadoSucursalService {
    private final IEncargadoSucursalRepository encargadoSucursalRepository;
    private final IUsuarioRepository usuarioRepository;
    private final ISucursalRepository sucursalRepository;

    // validaciones privadas
    private void validarTurno(String turno) {
        if (turno == null || turno.trim().isEmpty()) {
            throw new RuntimeException("El turno es obligatorio");
        }

        String turnoLower = turno.toLowerCase();
        if (!turnoLower.equals("diurno") &&
                !turnoLower.equals("nocturno") &&
                !turnoLower.equals("completo")) {
            throw new RuntimeException("Turno no válido. Debe ser: diurno, nocturno o completo");
        }
    }

    private Usuario validarUsuario(Long usuarioId) {
        if (usuarioId == null) {
            throw new RuntimeException("La asignación debe tener un usuario (encargado) asociado");
        }

        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con ID: " + usuarioId));

        if (!usuario.getIsActive()) {
            throw new RuntimeException("No se puede asignar un usuario inactivo como encargado");
        }

        return usuario;
    }

    private Sucursal validarSucursal(Long sucursalId) {
        if (sucursalId == null) {
            throw new RuntimeException("La asignación debe tener una sucursal asociada");
        }

        Sucursal sucursal = sucursalRepository.findById(sucursalId)
                .orElseThrow(() -> new RuntimeException("Sucursal no encontrada con ID: " + sucursalId));

        if (!sucursal.getActivo()) {
            throw new RuntimeException("No se puede asignar un encargado a una sucursal inactiva");
        }

        return sucursal;
    }

    private void validarAsignacionUnica(Long usuarioId, Long sucursalId, String turno, EncargadoSucursal.EncargadoSucursalId idExcluir) {
        Long excluirSucursal = idExcluir != null ? idExcluir.getIdSucursal() : -1L;
        Long excluirEncargado = idExcluir != null ? idExcluir.getIdEncargado() : -1L;

        if (Boolean.TRUE.equals(encargadoSucursalRepository.existsUsuarioAsignadoSucursalTurno(
                usuarioId, sucursalId, turno, excluirSucursal, excluirEncargado))) {
            throw new RuntimeException("El usuario ya está asignado como encargado de esta sucursal en el turno " + turno);
        }

        if (Boolean.TRUE.equals(encargadoSucursalRepository.existsSucursalConEncargadoTurno(
                sucursalId, turno, excluirSucursal, excluirEncargado))) {
            throw new RuntimeException("La sucursal ya tiene un encargado activo para el turno " + turno);
        }
    }

    // crud logico
    @Override
    public EncargadoSucursal create(EncargadoSucursal encargadoSucursal) {
        validarTurno(encargadoSucursal.getTurno());

        Long usuarioId = encargadoSucursal.getUser() != null ? encargadoSucursal.getUser().getId() : null;
        Usuario usuario = validarUsuario(usuarioId);

        Long sucursalId = encargadoSucursal.getSucursal() != null ? encargadoSucursal.getSucursal().getId() : null;
        Sucursal sucursal = validarSucursal(sucursalId);

        // Si ya existe esa clave compuesta, no se puede crear otra
        EncargadoSucursal.EncargadoSucursalId id =
                new EncargadoSucursal.EncargadoSucursalId(sucursalId, usuarioId);
        if (encargadoSucursalRepository.existsById(id)) {
            throw new RuntimeException("Ya existe una asignación de este usuario a esta sucursal");
        }

        validarAsignacionUnica(usuarioId, sucursalId, encargadoSucursal.getTurno(), null);

        if (encargadoSucursal.getFechAsignacion() == null) {
            encargadoSucursal.setFechAsignacion(LocalDate.now());
        }

        encargadoSucursal.setId(id);
        encargadoSucursal.setUser(usuario);
        encargadoSucursal.setSucursal(sucursal);

        return encargadoSucursalRepository.save(encargadoSucursal);
    }

    @Override
    public EncargadoSucursal update(EncargadoSucursal.EncargadoSucursalId id, EncargadoSucursal encargadoActualizado) {
        EncargadoSucursal existente = encargadoSucursalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Asignación no encontrada con sucursal: " + id.getIdSucursal()
                                + " y encargado: " + id.getIdEncargado()));

        validarTurno(encargadoActualizado.getTurno());

        // Si queda activa, validar que no choque con otras asignaciones activas
        boolean quedaActivo = encargadoActualizado.getActivo() != null
                ? encargadoActualizado.getActivo()
                : existente.getActivo();

        if (quedaActivo) {
            validarAsignacionUnica(id.getIdEncargado(), id.getIdSucursal(),
                    encargadoActualizado.getTurno(), id);
        }

        existente.setTurno(encargadoActualizado.getTurno());

        if (encargadoActualizado.getFechAsignacion() != null) {
            existente.setFechAsignacion(encargadoActualizado.getFechAsignacion());
        }
        if (encargadoActualizado.getActivo() != null) {
            existente.setActivo(encargadoActualizado.getActivo());
        }

        return encargadoSucursalRepository.save(existente);
    }


    @Override
    public void deleteLogical(EncargadoSucursal.EncargadoSucursalId id) {
        EncargadoSucursal e = encargadoSucursalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Asignación no encontrada"));
        e.setActivo(false);
        encargadoSucursalRepository.save(e);
    }

    @Override
    public EncargadoSucursal findById(EncargadoSucursal.EncargadoSucursalId id) {
        return encargadoSucursalRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Asignación no encontrada"));
    }

    @Override
    public EncargadoSucursal findByIdWithUsuarioAndSucursal(EncargadoSucursal.EncargadoSucursalId id) {
        return encargadoSucursalRepository
                .findByIdWithUsuarioAndSucursal(id.getIdSucursal(), id.getIdEncargado())
                .orElseThrow(() -> new RuntimeException("Asignación no encontrada"));
    }

    @Override
    public EncargadoSucursal findByIdWithAllRelations(EncargadoSucursal.EncargadoSucursalId id) {
        return encargadoSucursalRepository
                .findByIdWithAllRelations(id.getIdSucursal(), id.getIdEncargado())
                .orElseThrow(() -> new RuntimeException("Asignación no encontrada"));
    }

    @Override
    public List<EncargadoSucursal> findAll() {
        return encargadoSucursalRepository.findAllByOrderByFechAsignacionDesc();
    }

    @Override
    public List<EncargadoSucursal> findAllWithUsuarioAndSucursal() {
        return encargadoSucursalRepository.findAllWithUsuarioAndSucursal();
    }

    @Override
    public List<EncargadoSucursal> findActivos() {
        return encargadoSucursalRepository.findByActivoTrueOrderByFechAsignacionDesc();
    }

    @Override
    public List<EncargadoSucursal> findActivosWithUsuarioAndSucursal() {
        return encargadoSucursalRepository.findAllActivosWithUsuarioAndSucursal();
    }

    @Override
    public List<EncargadoSucursal> findBySucursal(Long sucursalId) {
        return encargadoSucursalRepository.findBySucursalIdOrderByFechAsignacionDesc(sucursalId);
    }

    @Override
    public List<EncargadoSucursal> findActivosBySucursal(Long sucursalId) {
        return encargadoSucursalRepository.findActivosBySucursalId(sucursalId);
    }

    @Override
    public List<EncargadoSucursal> findByUsuario(Long usuarioId) {
        return encargadoSucursalRepository.findByUsuarioIdOrderByFechAsignacionDesc(usuarioId);
    }

    @Override
    public List<EncargadoSucursal> findActivosByUsuario(Long usuarioId) {
        return encargadoSucursalRepository.findActivosByUsuarioId(usuarioId);
    }

    @Override
    public List<EncargadoSucursal> findByTurno(String turno) {
        return encargadoSucursalRepository.findByTurno(turno);
    }

    @Override
    public List<EncargadoSucursal> findBySucursalAndTurno(Long sucursalId, String turno) {
        return encargadoSucursalRepository.findBySucursalIdAndTurno(sucursalId, turno);
    }

    @Override
    public List<EncargadoSucursal> findActivosBySucursalAndTurno(Long sucursalId, String turno) {
        return encargadoSucursalRepository.findActivosBySucursalIdAndTurno(sucursalId, turno);
    }

    @Override
    public List<EncargadoSucursal> findByClub(Long clubId) {
        return encargadoSucursalRepository.findByClubId(clubId);
    }

    @Override
    public List<EncargadoSucursal> findActivosByClub(Long clubId) {
        return encargadoSucursalRepository.findActivosByClubId(clubId);
    }

    // ============================================================
    // VALIDACIONES
    // ============================================================

    @Override
    public boolean existsById(EncargadoSucursal.EncargadoSucursalId id) {
        return encargadoSucursalRepository.existsById(id);
    }

    @Override
    public boolean isActivo(EncargadoSucursal.EncargadoSucursalId id) {
        Boolean activo = encargadoSucursalRepository.isRegistroActivo(id.getIdSucursal(), id.getIdEncargado());
        if (activo == null) {
            throw new RuntimeException("Asignación no encontrada");
        }
        return activo;
    }

    @Override
    public boolean existsUsuarioAsignadoSucursalTurno(Long usuarioId, Long sucursalId, String turno) {
        return encargadoSucursalRepository.existsUsuarioAsignadoSucursalTurno(usuarioId, sucursalId, turno, -1L, -1L);
    }

    // ============================================================
    // ESTADÍSTICAS
    // ============================================================

    @Override
    public EstadisticasEncargadoSucursalDTO getEstadisticas() {
        return EstadisticasEncargadoSucursalDTO.builder()
                .total(encargadoSucursalRepository.count())
                .activos(encargadoSucursalRepository.countRegistrosActivos())
                .inactivos(encargadoSucursalRepository.countRegistrosInactivos())
                .asignacionesPorTurno(encargadoSucursalRepository.countRegistrosByTurno())
                .asignacionesActivasPorTurno(encargadoSucursalRepository.countRegistrosActivosByTurno())
                .asignacionesPorSucursal(encargadoSucursalRepository.countRegistrosBySucursal())
                .asignacionesActivasPorSucursal(encargadoSucursalRepository.countRegistrosActivosBySucursal())
                .asignacionesPorUsuario(encargadoSucursalRepository.countRegistrosByUsuario())
                .asignacionesPorMes(encargadoSucursalRepository.countRegistrosByMes())
                .build();
    }
}
