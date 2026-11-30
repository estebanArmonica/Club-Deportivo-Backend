package com.clubdeportivo.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.models.RefreshToken;
import com.clubdeportivo.models.Usuario;
import com.clubdeportivo.repositories.IRefreshTokenRepository;
import com.clubdeportivo.repositories.IUsuarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    private static final Duration VIDA = Duration.ofDays(7);
    private static final ZoneId ZONA = ZoneId.of("America/Santiago");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String INVALIDO = "Refresh token inválido o expirado";

    private final IRefreshTokenRepository refreshTokenRepository;
    private final IUsuarioRepository usuarioRepository;

    @Transactional
    public String crear(Usuario usuario) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        refreshTokenRepository.save(RefreshToken.builder()
            .token(hash(token))
            .usuario(usuarioRepository.getReferenceById(usuario.getId()))
            .expiryDate(LocalDateTime.now(ZONA).plus(VIDA))
            .isRevoked(false)
            .build()
        );

        return token;
    }

    @Transactional(noRollbackFor = BadCredentialsException.class)
    public RefreshToken validar(String token) {
        RefreshToken guardado = refreshTokenRepository.findByToken(hash(token))
            .orElseThrow(() -> new BadCredentialsException(INVALIDO));
        
        // cierra todas las sessiones
        if (Boolean.TRUE.equals(guardado.getIsRevoked())) {
            log.warn("Reutilización de un refresh token revocado (usuario {})", guardado.getUsuario().getId());
            refreshTokenRepository.revokeAllByUsuarioId(guardado.getUsuario().getId());
            throw new BadCredentialsException(INVALIDO);
        }
        if (guardado.getExpiryDate().isBefore(LocalDateTime.now(ZONA))) {
            refreshTokenRepository.delete(guardado);
            throw new BadCredentialsException(INVALIDO);
        } 

        return guardado;
    }

    @Transactional
    public void revocar(RefreshToken token) {
        token.setIsRevoked(true);
        refreshTokenRepository.save(token);
    }

    /**
     * no falla si el token no existe 
     * @param token -> token si no existe
    */
    @Transactional
    public void revocar(String token) {
        refreshTokenRepository.findByToken(hash(token)).ifPresent(t -> t.setIsRevoked(true));
    }

    @Transactional
    public void revocarTodos(Long usuarioId) {
        refreshTokenRepository.revokeAllByUsuarioId(usuarioId);
    }

    @Scheduled(cron = "0 0 3 * * ?", zone = "America/Santiago")
    @Transactional
    public void limpiarVencidos() {
        refreshTokenRepository.deleteExpirados(LocalDateTime.now(ZONA));
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
