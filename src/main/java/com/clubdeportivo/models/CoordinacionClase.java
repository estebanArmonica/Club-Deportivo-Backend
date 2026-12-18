package com.clubdeportivo.models;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;

import java.time.LocalDateTime;

import com.clubdeportivo.enums.coordinacion.EstadoCoordinacion;
import com.clubdeportivo.enums.coordinacion.TipoCoordinacion;

import jakarta.persistence.Column;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "coordinacion_clase")
@EqualsAndHashCode(of = "id")
@AllArgsConstructor 
@NoArgsConstructor 
@Getter
@Setter 
@ToString(onlyExplicitlyIncluded = true)
@Builder
public class CoordinacionClase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_coordinacion")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_grupo", nullable = false)
    private Grupo grupo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_alumno")
    private Alumno alumno;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_profesor", nullable = false)
    private Usuario profesor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_encargado")
    private Usuario encargado;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false, length = 30)
    private TipoCoordinacion tipo;

    @Column(name = "asunto", nullable = false, length = 120)
    private String asunto;

    @Column(name = "mensaje", nullable = false, columnDefinition = "TEXT")
    private String mensaje;

    @Column(name = "respuesta_encargado", columnDefinition = "TEXT")
    private String respuestaEncargado;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 25)
    @Builder.Default
    private EstadoCoordinacion estado = EstadoCoordinacion.PENDIENTE;

    @Column(name = "fech_creacion", nullable = false, updatable = false)
    private LocalDateTime fechCreacion;

    @Column(name = "fech_respuesta")
    private LocalDateTime fechRespuesta;
}
