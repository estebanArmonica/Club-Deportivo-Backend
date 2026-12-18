package com.clubdeportivo.models;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "rate_limit")
@AllArgsConstructor 
@NoArgsConstructor
@Getter
@Setter
public class RateLimit {
    @Id
    @Column(name = "clave", length = 320)
    private String clave;

    @Column(name = "intentos", nullable = false)
    private int intentos;

    @Column(name = "ventana_inicio", nullable = false)
    private Instant ventanaInicio;

    @Column(name = "bloqueado_hasta")
    private Instant bloqueadoHasta;
}
