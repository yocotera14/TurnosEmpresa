package com.example.turnosempresa.model;

import java.util.List;

public class ResultadoExcelTurnos {
    private boolean exito;
    private String mensaje;
    private int cantidadTurnos;
    private List<Turno> turnos;

    public boolean isExito() { return exito; }
    public void setExito(boolean exito) { this.exito = exito; }

    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }

    public int getCantidadTurnos() { return cantidadTurnos; }
    public void setCantidadTurnos(int cantidadTurnos) { this.cantidadTurnos = cantidadTurnos; }

    public List<Turno> getTurnos() { return turnos; }
    public void setTurnos(List<Turno> turnos) { this.turnos = turnos; }
}
