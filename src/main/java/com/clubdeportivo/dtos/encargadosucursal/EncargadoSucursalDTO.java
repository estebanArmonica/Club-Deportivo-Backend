package com.clubdeportivo.dtos.encargadosucursal;

import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data 
@Builder 
@AllArgsConstructor 
@NoArgsConstructor 
public class EncargadoSucursalDTO {
    private Long idUsuario;
    private Long idSucursal;
    private String turno;
    private LocalDate fechAsignacion;
    private Boolean activo;
}
