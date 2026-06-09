package com.example.turnosempresa.controller;

import com.example.turnosempresa.dto.TurnoSemanalDTO;
import com.example.turnosempresa.dto.TurnoSegmentoDTO;
import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.model.Turno;
import com.example.turnosempresa.model.TipoTurno;
import com.example.turnosempresa.service.TurnoService;
import com.example.turnosempresa.service.EmpleadoService;
import com.example.turnosempresa.repository.TipoTurnoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.security.core.annotation.AuthenticationPrincipal; // Importar

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.Comparator;

@Controller
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserViewController {

    private final EmpleadoService empleadoService;
    private final TurnoService turnoService;
    private final TipoTurnoRepository tipoTurnoRepository;

    @GetMapping("/turnos-view")
    public String showShiftsView(
            Model model,
            Authentication authentication,
            @RequestParam(value = "view", required = false) String viewType) {

        String userEmail = getUserEmail(authentication);
        Empleado empleado = empleadoService.findByEmail(userEmail);

        if (empleado == null) {
            return "redirect:/login?error=user_data_missing";
        }

        boolean mostrarTodos = "all".equalsIgnoreCase(viewType);
        List<Turno> rawTurnos = turnoService.findTurnosByEmpleadoEmail(userEmail);

        if (!mostrarTodos) {
            rawTurnos = filtrarTurnosSemanaActual(rawTurnos);
        }

        List<TurnoSemanalDTO> turnosAgrupados = agruparTurnosPorSemana(rawTurnos);

        model.addAttribute("nombreEmpleado", empleado.getFullName());
        model.addAttribute("turnos", turnosAgrupados);
        model.addAttribute("mostrarTodos", mostrarTodos);
        model.addAttribute("semanaActual", LocalDate.now().get(WeekFields.of(Locale.getDefault()).weekOfWeekBasedYear()));

        return "mis_turnos";
    }

    // --- ENDPOINT MVC para el Historial ---
    @GetMapping("/solicitudes")
    public String showSolicitudesHistorial(Model model, @AuthenticationPrincipal UserDetails userDetails) {

        // Usamos el UserDetails para obtener el Empleado
        Empleado empleado = empleadoService.findByEmail(userDetails.getUsername());

        if (empleado == null) {
            return "redirect:/login?error=user_data_missing";
        }

        model.addAttribute("nombreEmpleado", empleado.getFullName());
        // Pasamos el ID del empleado logueado al script de Thymeleaf
        model.addAttribute("empleadoId", empleado.getId());

        return "solicitudes_historial";
    }


    // --- ENDPOINT DE DETALLES ENRIQUECIDO ---
    @GetMapping("/turnos/detalles")
    @ResponseBody
    public List<TurnoSegmentoDTO> getTurnoDetalles(
            Authentication authentication,
            @RequestParam int anio,
            @RequestParam int semana,
            @RequestParam String dia) {

        String userEmail = getUserEmail(authentication);
        LocalDate fecha = calcularFecha(anio, semana, dia);

        List<Turno> segmentos = turnoService.findTurnosByEmpleadoEmailAndFechaTurno(userEmail, fecha);

        Set<String> codigos = segmentos.stream()
                .map(Turno::getCodigoTurno)
                .collect(Collectors.toSet());

        Map<String, TipoTurno> tipoTurnoMap = tipoTurnoRepository.findAll().stream()
                .filter(t -> t.getCodigo() != null && codigos.contains(t.getCodigo()))
                .collect(Collectors.toMap(TipoTurno::getCodigo, t -> t));


        return segmentos.stream()
                .map(turno -> {
                    TurnoSegmentoDTO dto = new TurnoSegmentoDTO(turno);

                    boolean isSimpleShift = (turno.getToma() == null || turno.getToma().isEmpty());

                    if (isSimpleShift) {
                        TipoTurno tipoMaestro = tipoTurnoMap.get(turno.getCodigoTurno());

                        if (tipoMaestro != null) {
                            dto.setHoraInicioEfectiva(tipoMaestro.getHoraInicio());
                            dto.setHoraFinEfectiva(tipoMaestro.getHoraFin());

                            boolean hasDescription = tipoMaestro.getDescripcion() != null && !tipoMaestro.getDescripcion().isEmpty();
                            boolean hasBase = tipoMaestro.getBase() != null && !tipoMaestro.getBase().isEmpty();

                            if (hasDescription) {
                                dto.setNotas(tipoMaestro.getDescripcion());
                            } else if (hasBase) {
                                dto.setTipoTurno(tipoMaestro.getBase());
                                dto.setNotas("Base: " + tipoMaestro.getBase());
                            } else {
                                dto.setNotas("Turno operativo simple");
                            }
                        }
                    }
                    return dto;
                })
                .collect(Collectors.toList());
    }

    // --- Métodos de Ayuda ---

    private String getUserEmail(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (principal instanceof UserDetails userDetails) {
            return userDetails.getUsername();
        }
        return authentication.getName();
    }

    private LocalDate calcularFecha(int anio, int semana, String diaNombre) {
        WeekFields weekFields = WeekFields.of(DayOfWeek.MONDAY, 1);

        LocalDate fechaBase = LocalDate.of(anio, 1, 1).with(weekFields.weekOfYear(), semana)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        DayOfWeek dia = switch (diaNombre.toUpperCase()) {
            case "LUN" -> DayOfWeek.MONDAY;
            case "MAR" -> DayOfWeek.TUESDAY;
            case "MIÉ" -> DayOfWeek.WEDNESDAY;
            case "JUE" -> DayOfWeek.THURSDAY;
            case "VIE" -> DayOfWeek.FRIDAY;
            case "SÁB" -> DayOfWeek.SATURDAY;
            case "DOM" -> DayOfWeek.SUNDAY;
            default -> throw new IllegalArgumentException("Día inválido: " + diaNombre);
        };

        return fechaBase.with(dia);
    }

    private List<Turno> filtrarTurnosSemanaActual(List<Turno> turnos) {
        if (turnos == null || turnos.isEmpty()) {
            return List.of();
        }
        WeekFields weekFields = WeekFields.of(DayOfWeek.MONDAY, 1);
        LocalDate hoy = LocalDate.now();
        int semanaActual = hoy.get(weekFields.weekOfWeekBasedYear());
        int anioActual = hoy.getYear();

        return turnos.stream()
                .filter(turno -> {
                    LocalDate fecha = turno.getFechaTurno();
                    if(fecha == null) return false;
                    return fecha.get(weekFields.weekOfWeekBasedYear()) == semanaActual &&
                            fecha.getYear() == anioActual;
                })
                .collect(Collectors.toList());
    }

    private List<TurnoSemanalDTO> agruparTurnosPorSemana(List<Turno> rawTurnos) {
        if (rawTurnos == null || rawTurnos.isEmpty()) {
            return List.of();
        }

        WeekFields weekFields = WeekFields.of(DayOfWeek.MONDAY, 1);

        Map<String, Map<DayOfWeek, String>> turnosAgrupados = rawTurnos.stream()
                .filter(t -> t.getFechaTurno() != null)
                .collect(Collectors.groupingBy(
                        turno -> {
                            LocalDate fecha = turno.getFechaTurno();
                            int semana = fecha.get(weekFields.weekOfWeekBasedYear());
                            int anio = fecha.getYear();
                            return anio + "-" + semana;
                        },
                        LinkedHashMap::new,
                        Collectors.toMap(
                                t -> t.getFechaTurno().getDayOfWeek(),
                                Turno::getCodigoTurno,
                                (existing, replacement) -> existing // Si hay duplicados (segmentos), toma el primero
                        )
                ));

        List<TurnoSemanalDTO> dtos = new ArrayList<>();
        turnosAgrupados.forEach((clave, mapaDia) -> {
            String[] parts = clave.split("-");
            int anio = Integer.parseInt(parts[0]);
            int semana = Integer.parseInt(parts[1]);

            TurnoSemanalDTO dto = TurnoSemanalDTO.builder()
                    .semana(semana)
                    .anio(anio)
                    .lun(mapaDia.getOrDefault(DayOfWeek.MONDAY, "--"))
                    .mar(mapaDia.getOrDefault(DayOfWeek.TUESDAY, "--"))
                    .mie(mapaDia.getOrDefault(DayOfWeek.WEDNESDAY, "--"))
                    .jue(mapaDia.getOrDefault(DayOfWeek.THURSDAY, "--"))
                    .vie(mapaDia.getOrDefault(DayOfWeek.FRIDAY, "--"))
                    .sab(mapaDia.getOrDefault(DayOfWeek.SATURDAY, "--"))
                    .dom(mapaDia.getOrDefault(DayOfWeek.SUNDAY, "--"))
                    .build();
            dtos.add(dto);
        });

        dtos.sort(Comparator.comparing(TurnoSemanalDTO::getAnio).thenComparing(TurnoSemanalDTO::getSemana).reversed());

        return dtos;
    }
}