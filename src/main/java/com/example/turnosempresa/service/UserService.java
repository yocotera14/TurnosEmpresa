// RUTA: ACTUAL/web1/app_horarios/TurnosEmpresa/src/main/java/com/example/turnosempresa/service/UserService.java

package com.example.turnosempresa.service;

import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.model.Turno;
import com.example.turnosempresa.model.SolicitudCambio;
import com.example.turnosempresa.repository.TurnoRepository;
import com.example.turnosempresa.repository.SolicitudCambioRepository;
import com.example.turnosempresa.service.ShiftValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserService {

    private final TurnoRepository turnoRepository;
    private final SolicitudCambioRepository solicitudCambioRepository;
    private final ShiftValidationService shiftValidationService;

    private static final Pattern INTERCAMBIOS_PATTERN = Pattern.compile("Intercambios: (.*?)\\| Nota:");

    private static final Set<String> NON_EXCHANGEABLE_SHIFTS = Set.of(
            "SLC", "SUSP", "D", "VAC", "DM", "LIC", "DVC", "VCNOVB",
            "EMO", "C.VIRTUAL", "ENTREVISTA", "GH", "ADMIN", "TALLER", "CURSO",
            "INVTB+CURSOPC", "INVTV+CURSOPC", "INVMB+CURSOPC", "EMO+CURSOPC", "INVMV+CURSOPC",
            "OINTER-INV"
    );
    private static final Set<String> DIAS_DESCANSO_CODES = Set.of("D", "--", "NULL", "");

    // --- Métodos Simples (sin cambios) ---
    public List<Turno> obtenerTurnosPorEmpleado(Long idEmpleado) {
        return turnoRepository.findAll();
    }
    @Transactional
    public SolicitudCambio crearSolicitud(SolicitudCambio solicitud) {
        solicitud.setEstado("PENDIENTE");
        return solicitudCambioRepository.save(solicitud);
    }
    public List<SolicitudCambio> obtenerSolicitudesEnviadas(Long empleadoId) {
        return solicitudCambioRepository.findByEmpleadoIdOrderByFechaSolicitudDesc(empleadoId);
    }
    public List<SolicitudCambio> obtenerSolicitudesPendientesColega(Long colegaId) {
        return solicitudCambioRepository.findByColegaIdAndEstadoOrderByFechaSolicitudDesc(colegaId, "PENDIENTE");
    }


    /**
     * MÉTODO MODIFICADO (Con validación de TIPO DE CONTRATO, 12H, y BOLSA DE HORAS)
     */
    @Transactional
    public SolicitudCambio actualizarEstadoSolicitud(Long solicitudId, String nuevoEstado) {
        SolicitudCambio solicitud = solicitudCambioRepository.findById(solicitudId)
                .orElseThrow(() -> new RuntimeException("Solicitud no encontrada con ID: " + solicitudId));

        if (!"PENDIENTE".equals(solicitud.getEstado())) {
            throw new RuntimeException("Esta solicitud ya ha sido procesada.");
        }

        Map<Long, Long> nuevosSaldosCalculados = new HashMap<>(); // Guardamos como Long (minutos)

        if (nuevoEstado.equals("ACEPTADA")) {
            try {
                List<String[]> intercambios = parseIntercambios(solicitud.getDetalles());
                if (intercambios.isEmpty()) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudieron parsear los detalles del intercambio.");
                }

                boolean isCrossedDayExchange = false;
                if (!intercambios.isEmpty()) {
                    String[] primerSwap = intercambios.get(0);
                    if (!primerSwap[0].equals(primerSwap[1])) {
                        isCrossedDayExchange = true;
                    }
                }

                Empleado solicitante = solicitud.getEmpleado();
                Empleado colega = solicitud.getColega();
                LocalDate weekStart = calculateWeekStart(solicitud.getAnio(), solicitud.getSemana());
                List<String> diasQueRecibeElSolicitante = new ArrayList<>();

                // --- ¡NUEVA VALIDACIÓN! TIPO DE CONTRATO (PT/FT) ---
                if (!isCrossedDayExchange) {
                    // ¡LÓGICA CORREGIDA!
                    String tipoSolicitante = findContractType(solicitante.getEmail(), weekStart);
                    String tipoColega = findContractType(colega.getEmail(), weekStart);

                    if (tipoSolicitante.isEmpty() || tipoColega.isEmpty()) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Error: No se pudo verificar el tipo de contrato (PT/FT) de uno de los empleados.");
                    }
                    if (!tipoSolicitante.equals(tipoColega)) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                                "⛔ Error de Contrato: El intercambio de semana completa solo es válido entre empleados del mismo tipo. " +
                                        "Solicitante es '" + tipoSolicitante + "' y Colega es '" + tipoColega + "'.");
                    }
                }
                // --- FIN VALIDACIÓN TIPO DE CONTRATO ---

                for (String[] dias : intercambios) {
                    LocalDate fechaSolicitante = calculateDateFromDay(weekStart, dias[0]);
                    LocalDate fechaColega = calculateDateFromDay(weekStart, dias[1]);

                    Turno turnoSol = turnoRepository.findByEmpleadoEmailAndFechaTurno(solicitante.getEmail(), fechaSolicitante)
                            .stream().findFirst().orElse(null);
                    Turno turnoCol = turnoRepository.findByEmpleadoEmailAndFechaTurno(colega.getEmail(), fechaColega)
                            .stream().findFirst().orElse(null);

                    if (turnoSol == null && turnoCol == null) {
                        continue;
                    }

                    String codeSol = (turnoSol != null) ? turnoSol.getCodigoTurno().toUpperCase() : "D";
                    String codeCol = (turnoCol != null) ? turnoCol.getCodigoTurno().toUpperCase() : "D";

                    // --- VALIDACIÓN 1: Turnos intercambiables ---
                    if (turnoSol != null && NON_EXCHANGEABLE_SHIFTS.contains(codeSol))
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Error: El turno del solicitante (" + codeSol + ") no es intercambiable.");
                    if (turnoCol != null && NON_EXCHANGEABLE_SHIFTS.contains(codeCol))
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Error: El turno del colega (" + codeCol + ") no es intercambiable.");

                    // --- VALIDACIÓN 2: LÓGICA DE BOLSA DE HORAS (¡SE EJECUTA SIEMPRE!) ---
                    long duracionSol = getDuracionTurnoEnMinutos(turnoSol);
                    long duracionCol = getDuracionTurnoEnMinutos(turnoCol);
                    long saldoActualSol = parseSaldoAMinutos(turnoSol != null ? turnoSol.getSaldo() : "0:00");
                    long saldoActualCol = parseSaldoAMinutos(turnoCol != null ? turnoCol.getSaldo() : "0:00");
                    long diferenciaMinutos = duracionSol - duracionCol;
                    long nuevoSaldoMinutosSol = saldoActualSol - diferenciaMinutos;
                    long nuevoSaldoMinutosCol = saldoActualCol + diferenciaMinutos;

                    if (nuevoSaldoMinutosSol < 0) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Intercambio rechazado: El saldo del solicitante quedaría en negativo.");
                    }
                    if (nuevoSaldoMinutosCol < 0) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Intercambio rechazado: El saldo del colega quedaría en negativo.");
                    }
                    // Guardamos los saldos calculados (en minutos)
                    nuevosSaldosCalculados.put(solicitante.getId(), nuevoSaldoMinutosSol);
                    nuevosSaldosCalculados.put(colega.getId(), nuevoSaldoMinutosCol);


                    // --- VALIDACIÓN 3: REGLA DE 12 HORAS ---
                    Optional<Turno> solTurnoAnteriorOpt = turnoRepository.findByEmpleadoEmailAndFechaTurno(solicitante.getEmail(), fechaColega.minusDays(1)).stream().findFirst();
                    if (solTurnoAnteriorOpt.isPresent()) {
                        if (!shiftValidationService.check12HourRest(solTurnoAnteriorOpt.get(), turnoCol)) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Error de Descanso (Solicitante): El solicitante no cumple las 12h de descanso para tomar este turno.");
                        }
                    }
                    Optional<Turno> colTurnoAnteriorOpt = turnoRepository.findByEmpleadoEmailAndFechaTurno(colega.getEmail(), fechaSolicitante.minusDays(1)).stream().findFirst();
                    if (colTurnoAnteriorOpt.isPresent()) {
                        if (!shiftValidationService.check12HourRest(colTurnoAnteriorOpt.get(), turnoSol)) {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Error de Descanso (Colega): No cumples las 12h de descanso para tomar el turno del solicitante.");
                        }
                    }

                    if (!DIAS_DESCANSO_CODES.contains(codeCol)) {
                        diasQueRecibeElSolicitante.add(dias[1]); // Día que el solicitante RECIBE
                    }
                }

                // --- VALIDACIÓN 4: REGLA DE 6 DÍAS ---
                if (!shiftValidationService.checkMaxConsecutiveDays(solicitante.getId(), colega.getId(), weekStart, diasQueRecibeElSolicitante))
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "⛔ Violación de Regla de Descanso: La solicitud excede el máximo permitido de 6 días consecutivos de trabajo.");

                // Si todo está OK, se ejecuta el intercambio
                ejecutarIntercambioDeTurnos(solicitud, intercambios, weekStart, nuevosSaldosCalculados, isCrossedDayExchange);

            } catch (Exception e) {
                // Captura cualquier error (Bolsa de horas, 12h, 6 días) y lo muestra
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo aceptar la solicitud: " + e.getMessage());
            }
        }

        solicitud.setEstado(nuevoEstado);
        return solicitudCambioRepository.save(solicitud);
    }

    /**
     * Ejecuta el intercambio en la BD
     */
    private void ejecutarIntercambioDeTurnos(SolicitudCambio solicitud, List<String[]> intercambios, LocalDate weekStart, Map<Long, Long> nuevosSaldos, boolean isCrossedDayExchange) {

        Empleado solicitante = solicitud.getEmpleado();
        Empleado colega = solicitud.getColega();

        List<Turno> turnosAGuardar = new ArrayList<>();
        List<Turno> turnosParaBorrar = new ArrayList<>(); // Para manejar D vs Trabajo

        for (String[] dias : intercambios) {
            LocalDate fechaSolicitante = calculateDateFromDay(weekStart, dias[0]);
            LocalDate fechaColega = calculateDateFromDay(weekStart, dias[1]);

            List<Turno> turnosSolicitante = turnoRepository.findByEmpleadoEmailAndFechaTurno(solicitante.getEmail(), fechaSolicitante);
            List<Turno> turnosColega = turnoRepository.findByEmpleadoEmailAndFechaTurno(colega.getEmail(), fechaColega);

            // Obtenemos los saldos.
            String saldoSolicitanteStr;
            String saldoColegaStr;

            if (isCrossedDayExchange) {
                // Modo Cruzado: Usamos los saldos calculados de la bolsa de horas
                saldoSolicitanteStr = convertMinutosASaldo(nuevosSaldos.get(solicitante.getId()));
                saldoColegaStr = convertMinutosASaldo(nuevosSaldos.get(colega.getId()));
            } else {
                // Modo Semana Completa: Simplemente intercambiamos los saldos originales
                saldoSolicitanteStr = turnosSolicitante.isEmpty() ? "0:00" : turnosSolicitante.get(0).getSaldo();
                saldoColegaStr = turnosColega.isEmpty() ? "0:00" : turnosColega.get(0).getSaldo();
            }

            // 4. INTERCAMBIAR: Reasignar el empleado Y EL SALDO

            // Caso 1: Solicitante (A) trabajó, Colega (B) trabajó
            if (!turnosSolicitante.isEmpty() && !turnosColega.isEmpty()) {
                for (Turno t : turnosSolicitante) {
                    t.setEmpleado(colega);
                    t.setSaldo(saldoColegaStr); // A (ahora de B) recibe el saldo de B
                    turnosAGuardar.add(t);
                }
                for (Turno t : turnosColega) {
                    t.setEmpleado(solicitante);
                    t.setSaldo(saldoSolicitanteStr); // B (ahora de A) recibe el saldo de A
                    turnosAGuardar.add(t);
                }
            }

            // Caso 2: Solicitante (A) descansaba, Colega (B) trabajó
            else if (turnosSolicitante.isEmpty() && !turnosColega.isEmpty()) {
                for(Turno tColega : turnosColega) {
                    // Creamos un nuevo turno para el solicitante basado en el del colega
                    Turno nuevoTurnoParaSolicitante = Turno.builder()
                            .empleado(solicitante) // Dueño nuevo
                            .fechaTurno(tColega.getFechaTurno())
                            .codigoTurno(tColega.getCodigoTurno())
                            .saldo(saldoSolicitanteStr) // Saldo nuevo
                            .tipo(tColega.getTipo())
                            .bas(tColega.getBas())
                            .cond(tColega.getCond())
                            // (Copiar todos los campos de segmento si existen)
                            .tipoTurno(tColega.getTipoTurno())
                            .toma(tColega.getToma())
                            .deja(tColega.getDeja())
                            .aplica(tColega.getAplica())
                            .procede(tColega.getProcede())
                            .carreraConducir(tColega.getCarreraConducir())
                            .origen(tColega.getOrigen())
                            .destino(tColega.getDestino())
                            .trenContinuaRef(tColega.getTrenContinuaRef())
                            .refBandera(tColega.getRefBandera())
                            .numeroCarreras(tColega.getNumeroCarreras())
                            .notas(tColega.getNotas())
                            .horaInicioEfectiva(tColega.getHoraInicioEfectiva())
                            .horaFinEfectiva(tColega.getHoraFinEfectiva())
                            .horaInicioReal(tColega.getHoraInicioReal())
                            .horaFinReal(tColega.getHoraFinReal())
                            .horaBreakInicioEfectiva(tColega.getHoraBreakInicioEfectiva())
                            .horaBreakFinEfectiva(tColega.getHoraBreakFinEfectiva())
                            .horaSalidaSegmento(tColega.getHoraSalidaSegmento())
                            .horaLlegadaSegmento(tColega.getHoraLlegadaSegmento())
                            .build();
                    turnosAGuardar.add(nuevoTurnoParaSolicitante);
                }
                // Borramos los turnos originales del colega
                turnosParaBorrar.addAll(turnosColega);
            }

            // Caso 3: Solicitante (A) trabajó, Colega (B) descansaba
            else if (!turnosSolicitante.isEmpty() && turnosColega.isEmpty()) {
                for(Turno tSolicitante : turnosSolicitante) {
                    // Creamos un nuevo turno para el colega basado en el del solicitante
                    Turno nuevoTurnoParaColega = Turno.builder()
                            .empleado(colega) // Dueño nuevo
                            .fechaTurno(tSolicitante.getFechaTurno())
                            .codigoTurno(tSolicitante.getCodigoTurno())
                            .saldo(saldoColegaStr) // Saldo nuevo
                            .tipo(tSolicitante.getTipo())
                            .bas(tSolicitante.getBas())
                            .cond(tSolicitante.getCond())
                            // (Copiar todos los campos de segmento si existen)
                            .tipoTurno(tSolicitante.getTipoTurno())
                            .toma(tSolicitante.getToma())
                            .deja(tSolicitante.getDeja())
                            .aplica(tSolicitante.getAplica())
                            .procede(tSolicitante.getProcede())
                            .carreraConducir(tSolicitante.getCarreraConducir())
                            .origen(tSolicitante.getOrigen())
                            .destino(tSolicitante.getDestino())
                            .trenContinuaRef(tSolicitante.getTrenContinuaRef())
                            .refBandera(tSolicitante.getRefBandera())
                            .numeroCarreras(tSolicitante.getNumeroCarreras())
                            .notas(tSolicitante.getNotas())
                            .horaInicioEfectiva(tSolicitante.getHoraInicioEfectiva())
                            .horaFinEfectiva(tSolicitante.getHoraFinEfectiva())
                            .horaInicioReal(tSolicitante.getHoraInicioReal())
                            .horaFinReal(tSolicitante.getHoraFinReal())
                            .horaBreakInicioEfectiva(tSolicitante.getHoraBreakInicioEfectiva())
                            .horaBreakFinEfectiva(tSolicitante.getHoraBreakFinEfectiva())
                            .horaSalidaSegmento(tSolicitante.getHoraSalidaSegmento())
                            .horaLlegadaSegmento(tSolicitante.getHoraLlegadaSegmento())
                            .build();
                    turnosAGuardar.add(nuevoTurnoParaColega);
                }
                // Borramos los turnos originales del solicitante
                turnosParaBorrar.addAll(turnosSolicitante);
            }
        }

        // Ejecutamos los cambios en la BD
        if (!turnosParaBorrar.isEmpty()) {
            turnoRepository.deleteAll(turnosParaBorrar);
        }
        if (!turnosAGuardar.isEmpty()) {
            turnoRepository.saveAll(turnosAGuardar);
        }
    }

    // --- MÉTODOS DE AYUDA (Bolsa de Horas y Fechas) ---

    /**
     * ¡LÓGICA CORREGIDA!
     * Busca el tipo de contrato (FT/PT) de un empleado.
     */
    private String findContractType(String email, LocalDate weekStart) {
        // 1. Buscar en la semana actual
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            Optional<Turno> turnoOpt = turnoRepository.findByEmpleadoEmailAndFechaTurno(email, date).stream().findFirst();

            if (turnoOpt.isPresent()) {
                Turno turno = turnoOpt.get();
                if (turno.getTipo() != null && !turno.getTipo().isBlank()) {
                    return turno.getTipo().toUpperCase();
                }
            }
        }

        // 2. Fallback: Buscar en el historial general
        List<Turno> allTurnos = turnoRepository.findByEmpleadoEmail(email);
        for (Turno turno : allTurnos) {
            if (turno.getTipo() != null && !turno.getTipo().isBlank()) {
                return turno.getTipo().toUpperCase();
            }
        }

        return ""; // No se pudo encontrar
    }

    /**
     * ¡LÓGICA CORREGIDA! Acepta un Turno nulo (día de descanso) y devuelve 0.
     */
    private long getDuracionTurnoEnMinutos(Turno turno) {
        if (turno == null) {
            return 0;
        }

        if (turno.getHoraInicioEfectiva() != null && turno.getHoraFinEfectiva() != null) {
            Duration d = Duration.between(turno.getHoraInicioEfectiva(), turno.getHoraFinEfectiva());
            if (d.isNegative()) d = d.plusHours(24);
            return d.toMinutes();
        }

        Duration d = shiftValidationService.calculateShiftDuration(turno.getCodigoTurno());
        if (d == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo calcular la duración del turno " + turno.getCodigoTurno() + ". Defínalo en Turnos Especiales.");
        }
        return d.toMinutes();
    }

    private long parseSaldoAMinutos(String saldoStr) {
        if (saldoStr == null || saldoStr.isBlank() || !saldoStr.contains(":")) {
            return 0;
        }
        try {
            String[] parts = saldoStr.split(":");
            long horas = Long.parseLong(parts[0]);
            long minutos = Long.parseLong(parts[1]);
            return (horas * 60) + minutos;
        } catch (Exception e) {
            return 0;
        }
    }

    private String convertMinutosASaldo(long totalMinutos) {
        if (totalMinutos == 0) return "0:00";
        long horas = totalMinutos / 60;
        long minutos = totalMinutos % 60;
        return String.format("%d:%02d", horas, minutos);
    }


    // --- MÉTODOS DE AYUDA (Parseo y Fechas) ---

    private List<String[]> parseIntercambios(String detalles) {
        List<String[]> resultados = new ArrayList<>();
        if (detalles == null) return resultados;

        Matcher matcher = INTERCAMBIOS_PATTERN.matcher(detalles);

        if (matcher.find()) {
            String intercambiosStr = matcher.group(1).trim();
            String[] swaps = intercambiosStr.split(", ");

            for (String swap : swaps) {
                String[] dias = swap.split(" por ");
                if (dias.length == 2) {
                    resultados.add(new String[]{dias[0].trim(), dias[1].trim()});
                }
            }
        }
        return resultados;
    }

    private LocalDate calculateWeekStart(int anio, int semana) {
        WeekFields weekFields = WeekFields.of(DayOfWeek.MONDAY, 1);
        return LocalDate.of(anio, 1, 1).with(weekFields.weekOfYear(), semana)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    private LocalDate calculateDateFromDay(LocalDate weekStart, String dayName) {
        DayOfWeek targetDay = switch (dayName.toUpperCase()) {
            case "LUN" -> DayOfWeek.MONDAY;
            case "MAR" -> DayOfWeek.TUESDAY;
            case "MIÉ" -> DayOfWeek.WEDNESDAY;
            case "JUE" -> DayOfWeek.THURSDAY;
            case "VIE" -> DayOfWeek.FRIDAY;
            case "SÁB" -> DayOfWeek.SATURDAY;
            case "DOM" -> DayOfWeek.SUNDAY;
            default -> throw new IllegalArgumentException("Día inválido: " + dayName);
        };
        return weekStart.with(targetDay);
    }
}