
package com.example.turnosempresa.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalTime;

@Entity
@Table(name = "tipo_turno_definicion")
@Data
@NoArgsConstructor
public class TipoTurno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String codigo; // Ej: "MV", "SLC", "VAC"

    private String descripcion; // Ej: "Sin Licencia de condcir"

    private LocalTime horaInicio;

    private LocalTime horaFin;

    private String base; // Ej: "VES", "BAY"

    private boolean esDiaLibre = false; // True para "D", "VAC", "LIC", etc.
}