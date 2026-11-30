package com.clubdeportivo.dtos.user;

public record UsuarioFiltro(Boolean activo, String nombre, String email, Long rolId, Long clubId) {}
