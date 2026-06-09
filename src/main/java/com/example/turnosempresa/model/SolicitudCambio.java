package com.example.turnosempresa.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "solicitud_cambio")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SolicitudCambio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne // El empleado que solicita el cambio
    @JoinColumn(name = "empleado_id", nullable = true) // Permitir nulos para datos antiguos
    private Empleado empleado;

    @ManyToOne // El colega al que se le pide el cambio (Receptor)
    @JoinColumn(name = "colega_id", nullable = true) // Permitir nulos para datos antiguos
    private Empleado colega;

    private String tipoSolicitud;

    // Estado de la solicitud (PENDIENTE, ACEPTADA, RECHAZADA)
    private String estado;

    // Fecha de la semana/año del turno a cambiar
    private int semana;
    private int anio;

    // Fecha en que se realizó la solicitud
    private LocalDate fechaSolicitud;

    @Column(columnDefinition = "TEXT")
    private String detalles;

    // Se elimina 'turno_afectado_id' si ya no se usa, para evitar conflictos de FK.
}