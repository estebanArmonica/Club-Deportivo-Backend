package com.clubdeportivo.security;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.Date;

import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtGenerador {
    private static final String ISSUER = "CLUB-DEPORTIVO";
    private static final String AUDIENCE = "CLUB-API";

    private final SecurityContants constants;
    
    public String generateAccessToken(String email, String nombre, List<String> roles) {
        Date now = new Date();
        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(email)
            .claim("nombre", nombre)
            .claim("roles", roles)
            .claim("type", "access")
            .issuer(ISSUER)
            .audience().add(AUDIENCE).and()
            .issuedAt(now)
            .expiration(new Date(now.getTime() + constants.getJwtExpiration()))
            .signWith(constants.getJwtSigningKey(), Jwts.SIG.HS256)
        .compact();
    }

    /**
     * Realiza la verificación de la firma del token, el emisor, audencia y el tipo
     * @param token -> token a verificar 
     * @return      -> devuelve una verificación del token de su firma
    */
    public Optional<Claims> parseAccessToken(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(constants.getJwtSigningKey())
                .requireIssuer(ISSUER)
                .requireAudience(AUDIENCE)
                .build()
                .parseSignedClaims(token)
            .getPayload();

            return "access".equals(claims.get("type", String.class))
                ? Optional.of(claims)
            : Optional.empty();
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Token rechazado: {}", e.getClass().getSimpleName());   // sin datos del token
            return Optional.empty();
        }
    }

    public long getAccessTtlSeconds() {
        return constants.getJwtExpiration() / 1000;
    }
}
