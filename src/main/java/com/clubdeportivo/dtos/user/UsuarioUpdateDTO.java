package com.clubdeportivo.dtos.user;

import lombok.Data;

@Data 
public class UsuarioUpdateDTO {
    private String nombre;
    private String apellido;
    private String email;
    private Boolean activo;
}
