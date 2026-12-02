package com.clubdeportivo.utils;

import java.util.Collection;
import java.util.List;

import com.clubdeportivo.models.Rol;
import com.clubdeportivo.models.Usuario;

public final class RoleNames {
    private RoleNames() {}

    public static String asAuthority(String tipoRol) {
        return tipoRol.startsWith("ROLE_") ? tipoRol : "ROLE_" + tipoRol;
    }

    public static List<String> authorities(Collection<Rol> roles) {
        return roles.stream().map(r -> asAuthority(r.getTipoRol())).sorted().toList();
    }

    public static boolean tiene(Usuario u, String rol) {
    return u.getRoles().stream().anyMatch(r -> asAuthority(r.getTipoRol()).equals(rol));
}
}
