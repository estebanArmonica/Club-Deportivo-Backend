package com.clubdeportivo.dtos.user;

import jakarta.validation.constraints.NotNull;

public record UsuarioPatchDTO(@NotNull Boolean activo) {}
