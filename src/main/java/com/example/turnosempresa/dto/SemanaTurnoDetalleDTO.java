package com.example.turnosempresa.dto;

import java.util.List;

public class SemanaTurnoDetalleDTO {

    private Long empleadoId;

    // CLAVE: Lista de 7 objetos TurnoDetalleDiaDTO (Lunes a Domingo)
    private List<TurnoDetalleDiaDTO> detalles;

    // ==========================================================
    // Getters y Setters
    // ==========================================================

    public Long getEmpleadoId() {
        return empleadoId;
    }

    public void setEmpleadoId(Long empleadoId) {
        this.empleadoId = empleadoId;
    }

    public List<TurnoDetalleDiaDTO> getDetalles() {
        return detalles;
    }

    public void setDetalles(List<TurnoDetalleDiaDTO> detalles) {
        this.detalles = detalles;
    }
}