package com.clubdeportivo.security;

import java.time.Duration;
import java.time.Instant;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.clubdeportivo.errors.TooManyRequestsException;
import com.clubdeportivo.repositories.IRateLimitRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RateLimitService {
    private final IRateLimitRepository repo;

    /** Lanza 429 si la clave está bloqueada. */
    @Transactional(readOnly = true)
    public void verificar(String clave) {
        repo.findById(clave).ifPresent(r -> {
            Instant ahora = Instant.now();
            if (r.getBloqueadoHasta() != null && r.getBloqueadoHasta().isAfter(ahora)) {
                throw new TooManyRequestsException(Duration.between(ahora, r.getBloqueadoHasta()).toSeconds() + 1);
            }
        });
    }

    // REQUIRES_NEW: el intento queda guardado aunque la transacción del llamador se revierta
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrarIntento(String clave, int max, Duration ventana, Duration bloqueo) {
        Instant ahora = Instant.now();
        repo.sumarIntento(clave, ahora, ahora.minus(ventana));
        repo.bloquearSiExcede(clave, max, ahora.plus(bloqueo), ahora);
    }

    @Transactional
    public void limpiar(String clave) {
        repo.borrar(clave);
    }

    @Scheduled(cron = "0 30 3 * * ?", zone = "America/Santiago")
    @Transactional
    public void limpiarAntiguos() {
        Instant ahora = Instant.now();
        repo.limpiar(ahora, ahora.minus(Duration.ofDays(1)));
    }
}
