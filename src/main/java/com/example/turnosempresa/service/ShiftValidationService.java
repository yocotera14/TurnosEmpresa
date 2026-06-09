// RUTA: ACTUAL/web1/app_horarios/TurnosEmpresa/src/main/java/com/example/turnosempresa/service/ShiftValidationService.java

package com.example.turnosempresa.service;

import com.example.turnosempresa.model.Turno;
import com.example.turnosempresa.model.TipoTurno;
import com.example.turnosempresa.repository.TipoTurnoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShiftValidationService {

    private final TurnoService turnoService;
    private final EmpleadoService empleadoService;
    private final TipoTurnoRepository tipoTurnoRepository;

    // Turnos que se consideran NO laborables para el conteo de días consecutivos
    private static final Set<String> DIAS_DESCANSO = Set.of("D", "--", "NULL", "");

    // --- Lógica de cálculo de duración (Mantenida) ---

    /**
     * Calcula la duración de un turno basado en su CÓDIGO (usado como fallback).
     */
    public Duration calculateShiftDuration(String shiftCode) {
        if (shiftCode == null || DIAS_DESCANSO.contains(shiftCode.toUpperCase())) return Duration.ZERO;

        Optional<TipoTurno> tipoOpt = tipoTurnoRepository.findByCodigo(shiftCode);

        // Si no está en la tabla de definiciones, no podemos calcular su duración.
        if (tipoOpt.isEmpty() || tipoOpt.get().getHoraInicio() == null) return null;

        TipoTurno tipo = tipoOpt.get();
        LocalTime start = tipo.getHoraInicio();

        // Si no tiene hora fin, asumimos 8 horas por defecto (o puedes cambiar esta regla)
        LocalTime end = tipo.getHoraFin() != null ? tipo.getHoraFin() : start.plusHours(8);

        Duration duration = Duration.between(start, end);
        if (duration.isNegative()) duration = duration.plusHours(24);
        return duration;
    }

    /**
     * Compara si dos CÓDIGOS de turno tienen la misma duración (lógica antigua, puede no ser usada)
     */
    public boolean checkSameDuration(String shiftACode, String shiftBCode) {
        Duration durationA = calculateShiftDuration(shiftACode);
        Duration durationB = calculateShiftDuration(shiftBCode);

        if (durationA == null || durationB == null || durationA.isZero() || durationB.isZero()) return false;

        return durationA.equals(durationB);
    }

    // ==========================================================
    // --- ¡NUEVA LÓGICA DE 12 HORAS DE DESCANSO! ---
    // ==========================================================

    /**
     * ¡NUEVO! Obtiene la hora de FIN de un turno, usando la lógica de prioridad.
     */
    public LocalTime getHoraFinEfectiva(Turno turno) {
        if (turno == null) return null;

        // Prioridad 1: Hora fin efectiva del registro (de turno_diario)
        if (turno.getHoraFinEfectiva() != null) {
            return turno.getHoraFinEfectiva();
        }

        // Prioridad 2: Hora fin de la plantilla (de tipo_turno_definicion)
        Optional<TipoTurno> def = tipoTurnoRepository.findByCodigo(turno.getCodigoTurno());
        if (def.isPresent() && def.get().getHoraFin() != null) {
            return def.get().getHoraFin();
        }

        return null; // No se puede determinar
    }

    /**
     * ¡NUEVO! Obtiene la hora de INICIO de un turno, usando la lógica de prioridad.
     */
    public LocalTime getHoraInicioEfectiva(Turno turno) {
        if (turno == null) return null;

        // Prioridad 1: Hora inicio efectiva del registro (de turno_diario)
        if (turno.getHoraInicioEfectiva() != null) {
            return turno.getHoraInicioEfectiva();
        }

        // Prioridad 2: Hora inicio de la plantilla (de tipo_turno_definicion)
        Optional<TipoTurno> def = tipoTurnoRepository.findByCodigo(turno.getCodigoTurno());
        if (def.isPresent() && def.get().getHoraInicio() != null) {
            return def.get().getHoraInicio();
        }

        return null; // No se puede determinar
    }


    /**
     * ¡MÉTODO REESCRITO!
     * Valida si hay 12 horas de descanso entre el fin de un turno y el inicio del siguiente.
     * Usa la lógica de prioridad para obtener las horas correctas.
     */
    public boolean check12HourRest(Turno turnoAnterior, Turno turnoPropuesto) {
        // Si alguno de los turnos no existe, o es un día de descanso, la regla no aplica.
        if (turnoAnterior == null || turnoPropuesto == null) {
            return true;
        }
        if (DIAS_DESCANSO.contains(turnoAnterior.getCodigoTurno().toUpperCase()) ||
                DIAS_DESCANSO.contains(turnoPropuesto.getCodigoTurno().toUpperCase())) {
            return true;
        }

        LocalTime endOfPreviousShift = getHoraFinEfectiva(turnoAnterior);
        LocalTime startOfProposedShift = getHoraInicioEfectiva(turnoPropuesto);

        // Si no podemos determinar las horas, por seguridad, bloqueamos (retornamos false).
        if (endOfPreviousShift == null || startOfProposedShift == null) {
            return false;
        }

        Duration restDuration = Duration.between(endOfPreviousShift, startOfProposedShift);

        // Si la duración es negativa (ej. Fin 22:00, Inicio 06:00), cruza la medianoche.
        if (restDuration.isNegative()) {
            restDuration = restDuration.plusHours(24);
        }

        // El descanso debe ser >= 12 horas (720 minutos)
        return restDuration.toMinutes() >= 720;
    }

    // --- (Método checkMaxConsecutiveDays sin cambios) ---
    /**
     * Valida que, después del intercambio simulado, el solicitante no trabaje más de 6 días consecutivos.
     */
    public boolean checkMaxConsecutiveDays(Long solicitanteId, Long colegaId, LocalDate weekStart, List<String> diasIntercambiados) {
        // REGLA: No se permite trabajar 7 días consecutivos. Maximo 6.
        final int MAX_CONSECUTIVE_DAYS = 6;

        // Rango de búsqueda: 7 días antes del inicio de la semana hasta el final de la semana
        final int DAYS_BEFORE_WEEK = 7;

        LocalDate startDate = weekStart.minusDays(DAYS_BEFORE_WEEK);
        LocalDate endDate = weekStart.plusDays(6); // El domingo de la semana de la solicitud

        String solicitanteEmail = empleadoService.findById(solicitanteId).getEmail();
        String colegaEmail = empleadoService.findById(colegaId).getEmail();

        // 1. Obtener turnos base del solicitante (Incluye el historial)
        List<Turno> solicitanteTurnosBase = turnoService.findTurnosByEmpleadoEmail(solicitanteEmail).stream()
                .filter(t -> t.getFechaTurno() != null && !t.getFechaTurno().isBefore(startDate) && !t.getFechaTurno().isAfter(endDate))
                .collect(Collectors.toList());

        // 2. Obtener turnos del colega para la semana de la solicitud
        List<Turno> colegaTurnosSemana = turnoService.findTurnosByEmpleadoEmail(colegaEmail).stream()
                .filter(t -> t.getFechaTurno() != null && !t.getFechaTurno().isBefore(weekStart) && !t.getFechaTurno().isAfter(weekStart.plusDays(6)))
                .collect(Collectors.toList());

        // Mapeo de turnos del colega por fecha (para saber qué turno recibe el solicitante)
        Map<LocalDate, String> colegaShiftsToTake = colegaTurnosSemana.stream()
                // AÑADIDO: Manejo de clave duplicada, si existiera, se toma el primero (existing)
                .collect(Collectors.toMap(Turno::getFechaTurno, Turno::getCodigoTurno, (existing, replacement) -> existing));

        // 3. Crear el horario simulado del solicitante: Base + Intercambios

        // Inicializar el horario simulado con el horario base
        Map<LocalDate, String> simulatedSchedule = solicitanteTurnosBase.stream()
                // !!! CORRECCIÓN CRÍTICA: Se añade la función de fusión para manejar claves duplicadas
                .collect(Collectors.toMap(Turno::getFechaTurno, Turno::getCodigoTurno, (existing, replacement) -> existing));


        // Aplicar los swaps: El solicitante toma el turno del colega
        for (String dayName : diasIntercambiados) {
            int offset = getDaysOffset(dayName);
            LocalDate date = weekStart.plusDays(offset);

            // Turno del colega en ese día. Si no existe, asumimos descanso ("D" es un buen default)
            String colegaShift = colegaShiftsToTake.getOrDefault(date, "D");

            // Reemplazar el turno del solicitante con el turno del colega
            simulatedSchedule.put(date, colegaShift);
        }

        // 4. Conteo de días consecutivos
        int maxConsecutive = 0;
        int currentConsecutive = 0;

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1)) {
            String shiftCode = simulatedSchedule.getOrDefault(date, "D");

            if (!DIAS_DESCANSO.contains(shiftCode.toUpperCase())) {
                currentConsecutive++;
            } else {
                currentConsecutive = 0; // Se rompe la secuencia
            }
            maxConsecutive = Math.max(maxConsecutive, currentConsecutive);
        }

        // El resultado debe ser: maxConsecutive <= 6
        return maxConsecutive <= MAX_CONSECUTIVE_DAYS;
    }

    private int getDaysOffset(String dayName) {
        return switch (dayName.toUpperCase()) {
            case "LUN" -> 0;
            case "MAR" -> 1;
            case "MIÉ" -> 2;
            case "JUE" -> 3;
            case "VIE" -> 4;
            case "SÁB" -> 5;
            case "DOM" -> 6;
            default -> throw new IllegalArgumentException("Día inválido: " + dayName);
        };
    }
}