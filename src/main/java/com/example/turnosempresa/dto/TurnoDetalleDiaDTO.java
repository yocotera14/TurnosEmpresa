package com.example.turnosempresa.dto;

import java.time.LocalTime;

public class TurnoDetalleDiaDTO {

    // ==========================================================
    // DATOS DE TURNO (Repetitivos en el Excel)
    // ==========================================================
    private String codigoTurno;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private LocalTime horaBreakInicio;
    private LocalTime horaBreakFin;

    // ==========================================================
    // DETALLE DE CARRERA (Varían por Segmento)
    // ==========================================================
    private String toma;
    private String deja;
    private String aplica;
    private String procede;
    private String carreraConducir;
    private String origen;
    private String destino;
    private LocalTime horaSalidaSegmento;
    private LocalTime horaLlegadaSegmento;
    private String trenContinuaRef;
    private String tipoRef;
    private String refBandera;
    private Integer numeroCarreras;
    private String notas;

    // ==========================================================
    // CONSTRUCTOR VACÍO (Necesario para Spring y Thymeleaf)
    // ==========================================================
    public TurnoDetalleDiaDTO() {
    }

    // ==========================================================
    // GETTERS Y SETTERS
    // ==========================================================

    // DATOS DE TURNO
    public String getCodigoTurno() { return codigoTurno; }
    public void setCodigoTurno(String codigoTurno) { this.codigoTurno = codigoTurno; }

    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }

    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }

    public LocalTime getHoraBreakInicio() { return horaBreakInicio; }
    public void setHoraBreakInicio(LocalTime horaBreakInicio) { this.horaBreakInicio = horaBreakInicio; }

    public LocalTime getHoraBreakFin() { return horaBreakFin; }
    public void setHoraBreakFin(LocalTime horaBreakFin) { this.horaBreakFin = horaBreakFin; }

    // DETALLE DE CARRERA
    public String getToma() { return toma; }
    public void setToma(String toma) { this.toma = toma; }

    public String getDeja() { return deja; }
    public void setDeja(String deja) { this.deja = deja; }

    public String getAplica() { return aplica; }
    public void setAplica(String aplica) { this.aplica = aplica; }

    public String getProcede() { return procede; }
    public void setProcede(String procede) { this.procede = procede; }

    public String getCarreraConducir() { return carreraConducir; }
    public void setCarreraConducir(String carreraConducir) { this.carreraConducir = carreraConducir; }

    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }

    public String getDestino() { return destino; }
    public void setDestino(String destino) { this.destino = destino; }

    public LocalTime getHoraSalidaSegmento() { return horaSalidaSegmento; }
    public void setHoraSalidaSegmento(LocalTime horaSalidaSegmento) { this.horaSalidaSegmento = horaSalidaSegmento; }

    public LocalTime getHoraLlegadaSegmento() { return horaLlegadaSegmento; }
    public void setHoraLlegadaSegmento(LocalTime horaLlegadaSegmento) { this.horaLlegadaSegmento = horaLlegadaSegmento; }

    public String getTrenContinuaRef() { return trenContinuaRef; }
    public void setTrenContinuaRef(String trenContinuaRef) { this.trenContinuaRef = trenContinuaRef; }

    public String getTipoRef() { return tipoRef; }
    public void setTipoRef(String tipoRef) { this.tipoRef = tipoRef; }

    public String getRefBandera() { return refBandera; }
    public void setRefBandera(String refBandera) { this.refBandera = refBandera; }

    public Integer getNumeroCarreras() { return numeroCarreras; }
    public void setNumeroCarreras(Integer numeroCarreras) { this.numeroCarreras = numeroCarreras; }

    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }
}