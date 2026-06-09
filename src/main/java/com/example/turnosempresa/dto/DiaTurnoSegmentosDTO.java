package com.example.turnosempresa.dto;

import java.time.LocalDate;
import java.util.List;

public class DiaTurnoSegmentosDTO {

    // 🔴 Campo que enlaza con th:field="*{empleadoId}"
    private Long empleadoId;

    // 🔴 Campo que enlaza con th:field="*{fecha}"
    private LocalDate fecha;

    // 🔴 Lista que captura todos los segmentos de carrera del formulario
    //    En el HTML: name="segmentos[0].codigoTurno", name="segmentos[1].codigoTurno", etc.
    private List<TurnoDetalleDiaDTO> segmentos;

    // Constructor vacío (necesario para Spring/Thymeleaf)
    public DiaTurnoSegmentosDTO() {
    }

    // Getters y Setters (OBLIGATORIOS para que Spring pueda hacer el binding)

    public Long getEmpleadoId() {
        return empleadoId;
    }

    public void setEmpleadoId(Long empleadoId) {
        this.empleadoId = empleadoId;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public List<TurnoDetalleDiaDTO> getSegmentos() {
        return segmentos;
    }

    public void setSegmentos(List<TurnoDetalleDiaDTO> segmentos) {
        this.segmentos = segmentos;
    }
}