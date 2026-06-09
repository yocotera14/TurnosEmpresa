// RUTA: ACTUAL/web1/app_horarios/TurnosEmpresa/src/main/java/com/example/turnosempresa/controller/UserSolicitudApiController.java

package com.example.turnosempresa.controller;

import com.example.turnosempresa.dto.TurnoSemanalDTO;
import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.model.SolicitudCambio;
import com.example.turnosempresa.model.Turno;
import com.example.turnosempresa.service.EmpleadoService;
import com.example.turnosempresa.service.UserService;
import com.example.turnosempresa.service.TurnoService;
import com.example.turnosempresa.service.ShiftValidationService;
import com.example.turnosempresa.repository.SolicitudCambioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/user")
public class UserSolicitudApiController {

    private final EmpleadoService empleadoService;
    private final UserService userService;
    private final TurnoService turnoService;
    private final ShiftValidationService shiftValidationService;
    private final SolicitudCambioRepository solicitudCambioRepository;

    private static final Set<String> NON_EXCHANGEABLE_SHIFTS = Set.of(
            "SLC", "SUSP", "D", "VAC", "DM", "LIC", "DVC", "VCNOVB",
            "EMO", "C.VIRTUAL", "ENTREVISTA", "GH", "ADMIN", "TALLER", "CURSO",
            "INVTB+CURSOPC", "INVTV+CURSOPC", "INVMB+CURSOPC", "EMO+CURSOPC", "INVMV+CURSOPC",
            "OINTER-INV"
    );
    private static final Set<String> DIAS_DESCANSO_CODES = Set.of("D", "--", "NULL", "");


    public UserSolicitudApiController(EmpleadoService empleadoService, UserService userService,
                                      TurnoService turnoService, ShiftValidationService shiftValidationService,
                                      SolicitudCambioRepository solicitudCambioRepository) {
        this.empleadoService = empleadoService;
        this.userService = userService;
        this.turnoService = turnoService;
        this.shiftValidationService = shiftValidationService;
        this.solicitudCambioRepository = solicitudCambioRepository;
    }

    // --- DTOs y Records (sin cambios) ---
    public record ColleagueDTO(Long idEmpleado, String nombre, String apellido) {}
    public record SolicitudResponse(String message, String colleagueName) {}
    public record HistorialSolicitudDTO(Long id, String solicitante, String colega, String estado, String detalles, LocalDate fechaSolicitud, int semana, int anio, Long empleadoId, Long colegaId) {}
    public record IntercambioDia(String diaSolicitante, String diaColega) {}
    public record SolicitudCambioRequestDTO(Long colegaId, int semana, int anio, List<IntercambioDia> intercambios, String detalles) {}

    // --- Métodos de Ayuda (Utilidades - sin cambios) ---
    private Long getEmpleadoId(Authentication authentication) {
        Empleado empleado = (Empleado) authentication.getPrincipal();
        if (empleado == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Empleado logueado no encontrado.");
        }
        return empleado.getId();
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

    // --- Endpoints API ---

    @GetMapping("/colegas-disponibles")
    public List<ColleagueDTO> getAllAvailableColleagues(Authentication authentication) {
        Long currentUserId = getEmpleadoId(authentication);

        return empleadoService.listarTodos().stream()
                .filter(e -> e.getId() != null && !e.getId().equals(currentUserId))
                .map(e -> new ColleagueDTO(e.getId(), e.getNombre(), e.getApellido()))
                .collect(Collectors.toList());
    }

    @GetMapping("/colleague-weekly-shifts")
    public ResponseEntity<TurnoSemanalDTO> getColleagueWeeklyShifts(
            @RequestParam Long colegaId,
            @RequestParam int semana,
            @RequestParam int anio) {

        Empleado colega = empleadoService.findById(colegaId);
        if (colega == null) return ResponseEntity.notFound().build();
        List<Turno> turnos = turnoService.findTurnosByEmpleadoEmail(colega.getEmail());
        WeekFields weekFields = WeekFields.of(DayOfWeek.MONDAY, 1);
        TurnoSemanalDTO dto = TurnoSemanalDTO.builder().semana(semana).anio(anio).build();
        turnos.stream()
                .filter(t -> t.getFechaTurno() != null)
                .filter(t -> t.getFechaTurno().get(weekFields.weekOfWeekBasedYear()) == semana && t.getFechaTurno().getYear() == anio)
                .collect(Collectors.toMap(
                        Turno::getFechaTurno,
                        Turno::getCodigoTurno,
                        (existing, replacement) -> existing
                ))
                .forEach((fecha, codigo) -> {
                    switch (fecha.getDayOfWeek()) {
                        case MONDAY -> dto.setLun(codigo);
                        case TUESDAY -> dto.setMar(codigo);
                        case WEDNESDAY -> dto.setMie(codigo);
                        case THURSDAY -> dto.setJue(codigo);
                        case FRIDAY -> dto.setVie(codigo);
                        case SATURDAY -> dto.setSab(codigo);
                        case SUNDAY -> dto.setDom(codigo);
                    }
                });
        return ResponseEntity.ok(dto);
    }

    /**
     * Endpoint para CREAR una solicitud.
     */
    @PostMapping("/solicitar-cambio")
    public ResponseEntity<SolicitudResponse> submitShiftChangeRequest(
            @RequestBody SolicitudCambioRequestDTO request,
            Authentication authentication) {

        Long solicitanteId = getEmpleadoId(authentication);
        Empleado solicitante = empleadoService.findById(solicitanteId);
        Empleado colega = empleadoService.findById(request.colegaId());

        if (solicitante == null || colega == null)
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitante o colega no encontrados.");

        LocalDate weekStart = calculateWeekStart(request.anio(), request.semana());
        List<String> diasIntercambiadosParaMaxConsecutivos = new ArrayList<>();

        boolean isCrossedDayExchange = request.intercambios().stream().anyMatch(i -> !i.diaSolicitante().equals(i.diaColega()));

        // --- VALIDACIÓN DE TIPO DE CONTRATO (PT/FT) ---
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
                                "Tú eres '" + tipoSolicitante + "' y tu colega es '" + tipoColega + "'.");
            }
        }
        // --- FIN VALIDACIÓN TIPO DE CONTRATO ---

        for (IntercambioDia intercambio : request.intercambios()) {
            LocalDate fechaSol = calculateDateFromDay(weekStart, intercambio.diaSolicitante());
            LocalDate fechaCol = calculateDateFromDay(weekStart, intercambio.diaColega());

            Turno turnoSol = turnoService.findTurnosByEmpleadoEmailAndFechaTurno(solicitante.getEmail(), fechaSol).stream().findFirst().orElse(null);
            Turno turnoCol = turnoService.findTurnosByEmpleadoEmailAndFechaTurno(colega.getEmail(), fechaCol).stream().findFirst().orElse(null);

            if (turnoSol == null && turnoCol == null) {
                continue;
            }

            String codeSol = (turnoSol != null) ? turnoSol.getCodigoTurno().toUpperCase() : "D";
            String codeCol = (turnoCol != null) ? turnoCol.getCodigoTurno().toUpperCase() : "D";

            // --- VALIDACIÓN 1: Turnos intercambiables ---
            if (turnoSol != null && NON_EXCHANGEABLE_SHIFTS.contains(codeSol))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Error: Tu turno (" + codeSol + " en " + intercambio.diaSolicitante() + ") no es intercambiable.");
            if (turnoCol != null && NON_EXCHANGEABLE_SHIFTS.contains(codeCol))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Error: El turno del colega (" + codeCol + " en " + intercambio.diaColega() + ") no es intercambiable.");


            // --- VALIDACIÓN 2: LÓGICA DE BOLSA DE HORAS ---
            long duracionSol = getDuracionTurnoEnMinutos(turnoSol);
            long duracionCol = getDuracionTurnoEnMinutos(turnoCol);

            long saldoActualSol = parseSaldoAMinutos(turnoSol != null ? turnoSol.getSaldo() : "0:00");
            long saldoActualCol = parseSaldoAMinutos(turnoCol != null ? turnoCol.getSaldo() : "0:00");

            long diferenciaMinutos = duracionSol - duracionCol;
            long nuevoSaldoMinutosSol = saldoActualSol - diferenciaMinutos;
            long nuevoSaldoMinutosCol = saldoActualCol + diferenciaMinutos;

            if (nuevoSaldoMinutosSol < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Intercambio rechazado (Día " + intercambio.diaSolicitante() + "): Tu saldo personal quedaría en negativo.");
            }
            if (nuevoSaldoMinutosCol < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "⛔ Intercambio rechazado (Día " + intercambio.diaColega() + "): El saldo de tu colega quedaría en negativo.");
            }

            // --- VALIDACIÓN 3: REGLA DE 12 HORAS ---
            Optional<Turno> solTurnoAnteriorOpt = turnoService.findTurnosByEmpleadoEmailAndFechaTurno(solicitante.getEmail(), fechaCol.minusDays(1)).stream().findFirst();
            if (solTurnoAnteriorOpt.isPresent()) {
                if (!shiftValidationService.check12HourRest(solTurnoAnteriorOpt.get(), turnoCol)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "⛔ Error de Descanso: No cumples las 12h de descanso para tomar el turno ("+codeCol+") del " + intercambio.diaColega());
                }
            }
            Optional<Turno> colTurnoAnteriorOpt = turnoService.findTurnosByEmpleadoEmailAndFechaTurno(colega.getEmail(), fechaSol.minusDays(1)).stream().findFirst();
            if (colTurnoAnteriorOpt.isPresent()) {
                if (!shiftValidationService.check12HourRest(colTurnoAnteriorOpt.get(), turnoSol)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "⛔ Error de Descanso (Colega): Tu colega no cumple las 12h de descanso para tomar tu turno ("+codeSol+") del " + intercambio.diaSolicitante());
                }
            }

            if (!DIAS_DESCANSO_CODES.contains(codeCol)) {
                diasIntercambiadosParaMaxConsecutivos.add(intercambio.diaColega());
            }
        }

        // Validación de formato (Día X por Día Y)
        if (request.intercambios().size() > 1 && isCrossedDayExchange) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Solo se permite un intercambio cruzado (Día X por Día Y) a la vez.");
        }

        // Validación de días consecutivos (6 días)
        if (!shiftValidationService.checkMaxConsecutiveDays(solicitanteId, request.colegaId(), weekStart, diasIntercambiadosParaMaxConsecutivos))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "⛔ Violación de Regla de Descanso:\nLa solicitud excede el máximo permitido de 6 días consecutivos de trabajo.");

        // --- Si todas las validaciones pasan, se crea la solicitud ---
        SolicitudCambio solicitud = new SolicitudCambio();
        solicitud.setEmpleado(solicitante);
        solicitud.setColega(colega);
        solicitud.setFechaSolicitud(LocalDate.now());
        solicitud.setSemana(request.semana());
        solicitud.setAnio(request.anio());
        solicitud.setTipoSolicitud("INTERCAMBIO");
        String intercambiosStr = request.intercambios().stream()
                .map(i -> i.diaSolicitante() + " por " + i.diaColega())
                .collect(Collectors.joining(", "));
        solicitud.setDetalles("Colega ID: " + request.colegaId() +
                " | Semana: " + request.semana() +
                " | Intercambios: " + intercambiosStr +
                " | Nota: " + request.detalles());
        userService.crearSolicitud(solicitud);
        String nombreColega = colega.getNombre() + " " + colega.getApellido();
        String msg = "¡Solicitud válida! Enviada a " + nombreColega + " para su confirmación. Puedes seguir el estado en 'Historial de Solicitudes'.";

        return ResponseEntity.ok(new SolicitudResponse(msg, nombreColega));
    }


    // --- HISTORIAL DEL EMPLEADO (ENVIADAS Y RECIBIDAS) ---
    @GetMapping("/solicitudes/historial")
    public List<HistorialSolicitudDTO> getEmployeeRequestHistory(Authentication authentication) {
        Long empleadoId = getEmpleadoId(authentication);
        List<SolicitudCambio> enviadas = userService.obtenerSolicitudesEnviadas(empleadoId);
        List<SolicitudCambio> recibidasPendientes = userService.obtenerSolicitudesPendientesColega(empleadoId);
        return List.of(enviadas, recibidasPendientes).stream()
                .flatMap(Collection::stream)
                .distinct()
                .map(s -> {
                    String solicitanteNombre = (s.getEmpleado() != null) ? s.getEmpleado().getNombre() + " " + s.getEmpleado().getApellido() : "[Usuario Eliminado]";
                    Long solicitanteId = (s.getEmpleado() != null) ? s.getEmpleado().getId() : 0L;
                    String colegaNombre = (s.getColega() != null) ? s.getColega().getNombre() + " " + s.getColega().getApellido() : "[Usuario Eliminado]";
                    Long colegaId = (s.getColega() != null) ? s.getColega().getId() : 0L;
                    return new HistorialSolicitudDTO(s.getId(), solicitanteNombre, colegaNombre, s.getEstado(), s.getDetalles(), s.getFechaSolicitud(), s.getSemana(), s.getAnio(), solicitanteId, colegaId);
                })
                .sorted(Comparator.comparing(HistorialSolicitudDTO::fechaSolicitud).reversed())
                .collect(Collectors.toList());
    }

    // --- ENDPOINT: ACEPTAR SOLICITUD ---
    @PostMapping("/solicitudes/{id}/aceptar")
    public ResponseEntity<SolicitudResponse> aceptarSolicitud(@PathVariable Long id, Authentication authentication) {
        Long colegaId = getEmpleadoId(authentication);
        SolicitudCambio solicitud = solicitudCambioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada."));
        if (!solicitud.getColega().getId().equals(colegaId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para aceptar esta solicitud.");
        }
        SolicitudCambio solicitudAceptada = userService.actualizarEstadoSolicitud(id, "ACEPTADA");
        return ResponseEntity.ok(new SolicitudResponse("Solicitud ACEPTADA. El turno será actualizado en breve.", solicitudAceptada.getEmpleado().getNombre()));
    }

    // --- ENDPOINT: RECHAZAR SOLICITUD ---
    @PostMapping("/solicitudes/{id}/rechazar")
    public ResponseEntity<SolicitudResponse> rechazarSolicitud(@PathVariable Long id, Authentication authentication) {
        Long colegaId = getEmpleadoId(authentication);
        SolicitudCambio solicitud = solicitudCambioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Solicitud no encontrada."));
        if (!solicitud.getColega().getId().equals(colegaId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes permiso para rechazar esta solicitud.");
        }
        SolicitudCambio solicitudRechazada = userService.actualizarEstadoSolicitud(id, "RECHAZADA");
        return ResponseEntity.ok(new SolicitudResponse("Solicitud RECHAZADA. Notificado al solicitante.", solicitudRechazada.getEmpleado().getNombre()));
    }

    // ==========================================================
    // --- MÉTODOS DE AYUDA (ACTUALIZADOS) ---
    // ==========================================================

    /**
     * ¡LÓGICA CORREGIDA!
     * Busca el tipo de contrato (FT/PT) de un empleado.
     * Primero busca en la semana actual, si falla, busca en todo el historial.
     */
    private String findContractType(String email, LocalDate weekStart) {
        // 1. Buscar en la semana actual
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            Optional<Turno> turnoOpt = turnoService.findTurnosByEmpleadoEmailAndFechaTurno(email, date).stream().findFirst();

            if (turnoOpt.isPresent()) {
                Turno turno = turnoOpt.get();
                if (turno.getTipo() != null && !turno.getTipo().isBlank()) {
                    return turno.getTipo().toUpperCase();
                }
            }
        }

        // 2. Fallback: Si no se encontró (ej. semana de vacaciones), buscar en el historial general
        List<Turno> allTurnos = turnoService.findTurnosByEmpleadoEmail(email);
        for (Turno turno : allTurnos) {
            if (turno.getTipo() != null && !turno.getTipo().isBlank()) {
                return turno.getTipo().toUpperCase();
            }
        }

        return ""; // No se pudo encontrar
    }

    /**
     * ¡LÓGICA CORREGIDA! Ahora acepta un Turno nulo (día de descanso) y devuelve 0.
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

    /**
     * Convierte un string "HH:mm" (ej. "48:00") a minutos (ej. 2880).
     */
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
}