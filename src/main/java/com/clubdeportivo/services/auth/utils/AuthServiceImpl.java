package com.clubdeportivo.services.auth.utils;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.dtos.auth.AuthResponseDTO;
import com.clubdeportivo.dtos.auth.LoginRequest;
import com.clubdeportivo.dtos.auth.ResetPasswordRequest;
import com.clubdeportivo.dtos.user.UsuarioCreateDTO;
import com.clubdeportivo.mails.PasswordResetMailer;
import com.clubdeportivo.models.PasswordResetToken;
import com.clubdeportivo.models.RefreshToken;
import com.clubdeportivo.models.Rol;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IPasswordResetTokenRepository;
import com.clubdeportivo.repositories.IRolRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;
import com.clubdeportivo.security.JwtGenerador;
import com.clubdeportivo.security.RateLimitService;
import com.clubdeportivo.security.RefreshTokenService;
import com.clubdeportivo.services.auth.IAuthService;
import com.clubdeportivo.services.user.IUsuarioService;
import com.clubdeportivo.utils.RoleNames;
import com.clubdeportivo.utils.TokenHasher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements IAuthService {
    private static final String ROL_POR_DEFECTO = "ROLE_USER";   // ajusta al valor real de tu tabla rol
    private static final String CREDENCIALES_INVALIDAS = "Credenciales inválidas";
    private static final Duration VIDA_RESET = Duration.ofMinutes(30);
    
    private final AuthenticationManager authenticationManager;
    private final JwtGenerador jwtGenerador;
    private final IUsuarioService usuarioService;
    private final IUsuarioRepository usuarioRepository;
    private final IRolRepository rolRepository;
    private final RefreshTokenService refreshTokenService;
    private final PasswordResetMailer mailer;
    private final IPasswordResetTokenRepository resetRepo;
    private final PasswordEncoder passwordEncoder;
    private final RateLimitService rateLimit;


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

    @Override
    @Transactional
    public void solicitarReset(String emailRaw, String ip) {
        String email = emailRaw.trim().toLowerCase();
        String kIp = "forgot:ip:" + ip, kEmail = "forgot:email:" + email;

        rateLimit.verificar(kIp);
        rateLimit.verificar(kEmail);
        // Se cuenta cada solicitud, exista o no la cuenta: la respuesta no revela nada
        rateLimit.registrarIntento(kIp, 10, Duration.ofHours(1), Duration.ofHours(1));
        rateLimit.registrarIntento(kEmail, 3, Duration.ofHours(1), Duration.ofHours(1));

        usuarioRepository.findByEmailIgnoreCase(email)
            .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
            .ifPresent(u -> {
                resetRepo.invalidarPendientes(u.getId(), Instant.now());   // un solo enlace válido a la vez
                String token = TokenHasher.nuevoToken();
                resetRepo.save(PasswordResetToken.builder()
                    .tokenHash(TokenHasher.sha256(token))
                    .usuario(u)
                    .expiraEn(Instant.now().plus(VIDA_RESET))
                .build());
                mailer.enviarEnlace(u.getEmail(), u.getNombre(), token);
            }
        );
    }

    @Override
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public void restablecer(ResetPasswordRequest req) {
        PasswordResetToken t = resetRepo.findByTokenHash(TokenHasher.sha256(req.token()))
        .orElseThrow(() -> new BadCredentialsException("Enlace inválido o vencido"));

        Instant ahora = Instant.now();
        if (t.getUsadoEn() != null || t.getExpiraEn().isBefore(ahora)) {
            throw new BadCredentialsException("Enlace inválido o vencido");
        }

        Usuario u = t.getUsuario();
        if (!Boolean.TRUE.equals(u.getIsActive())) {
            throw new BadCredentialsException("Enlace inválido o vencido");
        }

        u.setPassword(passwordEncoder.encode(req.passwordNueva()));
        u.setUpdatedAt(LocalDateTime.now(ZoneId.of("America/Santiago")));
        usuarioRepository.save(u);

        resetRepo.invalidarPendientes(u.getId(), ahora);        // marca este y cualquier otro como usado
        refreshTokenService.revocarTodos(u.getId());            // cierra todas las sesiones abiertas
        mailer.avisarCambio(u.getEmail(), u.getNombre());
        log.info("Contraseña restablecida para el usuario {}", u.getId());
    }

    @Scheduled(cron = "0 45 3 * * ?", zone = "America/Santiago")
    @Transactional
    public void limpiarTokensReset() {
        resetRepo.borrarAntiguos(Instant.now().minus(Duration.ofDays(1)));
    }

    // helper
    private AuthResponseDTO emitir(Usuario u) {
        List<String> roles = RoleNames.authorities(u.getRoles());

        // Mismos argumentos que ya usabas con generateToken(String, String, List<String>)
        String access = jwtGenerador.generateAccessToken(u.getEmail(), u.getEmail(), roles);
        String refresh = refreshTokenService.crear(u);

        long expiresIn = jwtGenerador.getAccessTtlSeconds();

        return new AuthResponseDTO(access, refresh, "Bearer", expiresIn,
                u.getNombre() + " " + u.getApellido(), u.getEmail(), roles);
    }    
}
