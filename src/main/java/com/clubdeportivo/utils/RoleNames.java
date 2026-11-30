package com.clubdeportivo.utils;

import java.util.Collection;
import java.util.List;

import com.clubdeportivo.models.Rol;

public final class RoleNames {
    private RoleNames() {}

    public static String asAuthority(String tipoRol) {
        return tipoRol.startsWith("ROLE_") ? tipoRol : "ROLE_" + tipoRol;
    }

    public static List<String> authorities(Collection<Rol> roles) {
        return roles.stream().map(r -> asAuthority(r.getTipoRol())).sorted().toList();
    }
}
