// RUTA: ACTUAL/web1/app_horarios/TurnosEmpresa/src/main/java/com/example/turnosempresa/model/Turno.java

package com.example.turnosempresa.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalTime; // Asegúrate de importar LocalTime
import com.fasterxml.jackson.annotation.JsonIgnore;


@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "turno_diario")
public class Turno {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empleado_id", nullable = false)
    private Empleado empleado;

    @Column(nullable = false)
    private LocalDate fechaTurno;

    @Column(name = "codigo_turno")
    private String codigoTurno;

    // --- CAMPOS DE DATOS SEMANALES (Existentes) ---
    private String saldo;
    private String tipo;
    private String bas;
    private String cond;

    // ==========================================================
    // --- NUEVOS CAMPOS PARA DETALLE DE SEGMENTO (Escalado) ---
    // ==========================================================

    @Column(name = "tipo_turno_detalle") // Para evitar colisión con 'tipo'
    private String tipoTurno; // (Ej: "VES 201" o "MAN 101")

    private String toma;
    private String deja;
    private String aplica;
    private String procede;

    @Column(name = "carrera_conducir")
    private String carreraConducir;

    private String origen;
    private String destino;

    @Column(name = "tren_continua_ref")
    private String trenContinuaRef;

    @Column(name = "ref_bandera")
    private String refBandera;

    @Column(name = "numero_carreras")
    private Integer numeroCarreras;

    @Column(columnDefinition = "TEXT")
    private String notas;

    // --- Horas Detalladas ---

    @Column(name = "hora_inicio_efectiva")
    private LocalTime horaInicioEfectiva;

    @Column(name = "hora_fin_efectiva")
    private LocalTime horaFinEfectiva;

    // Campos de 'revision_turnos.html' que faltaban
    @Column(name = "hora_inicio_real")
    private LocalTime horaInicioReal;

    @Column(name = "hora_fin_real")
    private LocalTime horaFinReal;

    @Column(name = "hora_break_inicio_efectiva")
    private LocalTime horaBreakInicioEfectiva;

    @Column(name = "hora_break_fin_efectiva")
    private LocalTime horaBreakFinEfectiva;

    @Column(name = "hora_salida_segmento")
    private LocalTime horaSalidaSegmento;

    @Column(name = "hora_llegada_segmento")
    private LocalTime horaLlegadaSegmento;
}