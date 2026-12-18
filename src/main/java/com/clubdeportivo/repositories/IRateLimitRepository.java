package com.clubdeportivo.repositories;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.clubdeportivo.models.RateLimit;

public interface IRateLimitRepository extends JpaRepository<RateLimit, String> {
    @Modifying
    @Query(value = "INSERT INTO rate_limit (clave, intentos, ventana_inicio, bloqueado_hasta) " +
        "VALUES (:clave, 1, :ahora, NULL) " +
        "ON CONFLICT (clave) DO UPDATE SET " +
        " intentos = CASE WHEN rate_limit.ventana_inicio < :corte THEN 1 ELSE rate_limit.intentos + 1 END, " +
        " ventana_inicio = CASE WHEN rate_limit.ventana_inicio < :corte THEN :ahora ELSE rate_limit.ventana_inicio END",
        nativeQuery = true
    )
    void sumarIntento(@Param("clave") String clave, @Param("ahora") Instant ahora, @Param("corte") Instant corte);

    @Modifying
    @Query(value = "UPDATE rate_limit SET bloqueado_hasta = :hasta, intentos = 0, ventana_inicio = :ahora " +
        "WHERE clave = :clave AND intentos >= :max", nativeQuery = true
    )
    void bloquearSiExcede(@Param("clave") String clave, @Param("max") int max, @Param("hasta") Instant hasta, @Param("ahora") Instant ahora);

    @Modifying
    @Query("DELETE FROM RateLimit r WHERE r.clave = :clave")
    void borrar(@Param("clave") String clave);

    @Modifying
    @Query(
        "DELETE FROM RateLimit r WHERE (r.bloqueadoHasta IS NULL OR r.bloqueadoHasta < :ahora) " +
        "AND r.ventanaInicio < :corte"
    )
    void limpiar(@Param("ahora") Instant ahora, @Param("corte") Instant corte);
}
