package com.clubdeportivo.mappers.usuario;

import org.springframework.stereotype.Component;

import com.clubdeportivo.dtos.user.RolDTO;
import com.clubdeportivo.dtos.user.UsuarioResponseDTO;
import com.clubdeportivo.models.Club;
import com.clubdeportivo.models.Usuario;

import java.util.stream.Collectors;

@Component 
public class UsuarioMapper {
    public UsuarioResponseDTO toResponse(Usuario u) {
        return new UsuarioResponseDTO(
            u.getId(), u.getEmail(), u.getNombre(), u.getApellido(), u.getTelefono(),
            u.getFechNacimiento(), u.getIsActive(), u.getCreatedAt(),
            u.getRoles().stream()
                    .map(r -> new RolDTO(r.getId(), r.getTipoRol()))
                    .collect(Collectors.toSet()),
            u.getClubes().stream().map(Club::getId).collect(Collectors.toSet())
        );
    }
}
