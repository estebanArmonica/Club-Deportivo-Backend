package com.clubdeportivo.services.pago;

import com.clubdeportivo.dtos.pago.CalculoMontoPagoDTO;
import com.clubdeportivo.dtos.pago.EstadisticasPagoDTO;
import com.clubdeportivo.dtos.pago.PagoCreateDTO;
import com.clubdeportivo.dtos.pago.PagoFiltro;
import com.clubdeportivo.dtos.pago.PagoUpdateDTO;
import com.clubdeportivo.dtos.pago.ResumenDiarioDTO;
import com.clubdeportivo.dtos.pago.TotalPagosDTO;
import com.clubdeportivo.models.Pago;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IPagoService {
    Pago create(PagoCreateDTO request);
    Pago update(Long id, PagoUpdateDTO request);
    Pago cambiarEstado(Long id, String nuevoEstado);
    void delete(Long id);

    Pago findById(Long id);
    List<Pago> search(PagoFiltro filtro);
    Page<Pago> search(PagoFiltro filtro, Pageable pageable);

    EstadisticasPagoDTO getEstadisticas();
    List<ResumenDiarioDTO> getResumenDiario(LocalDate desde, LocalDate hasta);
    TotalPagosDTO getTotal(String estado, LocalDate desde, LocalDate hasta);

    CalculoMontoPagoDTO calcularMontoSugerido(Long inscripcionId, Long apoderadoId, Integer cantidadClases);
}
