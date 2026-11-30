package com.clubdeportivo.security;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.utils.RoleNames;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final IUsuarioRepository userRepo;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        // buscamos por email en lugar de username
        Usuario user = userRepo.findByEmailWithRoles(email.trim())
            .orElseThrow(() -> new UsernameNotFoundException("usuario no encontrado"));

        /**
         * Lanza un UsernameNotFoundException -> que Spring lo convierte BadCredentials para no revelar
         * si la cuenta está desactivada
        */
        if(!Boolean.TRUE.equals(user.getIsActive())) {
            log.warn("Inteno de acceso a una cuenta desactivada: {}", user.getId());
            throw new UsernameNotFoundException("Usuario no encontrado");
        }
        
        return User.builder()
            .username(user.getEmail())
            .password(user.getPassword())
            .authorities(RoleNames.authorities(user.getRoles()).toArray(String[]::new))
        .build();
    }
}
