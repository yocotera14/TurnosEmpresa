package com.example.turnosempresa.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class TurnoSemanalDTO {
    // Propiedades para la vista
    private int semana;
    private int anio;

    // Días de la semana
    private String lun;
    private String mar;
    private String mie;
    private String jue;
    private String vie;
    private String sab;
    private String dom;
}