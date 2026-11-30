package com.clubdeportivo.mappers.reserva;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.reserva.ReservaResponseDTO;
import com.clubdeportivo.models.Cancha;
import com.clubdeportivo.models.Equipo;
import com.clubdeportivo.models.Reserva;

import java.util.List;

@Component 
public class ReservaMapper {
    public ReservaResponseDTO toResponse(Reserva r) {
        Equipo e = r.getEquipo();
        Cancha c = r.getCancha();
        return new ReservaResponseDTO(
            r.getId(), r.getFechReserva(), r.getHoraReserva(), r.getHoraFin(),
            r.getEstado(), r.getObservaciones(), r.getFechCreacion(),
            e != null ? e.getId() : null, e != null ? e.getNombre() : null,
            c != null ? c.getId() : null, c != null ? c.getNombre() : null
        );
    }

    public List<ReservaResponseDTO> toResponseList(List<Reserva> reservas) {
        return reservas.stream().map(this::toResponse).toList();
    }
}
