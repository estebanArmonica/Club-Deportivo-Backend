package com.clubdeportivo.dtos.user;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

public record UsuarioResponseDTO(
    Long id, String email, String nombre, String apellido, String telefono,
    LocalDate fechNacimiento, Boolean activo, LocalDateTime createdAt,
    Set<RolDTO> roles, Set<Long> clubesIds
) {}
