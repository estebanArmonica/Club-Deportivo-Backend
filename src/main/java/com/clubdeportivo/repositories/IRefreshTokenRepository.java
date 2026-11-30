package com.clubdeportivo.repositories;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.clubdeportivo.models.RefreshToken;

@Repository
public interface IRefreshTokenRepository extends JpaRepository<RefreshToken, Long>{
    Optional<RefreshToken> findByToken(String token);
    
    @Modifying 
    @Query("UPDATE RefreshToken t SET t.isRevoked = true " +
           "WHERE t.usuario.id = :usuarioId AND t.isRevoked = false"
    )
    int revokeAllByUsuarioId(@Param("usuarioId") Long usuarioId);

    @Modifying 
    @Query("DELETE FROM RefreshToken t WHERE t.expiryDate < : ahora")
    int deleteExpirados(@Param("ahora") LocalDateTime ahora);
}
