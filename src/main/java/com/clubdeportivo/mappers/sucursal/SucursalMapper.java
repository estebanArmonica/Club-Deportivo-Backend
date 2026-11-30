package com.clubdeportivo.mappers.sucursal;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.sucursal.SucursalOpcionDTO;
import com.clubdeportivo.dtos.sucursal.SucursalResponseDTO;
import com.clubdeportivo.models.Club;
import com.clubdeportivo.models.Sucursal;

import java.util.List;

@Component 
public class SucursalMapper {
    public SucursalResponseDTO toResponse(Sucursal s) {
        Club c = s.getClub();
        return new SucursalResponseDTO(
            s.getId(), s.getNombre(), s.getDireccion(), s.getTelefono(), s.getActivo(),
            c != null ? c.getId() : null, c != null ? c.getNombre() : null
        );
    }

    public List<SucursalResponseDTO> toResponseList(List<Sucursal> sucursales) {
        return sucursales.stream().map(this::toResponse).toList();
    }

    public List<SucursalOpcionDTO> toOpcionesList(List<Sucursal> sucursales) {
        return sucursales.stream().map(s -> new SucursalOpcionDTO(s.getId(), s.getNombre())).toList();
    }
}
