// Archivo: PlanificacionSemanalDTO.java (En el paquete .dto)

package com.example.turnosempresa.dto;

import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.model.Turno;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import lombok.Data; // o usar Getters/Setters

@Data
public class PlanificacionSemanalDTO {
    // Lista de empleados de la BD (para las filas)
    private List<Empleado> empleados;

    // Lista completa de objetos Turno que se generarían, AÚN NO GUARDADOS
    private List<Turno> turnosPreview;

    // Mensajes de la previsualización
    private String mensaje;
    private int registrosTotal;
    private List<String> filasSaltadas;
    private LocalDate fechaInicio;
}