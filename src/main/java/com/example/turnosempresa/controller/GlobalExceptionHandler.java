package com.example.turnosempresa.controller; // O donde prefieras

import com.example.turnosempresa.dto.ErrorResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.server.ResponseStatusException;

@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Captura cualquier ResponseStatusException (que es lo que lanzamos manualmente)
     * y la convierte en un ErrorResponse DTO (JSON) que el frontend SÍ puede leer.
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleResponseStatusException(ResponseStatusException ex) {
        // Creamos nuestro DTO de error con el mensaje de la excepción (el 'reason')
        ErrorResponse errorResponse = new ErrorResponse(ex.getReason());

        // Devolvemos el DTO con el código de estado correcto (ej: 400 BAD_REQUEST)
        return new ResponseEntity<>(errorResponse, ex.getStatusCode());
    }
}