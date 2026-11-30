package com.clubdeportivo.dtos.user;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

public record UsuarioCreateDTO(
    @NotBlank @Size(max = 35) String nombre,
    @NotBlank @Size(max = 35) String apellido,
    @NotBlank @Email @Size(max = 200) String email,
    @NotBlank @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres") String password,
    @NotBlank @Size(max = 20) String telefono,
    @NotNull @Past(message = "La fecha de nacimiento debe ser pasada") LocalDate fechNacimiento
) {}
