package com.clubdeportivo.services.user.utils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.user.UsuarioCreateDTO;
import com.clubdeportivo.dtos.user.UsuarioFiltro;
import com.clubdeportivo.dtos.user.UsuarioPasswordDTO;
import com.clubdeportivo.dtos.user.UsuarioUpdateDTO;
import com.clubdeportivo.errors.BusinessRuleException;
import com.clubdeportivo.errors.ConflictException;
import com.clubdeportivo.errors.ResourceNotFoundException;
import com.clubdeportivo.models.Club;
import com.clubdeportivo.models.Rol;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IClubRepository;
import com.clubdeportivo.repositories.IRolRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.services.user.IUsuarioService;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j 
@Service 
@Transactional 
@RequiredArgsConstructor 
public class UsuarioServiceImpl implements IUsuarioService {
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");

    private final IUsuarioRepository usuarioRepository;
    private final IClubRepository clubRepository;
    private final IRolRepository rolRepository;
    private final PasswordEncoder passwordEncoder;

    // ---------------- Helpers privados ----------------
    private String normalizarEmail(String email) {
        return email.trim().toLowerCase();
    }

    // ---------------- CRUD ----------------
    @Override
    public Usuario create(UsuarioCreateDTO req) {
        String email = normalizarEmail(req.email());
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Ya existe un usuario con el email: " + email);
        }

        LocalDateTime ahora = LocalDateTime.now(ZONA);
        Usuario usuario = Usuario.builder()
            .email(email)
            .password(passwordEncoder.encode(req.password()))
            .nombre(req.nombre().trim())
            .apellido(req.apellido().trim())
            .telefono(req.telefono().trim())
            .fechNacimiento(req.fechNacimiento())
            .isActive(true)                              // siempre nace activo
            .createdAt(ahora)
            .updatedAt(ahora)
        .build();                                    // sin roles ni clubes: se asignan aparte

        Usuario saved = usuarioRepository.save(usuario);
        log.info("Usuario creado con id {}", saved.getId());
        return saved;
    }

    @Override
    public Usuario update(Long id, UsuarioUpdateDTO req) {
        Usuario existente = findById(id);
        String email = normalizarEmail(req.email());

        if (usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ConflictException("Ya existe otro usuario con el email: " + email);
        }

        existente.setEmail(email);
        existente.setNombre(req.nombre().trim());
        existente.setApellido(req.apellido().trim());
        existente.setTelefono(req.telefono().trim());
        existente.setFechNacimiento(req.fechNacimiento());
        existente.setUpdatedAt(LocalDateTime.now(ZONA));

        return usuarioRepository.save(existente);
    }

    @Override
    public Usuario cambiarActivo(Long id, boolean activo) {
        Usuario usuario = findById(id);
        usuario.setIsActive(activo);
        usuario.setUpdatedAt(LocalDateTime.now(ZONA));
        return usuarioRepository.save(usuario);
    }

    @Override
    public void changePassword(Long id, UsuarioPasswordDTO req) {
        Usuario usuario = findById(id);

        if (!passwordEncoder.matches(req.passwordActual(), usuario.getPassword())) {
            throw new BusinessRuleException("La contraseña actual es incorrecta");
        }
        if (passwordEncoder.matches(req.passwordNueva(), usuario.getPassword())) {
            throw new BusinessRuleException("La nueva contraseña debe ser distinta de la actual");
        }

        usuario.setPassword(passwordEncoder.encode(req.passwordNueva()));
        usuario.setUpdatedAt(LocalDateTime.now(ZONA));
        usuarioRepository.save(usuario);
        log.info("Contraseña cambiada para el usuario {}", id);
    }

    @Override
    public Usuario asignarRoles(Long id, Set<Long> rolesIds) {
        Usuario usuario = findById(id);

        List<Rol> roles = rolRepository.findAllById(rolesIds);
        if (roles.size() != rolesIds.size()) {
            Set<Long> encontrados = roles.stream().map(Rol::getId).collect(Collectors.toSet());
            Set<Long> faltantes = new HashSet<>(rolesIds);
            faltantes.removeAll(encontrados);
            throw new ResourceNotFoundException("Rol no encontrado con ID: " + faltantes);
        }

        usuario.setRoles(new HashSet<>(roles));
        usuario.setUpdatedAt(LocalDateTime.now(ZONA));
        return usuarioRepository.save(usuario);
    }

    @Override
    public Usuario asignarClubes(Long id, Set<Long> clubesIds) {
        Usuario usuario = findById(id);

        List<Club> clubes = clubRepository.findAllById(clubesIds);
        if (clubes.size() != clubesIds.size()) {
            Set<Long> encontrados = clubes.stream().map(Club::getId).collect(Collectors.toSet());
            Set<Long> faltantes = new HashSet<>(clubesIds);
            faltantes.removeAll(encontrados);
            throw new ResourceNotFoundException("Club no encontrado con ID: " + faltantes);
        }
        if (clubes.stream().anyMatch(c -> !Boolean.TRUE.equals(c.getActivo()))) {
            throw new BusinessRuleException("No se puede asignar un club inactivo");
        }

        usuario.setClubes(new HashSet<>(clubes));
        usuario.setUpdatedAt(LocalDateTime.now(ZONA));
        return usuarioRepository.save(usuario);
    }

    @Override
    public void delete(Long id) {
        Usuario usuario = findById(id);
        if (Boolean.TRUE.equals(usuario.getIsActive())) {
            usuario.setIsActive(false);
            usuario.setUpdatedAt(LocalDateTime.now(ZONA));
            usuarioRepository.save(usuario);
        }
    }

    // ---------------- Búsquedas ----------------
    @Override
    @Transactional(readOnly = true)
    public Usuario findById(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Usuario> findByEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(normalizarEmail(email));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByEmail(String email) {
        return usuarioRepository.existsByEmailIgnoreCase(normalizarEmail(email));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Usuario> search(UsuarioFiltro f, Pageable pageable) {
        Specification<Usuario> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.activo() != null) {
                p.add(cb.equal(root.get("isActive"), f.activo()));
            }
            if (f.nombre() != null && !f.nombre().isBlank()) {
                String like = "%" + f.nombre().trim().toLowerCase() + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.get("nombre")), like),
                        cb.like(cb.lower(root.get("apellido")), like)));
            }
            if (f.email() != null && !f.email().isBlank()) {
                p.add(cb.like(cb.lower(root.get("email")), "%" + f.email().trim().toLowerCase() + "%"));
            }
            // Un usuario tiene un rol o club dado una sola vez: el join no duplica filas
            if (f.rolId() != null) {
                p.add(cb.equal(root.join("roles").get("id"), f.rolId()));
            }
            if (f.clubId() != null) {
                p.add(cb.equal(root.join("clubes").get("id"), f.clubId()));
            }
            return cb.and(p.toArray(new Predicate[0]));
        };

        return usuarioRepository.findAll(spec, pageable);
    }
}
