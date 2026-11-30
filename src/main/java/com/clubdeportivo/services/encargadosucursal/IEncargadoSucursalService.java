package com.clubdeportivo.services.encargadosucursal;

import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalCreateDTO;
import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalFiltro;
import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalUpdateDTO;
import com.clubdeportivo.dtos.encargadosucursal.EstadisticasEncargadoSucursalDTO;
import com.clubdeportivo.models.EncargadoSucursal;

import java.util.List;

public interface IEncargadoSucursalService {
    EncargadoSucursal create(EncargadoSucursalCreateDTO request);
    EncargadoSucursal update(EncargadoSucursal.EncargadoSucursalId id, EncargadoSucursalUpdateDTO request);
    void deleteLogical(EncargadoSucursal.EncargadoSucursalId id);

    EncargadoSucursal findById(EncargadoSucursal.EncargadoSucursalId id);
    List<EncargadoSucursal> search(EncargadoSucursalFiltro filtro);

    EstadisticasEncargadoSucursalDTO getEstadisticas();
}
