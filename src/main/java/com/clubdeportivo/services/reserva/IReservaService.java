package com.clubdeportivo.services.reserva;

import com.clubdeportivo.dtos.reserva.EstadisticasReservaDTO;
import com.clubdeportivo.dtos.reserva.ReservaCreateDTO;
import com.clubdeportivo.dtos.reserva.ReservaFiltro;
import com.clubdeportivo.dtos.reserva.ReservaUpdateDTO;
import com.clubdeportivo.models.Reserva;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IReservaService {
    Reserva create(ReservaCreateDTO request);
    Reserva update(Long id, ReservaUpdateDTO request);
    Reserva cambiarEstado(Long id, String nuevoEstado);
    void delete(Long id);

    Reserva findById(Long id);
    List<Reserva> search(ReservaFiltro filtro);
    Page<Reserva> search(ReservaFiltro filtro, Pageable pageable);

    boolean isCanchaDisponible(Long canchaId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin);

    EstadisticasReservaDTO getEstadisticas();
}
