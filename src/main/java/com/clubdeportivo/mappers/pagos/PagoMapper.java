package com.clubdeportivo.mappers.pagos;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.pago.PagoResponseDTO;
import com.clubdeportivo.models.Pago;

import java.util.List;

@Component
public class PagoMapper {
    public PagoResponseDTO toResponse(Pago p) {
        return new PagoResponseDTO(
            p.getId(), 
            p.getMonto(), 
            p.getFechPago(), 
            p.getMetodoPago(),
            p.getEstado(), 
            p.getObservaciones(),
            p.getInscripcion() != null ? p.getInscripcion().getId() : null,
            p.getPeriodoDesde(),
            p.getPeriodoHasta(),
            p.getTipo()
        );
    }

    public List<PagoResponseDTO> toResponseList(List<Pago> pagos) {
        return pagos.stream().map(this::toResponse).toList();
    }    
}
