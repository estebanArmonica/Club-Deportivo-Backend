package com.clubdeportivo.mappers.encargadosucursal;

import java.util.List;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.encargadosucursal.EncargadoSucursalResponseDTO;
import com.clubdeportivo.models.EncargadoSucursal;
import com.clubdeportivo.models.Sucursal;
import com.clubdeportivo.models.Usuario;

@Component
public class EncargadoSucursalMapper {
    
    public EncargadoSucursalResponseDTO toResponse(EncargadoSucursal e) {
        Usuario u = e.getUser();
        Sucursal s = e.getSucursal();
        return new EncargadoSucursalResponseDTO(
            e.getId().getIdSucursal(), s != null ? s.getNombre() : null,
            e.getId().getIdEncargado(), u != null ? u.getNombre() + " " + u.getApellido() : null,
            e.getTurno(), e.getFechAsignacion(), e.getActivo()
        );
    }

    public List<EncargadoSucursalResponseDTO> toResponseList(List<EncargadoSucursal> lista) {
        return lista.stream().map(this::toResponse).toList();
    }
}
