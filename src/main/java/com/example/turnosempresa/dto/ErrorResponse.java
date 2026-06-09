package com.example.turnosempresa.dto;

/**
 * DTO simple para enviar mensajes de error en un formato JSON estándar.
 * Usado por GlobalExceptionHandler.
 */
public record ErrorResponse(String message) {}