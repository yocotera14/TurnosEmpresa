package com.example.turnosempresa.model;

public class TurnoDetalle {

    private String codigoTurno;
    private String tipoTurno;
    private String origen;
    private String destino;
    private String horaInicioEfectiva;
    private String horaFinEfectiva;
    private String horaSalidaSegmento;
    private String horaLlegadaSegmento;

    // --- Getters y Setters ---
    public String getCodigoTurno() {
        return codigoTurno;
    }

    public void setCodigoTurno(String codigoTurno) {
        this.codigoTurno = codigoTurno;
    }

    public String getTipoTurno() {
        return tipoTurno;
    }

    public void setTipoTurno(String tipoTurno) {
        this.tipoTurno = tipoTurno;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public String getDestino() {
        return destino;
    }

    public void setDestino(String destino) {
        this.destino = destino;
    }

    public String getHoraInicioEfectiva() {
        return horaInicioEfectiva;
    }

    public void setHoraInicioEfectiva(String horaInicioEfectiva) {
        this.horaInicioEfectiva = horaInicioEfectiva;
    }

    public String getHoraFinEfectiva() {
        return horaFinEfectiva;
    }

    public void setHoraFinEfectiva(String horaFinEfectiva) {
        this.horaFinEfectiva = horaFinEfectiva;
    }

    public String getHoraSalidaSegmento() {
        return horaSalidaSegmento;
    }

    public void setHoraSalidaSegmento(String horaSalidaSegmento) {
        this.horaSalidaSegmento = horaSalidaSegmento;
    }

    public String getHoraLlegadaSegmento() {
        return horaLlegadaSegmento;
    }

    public void setHoraLlegadaSegmento(String horaLlegadaSegmento) {
        this.horaLlegadaSegmento = horaLlegadaSegmento;
    }
}
