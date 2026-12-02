package com.clubdeportivo.models;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.FetchType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashSet;
import java.util.Set;

@Data
@Entity
@Table(name = "apoderado")
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Apoderado {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_apoderado")
    private Long id;

    @Column(name = "nombre", nullable = false, length = 50)
    private String nombre;

    @Column(name = "apellido", nullable = false, length = 50)
    private String apellido;

    @Column(name = "rut", nullable = false, length = 12, unique = true)
    private String rut;

    @Column(name = "parentesco", nullable = false, length = 30)
    private String parentesco;

    @Column(name = "contacto", nullable = false, length = 20)
    private String contacto;

    // relacion con Alumnos (N:N)
    @ManyToMany(mappedBy = "apoderados", fetch = FetchType.LAZY)
    @Builder.Default
    private Set<Alumno> alumnos = new HashSet<>();

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario", unique = true, nullable = false)
    private Usuario usuario;
}
