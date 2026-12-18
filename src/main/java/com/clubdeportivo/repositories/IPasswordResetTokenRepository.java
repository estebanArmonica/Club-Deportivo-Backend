package com.clubdeportivo.repositories;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.clubdeportivo.models.PasswordResetToken;

public interface IPasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByTokenHash(String hash);

    @Modifying
    @Query("UPDATE PasswordResetToken t SET t.usadoEn = :ahora WHERE t.usuario.id = :uid AND t.usadoEn IS NULL")
    void invalidarPendientes(@Param("uid") Long usuarioId, @Param("ahora") Instant ahora);

    @Modifying
    @Query("DELETE FROM PasswordResetToken t WHERE t.expiraEn < :corte")
    void borrarAntiguos(@Param("corte") Instant corte);
}
