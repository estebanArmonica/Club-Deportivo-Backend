package com.clubdeportivo.services.user;

import java.util.Optional;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.clubdeportivo.dtos.user.UsuarioCreateDTO;
import com.clubdeportivo.dtos.user.UsuarioFiltro;
import com.clubdeportivo.dtos.user.UsuarioPasswordDTO;
import com.clubdeportivo.dtos.user.UsuarioUpdateDTO;
import com.clubdeportivo.models.Usuario;

public interface IUsuarioService {
    Usuario create(UsuarioCreateDTO request);
    Usuario update(Long id, UsuarioUpdateDTO request);
    Usuario cambiarActivo(Long id, boolean activo);
    void changePassword(Long id, UsuarioPasswordDTO request);
    Usuario asignarRoles(Long id, Set<Long> rolesIds);
    Usuario asignarClubes(Long id, Set<Long> clubesIds);
    void delete(Long id);

    Usuario findById(Long id);
    Page<Usuario> search(UsuarioFiltro filtro, Pageable pageable);

    // Se conservan por si tu autenticación los usa
    Optional<Usuario> findByEmail(String email);
    boolean existsByEmail(String email);
}