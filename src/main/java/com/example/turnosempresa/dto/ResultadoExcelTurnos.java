package com.example.turnosempresa.dto;

public class ResultadoExcelTurnos {
    private String mensaje;
    private int registrosCargados;

    public ResultadoExcelTurnos(String mensaje, int registrosCargados) {
        this.mensaje = mensaje;
        this.registrosCargados = registrosCargados;
    }

    public String getMensaje() {
        return mensaje;
    }

    public int getRegistrosCargados() {
        return registrosCargados;
    }
}
