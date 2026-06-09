package com.example.turnosempresa.dto;

import java.util.List;

public class SemanaCodigosDTO {
    private Long empleadoId;
    private List<String> codigos;

    // Getters y Setters...
    public Long getEmpleadoId() { return empleadoId; }
    public void setEmpleadoId(Long empleadoId) { this.empleadoId = empleadoId; }
    public List<String> getCodigos() { return codigos; }
    public void setCodigos(List<String> codigos) { this.codigos = codigos; }
}