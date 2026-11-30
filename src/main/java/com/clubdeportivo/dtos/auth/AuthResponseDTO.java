package com.clubdeportivo.dtos.auth;

import java.util.List;

public record AuthResponseDTO(
    String token,
    String refreshToken,
    String type,
    long expiresIn,
    String nombre,
    String email,
    List<String> roles
) {}
