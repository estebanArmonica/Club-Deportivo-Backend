package com.clubdeportivo.services.auth.utils;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.auth.AuthResponseDTO;
import com.clubdeportivo.dtos.auth.LoginRequest;
import com.clubdeportivo.dtos.user.UsuarioCreateDTO;
import com.clubdeportivo.models.RefreshToken;
import com.clubdeportivo.models.Rol;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IRolRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.security.JwtGenerador;
import com.clubdeportivo.security.RefreshTokenService;
import com.clubdeportivo.services.auth.IAuthService;
import com.clubdeportivo.services.user.IUsuarioService;
import com.clubdeportivo.utils.RoleNames;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements IAuthService {
    private static final String ROL_POR_DEFECTO = "ROLE_USER";   // ajusta al valor real de tu tabla rol
    private static final String CREDENCIALES_INVALIDAS = "Credenciales inválidas";
    
    private final AuthenticationManager authenticationManager;
    private final JwtGenerador jwtGenerador;
    private final IUsuarioService usuarioService;
    private final IUsuarioRepository usuarioRepository;
    private final IRolRepository rolRepository;
    private final RefreshTokenService refreshTokenService;


    @Override
    public AuthResponseDTO login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, req.password())
        );

        Usuario usuario = usuarioRepository.findByEmailWithRoles(email)
                .orElseThrow(() -> new BadCredentialsException(CREDENCIALES_INVALIDAS));
        
        log.info("Login correcto: {}", email);
        return emitir(usuario);
    }

    @Override
    public AuthResponseDTO register(UsuarioCreateDTO req) {
        Usuario creado = usuarioService.create(req);

        // El rol lo decide el servidor, nunca el cliente
        Rol rol = rolRepository.findByTipoRol(ROL_POR_DEFECTO)
                .orElseThrow(() -> new IllegalStateException("Falta el rol por defecto " + ROL_POR_DEFECTO + " en la base de datos"));
        
        Usuario conRol = usuarioService.asignarRoles(creado.getId(), Set.of(rol.getId()));

        log.info("Usuario registrado: {}", conRol.getEmail());
        return emitir(conRol);
    }

    @Override
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public AuthResponseDTO refresh(String refreshToken) {
        RefreshToken actual = refreshTokenService.validar(refreshToken);

        Usuario usuario = usuarioRepository.findByEmailWithRoles(actual.getUsuario().getEmail())
                .orElseThrow(() -> new BadCredentialsException(CREDENCIALES_INVALIDAS));

        if (!Boolean.TRUE.equals(usuario.getIsActive())) {
            refreshTokenService.revocarTodos(usuario.getId());
            throw new BadCredentialsException(CREDENCIALES_INVALIDAS);
        }

        refreshTokenService.revocar(actual);   // rotación: cada refresh token se usa una sola vez
        return emitir(usuario);
    }

    @Override
    public void logout(String refreshToken) {
        refreshTokenService.revocar(refreshToken);
    }

    // helper
    private AuthResponseDTO emitir(Usuario u) {
        List<String> roles = RoleNames.authorities(u.getRoles());

        // Mismos argumentos que ya usabas con generateToken(String, String, List<String>)
        String access = jwtGenerador.generateToken(u.getEmail(), u.getEmail(), roles);
        String refresh = refreshTokenService.crear(u);

        long expiresIn = Duration.between(
                Instant.now(), jwtGenerador.getExpirationDateFromToken(access).toInstant()).getSeconds();

        return new AuthResponseDTO(access, refresh, "Bearer", expiresIn,
                u.getNombre() + " " + u.getApellido(), u.getEmail(), roles);
    }
    
}
