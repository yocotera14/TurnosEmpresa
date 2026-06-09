package com.example.turnosempresa.controller;

import com.example.turnosempresa.model.Turno; // Asegúrate de tener tu modelo Turno
import com.example.turnosempresa.service.TurnoService; // Asume que tienes este servicio
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController // Es crucial para devolver datos (JSON) y no una vista HTML
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserTurnoApiController {

    private final TurnoService turnoService;

    /**
     * Endpoint REST para obtener la lista de turnos del colaborador logueado.
     * Mapeado a: /api/user/turnos
     * @param authentication Contiene la información del usuario logueado (Empleado).
     * @return Una lista de objetos Turno en formato JSON.
     */
    @GetMapping("/turnos")
    public List<Turno> getMyShifts(Authentication authentication) {

        // Obtenemos el email/username del empleado logueado
        String userEmail = authentication.getName();

        // Lógica de negocio: Recuperar los turnos usando el servicio
        // Este método debe existir en tu TurnoService
        return turnoService.findTurnosByEmpleadoEmail(userEmail);

        // Si aún no tienes TurnoService listo, puedes retornar una lista vacía
        // temporalmente para eliminar el error 404:
        // return List.of();
    }
}