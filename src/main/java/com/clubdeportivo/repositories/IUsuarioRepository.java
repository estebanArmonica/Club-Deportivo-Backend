package com.clubdeportivo.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.clubdeportivo.models.Usuario;

@Repository
public interface IUsuarioRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {
    Optional<Usuario> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    // CORREGIDA: LEFT JOIN FETCH para que un usuario sin roles también pueda iniciar sesión
    @Query("SELECT u FROM Usuario u LEFT JOIN FETCH u.roles WHERE lower(u.email) = lower(:email)")
    Optional<Usuario> findByEmailWithRoles(@Param("email") String email);
}
