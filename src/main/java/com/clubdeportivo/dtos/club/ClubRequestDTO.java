package com.clubdeportivo.dtos.club;

import com.clubdeportivo.validators.Rut;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClubRequestDTO(
    @NotBlank 
    @Size(max = 35) 
    String nombre,
    
    @NotBlank @Rut String rut,
    
    @NotBlank 
    @Size(max = 20) 
    @Pattern(regexp = "^[0-9\\-\\s+]+$", message = "El teléfono solo puede contener números, guiones, espacios y +") 
    String telefono,
    
    @NotBlank 
    @Email 
    @Size(max = 100) 
    String email,
    
    @NotBlank 
    @Size(max = 100) 
    String direccion,
    
    Boolean activo
) {}
