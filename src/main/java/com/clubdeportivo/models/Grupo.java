package com.clubdeportivo.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalTime;

import com.clubdeportivo.enums.pago.ModalidadCobro;

@Data
@Entity
@Table(name = "grupo")
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Grupo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_grupo")
    private Long id;

    @Column(name = "nombre", length = 50, nullable = false)
    private String nombre;

    @Column(name = "dias_semana", length = 60, nullable = false)
    private String diasSemana;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Column(name = "capacidad_max", nullable = false)
    private int capacidadMax;

    @Column(name = "precio_por_clase", precision = 10, scale = 2, nullable = false)
    private BigDecimal precioPorClase;

    @Column(name = "activo", nullable = false)
    @Builder.Default
    private Boolean activo = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_cate", nullable = false)
    private Categoria cate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_sucursal", nullable = false)
    private Sucursal sucursal;

    @Enumerated(EnumType.STRING)
    @Column(name = "modalidad_cobro", nullable = false, length = 25)
    @Builder.Default
    private ModalidadCobro modalidadCobro = ModalidadCobro.POR_CLASE_MENSUAL;

    // solo en caso de que sea mensualidad fija aplica esta columna (queda opcinal)
    @Column(name = "monto_mensual")
    private Integer montoMensual;
}
