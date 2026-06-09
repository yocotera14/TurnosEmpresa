package com.example.turnosempresa.dto;

import com.example.turnosempresa.model.Turno;
import lombok.Data; // Asumiendo que usas Lombok
import java.time.LocalTime;

// DTO para transferir de forma segura los detalles de un segmento (Turno) a la vista
@Data
public class TurnoSegmentoDTO {

    // Campos principales del segmento
    private String codigoTurno;
    private String toma;
    private String deja;
    private String aplica;
    private String procede;
    private String carreraConducir;
    private String origen;
    private String destino;
    private String notas;

    // ✅ CAMPO AÑADIDO: Se usa para transportar la BASE (VES/BAY) de turnos simples
    private String tipoTurno;

    // Campos de hora
    private LocalTime horaInicioEfectiva;
    private LocalTime horaFinEfectiva;
    private LocalTime horaSalidaSegmento;
    private LocalTime horaLlegadaSegmento;
    private LocalTime horaBreakInicioEfectiva;
    private LocalTime horaBreakFinEfectiva;

    // Constructor para mapear desde la Entidad Turno
    public TurnoSegmentoDTO(Turno turno) {
        this.codigoTurno = turno.getCodigoTurno();
        this.toma = turno.getToma();
        this.deja = turno.getDeja();
        this.aplica = turno.getAplica();
        this.procede = turno.getProcede();
        this.carreraConducir = turno.getCarreraConducir();
        this.origen = turno.getOrigen();
        this.destino = turno.getDestino();
        this.notas = turno.getNotas();

        // Mapeo inicial de los campos directos de la entidad
        this.tipoTurno = turno.getTipoTurno();

        this.horaInicioEfectiva = turno.getHoraInicioEfectiva();
        this.horaFinEfectiva = turno.getHoraFinEfectiva();
        this.horaSalidaSegmento = turno.getHoraSalidaSegmento();
        this.horaLlegadaSegmento = turno.getHoraLlegadaSegmento();
        this.horaBreakInicioEfectiva = turno.getHoraBreakInicioEfectiva();
        this.horaBreakFinEfectiva = turno.getHoraBreakFinEfectiva();
    }
}