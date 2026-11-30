package com.clubdeportivo.dtos.user;

import java.util.Set;

import jakarta.validation.constraints.NotNull;

public record UsuarioRolesDTO(@NotNull Set<Long> rolesIds) {}
