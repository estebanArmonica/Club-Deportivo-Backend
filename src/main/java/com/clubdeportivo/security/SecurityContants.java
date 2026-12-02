package com.clubdeportivo.security;

import java.nio.charset.StandardCharsets;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.security.Keys;
import lombok.Getter;

@Component
public class SecurityContants {

    @Getter
    private final long jwtExpiration;
    private final SecretKey signingKey;

    public SecurityContants(@Value("${JWT_EXPIRATION}") long jwtExpiration, @Value("${JWT_FIRMA}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if(bytes.length < 32) {
            throw new IllegalStateException("JWT_FIRMA debe tener al menos 32 bytes");
        }

        this.jwtExpiration = jwtExpiration;
        this.signingKey    = Keys.hmacShaKeyFor(bytes);
    }

    public SecretKey getJwtSigningKey(){
        return signingKey;
    }
}
