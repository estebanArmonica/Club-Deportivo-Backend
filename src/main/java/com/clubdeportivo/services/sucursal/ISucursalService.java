package com.clubdeportivo.services.sucursal;

import com.clubdeportivo.dtos.sucursal.EstadisticasSucursalDTO;
import com.clubdeportivo.dtos.sucursal.SucursalFiltro;
import com.clubdeportivo.dtos.sucursal.SucursalRequestDTO;
import com.clubdeportivo.models.Sucursal;

import java.util.List;

public interface ISucursalService {
    Sucursal create(SucursalRequestDTO request);
    Sucursal update(Long id, SucursalRequestDTO request);
    void delete(Long id);

    Sucursal findById(Long id);
    List<Sucursal> search(SucursalFiltro filtro);

    EstadisticasSucursalDTO getEstadisticas();
}
