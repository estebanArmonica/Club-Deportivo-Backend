package com.clubdeportivo.components;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor 
public class Authz {
    private final EntityManager em;

    // querys
    private static final String MIS_GRUPOS = "(SELECT p.id.idGrupo FROM ProfesorGrupo p WHERE p.activo = true AND lower(p.user.email) = :email)";
    private static final String MIS_SUCURSALES = "(SELECT e.id.idSucursal FROM EncargadoSucursal e WHERE e.activo = true AND lower(e.user.email) = :email)";
 
    private boolean existe(String jpql, Long id) {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if(a == null || id == null) return false;
        return !em.createQuery(jpql, Long.class)
            .setParameter("id", id)
            .setParameter("email", a.getName().toLowerCase())
            .setMaxResults(1)
        .getResultList().isEmpty();
    }

    // identidades
    public boolean esElMismo(Long usuarioId) {
        return existe("SELECT u.id FROM Usuario u WHERE u.id = :id AND lower(u.email) = :email", usuarioId);
    }

    public boolean esApoderado(Long apoderadoId) {
        return existe("SELECT a.id FROM Apoderado a WHERE a.id = :id AND lower(a.usuario.email) = :email", apoderadoId);
    }

    public boolean esAlumno(Long alumnoId) {
        return existe("SELECT a.id FROM Alumno a WHERE a.id = :id AND lower(a.usuario.email) = :email", alumnoId);
    }

    public boolean esApoderadoDeAlumno(Long alumnoId) {
        return existe("SELECT a.id FROM Alumno a JOIN a.apoderados ap " +
                      "WHERE a.id = :id AND lower(ap.usuario.email) = :email", alumnoId
                    );
    }

    public boolean puedeVerAlumno(Long alumnoId) {
        return esAlumno(alumnoId) || esApoderadoDeAlumno(alumnoId);
    }

    // metodos por contexto de logica
    public boolean esProfesorDeGrupo(Long grupoId) {
        return existe("SELECT p.id.idGrupo FROM ProfesorGrupo p WHERE p.id.idGrupo = :id " +
                      "AND p.activo = true AND lower(p.user.email) = :email", grupoId);
    }

    public boolean esEncargadoDeSucursal(Long sucursalId) {
        return existe("SELECT e.id.idSucursal FROM EncargadoSucursal e WHERE e.id.idSucursal = :id " +
                      "AND e.activo = true AND lower(e.user.email) = :email", sucursalId);
    }

    public boolean esCapitanDeEquipo(Long equipoId) {
        return existe("SELECT e.id FROM Equipo e WHERE e.id = :id AND e.activo = true " +
                      "AND lower(e.user.email) = :email", equipoId);
    }

    // usando el id del recurso
    public boolean esCapitanDeReserva(Long reservaId) {
        return existe("SELECT r.id FROM Reserva r WHERE r.id = :id AND r.equipo.activo = true " +
                      "AND lower(r.equipo.user.email) = :email", reservaId);
    }
    
    public boolean esEncargadoDeReserva(Long reservaId) {
        return existe("SELECT r.id FROM Reserva r WHERE r.id = :id " +
                      "AND r.cancha.sucursal.id IN " + MIS_SUCURSALES, reservaId);
    }

    public boolean esProfesorDeClase(Long claseId) {
        return existe("SELECT c.id FROM Clase c WHERE c.id = :id AND c.grupo.id IN " + MIS_GRUPOS, claseId);
    }

    public boolean esProfesorDeAsistencia(Long asistenciaId) {
        return existe("SELECT a.id FROM Asistencia a WHERE a.id = :id " +
                      "AND a.clase.grupo.id IN " + MIS_GRUPOS, asistenciaId);
    }

    public boolean esEncargadoDePago(Long pagoId) {
        return existe("SELECT p.id FROM Pago p WHERE p.id = :id " +
                      "AND p.inscripcion.grupo.sucursal.id IN " + MIS_SUCURSALES, pagoId);
    }

    public boolean esEncargadoDeInscripcion(Long inscripcionId) {
        return existe("SELECT i.id FROM Inscripcion i WHERE i.id = :id " +
                      "AND i.grupo.sucursal.id IN " + MIS_SUCURSALES, inscripcionId);
    }

    public boolean esApoderadoDeInscripcion(Long inscripcionId) {
        return existe("SELECT i.id FROM Inscripcion i JOIN i.alumno.apoderados ap " +
                      "WHERE i.id = :id AND lower(ap.usuario.email) = :email", inscripcionId);
    }

    public boolean esEncargadoDeCoordinacion(Long id) {
        return existe("SELECT c.id FROM CoordinacionClase c WHERE c.id = :id " +
                    "AND c.grupo.sucursal.id IN " + MIS_SUCURSALES, id);
    }
    
    public boolean esProfesorDeCoordinacion(Long id) {
        return existe("SELECT c.id FROM CoordinacionClase c WHERE c.id = :id " +
                    "AND c.grupo.id IN " + MIS_GRUPOS, id);
    }
}
