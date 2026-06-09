// RUTA: ACTUAL/web1/app_horarios/TurnosEmpresa/src/main/java/com/example/turnosempresa/controller/TurnoController.java

package com.example.turnosempresa.controller;

import com.example.turnosempresa.model.Turno;
import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.model.TipoTurno; // <-- 1. Importar la nueva entidad
import com.example.turnosempresa.service.TurnoService;
import com.example.turnosempresa.service.EmpleadoService;
import com.example.turnosempresa.service.ExcelService;
import com.example.turnosempresa.repository.TipoTurnoRepository; // <-- 2. Importar el nuevo repositorio
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/api/admin/turnos")
public class TurnoController {

    private final TurnoService turnoService;
    private final EmpleadoService empleadoService;
    private final ExcelService excelService;
    private final TipoTurnoRepository tipoTurnoRepository; // <-- 3. Inyección

    public TurnoController(TurnoService turnoService, EmpleadoService empleadoService, ExcelService excelService, TipoTurnoRepository tipoTurnoRepository) {
        this.turnoService = turnoService;
        this.empleadoService = empleadoService;
        this.excelService = excelService;
        this.tipoTurnoRepository = tipoTurnoRepository; // <-- 4. Asignación
    }

    @GetMapping("/ver")
    public String verTurnos(Model model) {
        List<Turno> turnos = turnoService.listarTodos();
        model.addAttribute("turnos", turnos);
        return "admin";
    }

    // ==========================================================
    // CALENDARIO DINÁMICO (LÓGICA ACTUALIZADA)
    // ==========================================================
    @GetMapping("/planificacion/calendario")
    public String mostrarCalendarioAsignacion(
            @RequestParam(required = false) Integer anio,
            @RequestParam(required = false) Integer mes,
            Model model) {

        LocalDate hoy = LocalDate.now();
        int anioActual = anio != null ? anio : hoy.getYear();
        int mesActual = mes != null ? mes : hoy.getMonthValue();

        YearMonth yearMonth = YearMonth.of(anioActual, mesActual);
        LocalDate inicioMes = yearMonth.atDay(1);
        LocalDate finMes = yearMonth.atEndOfMonth();

        int totalDias = yearMonth.lengthOfMonth();
        int diaSemanaPrimerDia = inicioMes.getDayOfWeek().getValue();
        int diasVaciosInicio = diaSemanaPrimerDia - 1;

        Map<LocalDate, String> turnosPorFecha = new HashMap<>();
        for (LocalDate fecha = inicioMes; !fecha.isAfter(finMes); fecha = fecha.plusDays(1)) {
            List<Turno> turnosDelDia = turnoService.listarTurnosPorFecha(fecha);

            if (turnosDelDia.isEmpty()) {
                turnosPorFecha.put(fecha, "Disponible");
            } else {
                boolean tieneDetalles = turnosDelDia.stream()
                        .anyMatch(t -> t.getToma() != null && !t.getToma().isEmpty());

                if (tieneDetalles) {
                    turnosPorFecha.put(fecha, "Asignado con detalles");
                } else {
                    turnosPorFecha.put(fecha, "Asignado");
                }
            }
        }

        YearMonth mesAnterior = yearMonth.minusMonths(1);
        YearMonth mesSiguiente = yearMonth.plusMonths(1);

        model.addAttribute("anio", anioActual);
        model.addAttribute("mesNumero", mesActual);
        model.addAttribute("mesNombre", yearMonth.getMonth().getDisplayName(TextStyle.FULL, new Locale("es", "ES")));
        model.addAttribute("totalDias", totalDias);
        model.addAttribute("diasVaciosInicio", diasVaciosInicio);
        model.addAttribute("turnosPorFecha", turnosPorFecha);

        model.addAttribute("anioAnterior", mesAnterior.getYear());
        model.addAttribute("mesAnterior", mesAnterior.getMonthValue());
        model.addAttribute("anioSiguiente", mesSiguiente.getYear());
        model.addAttribute("mesSiguiente", mesSiguiente.getMonthValue());

        return "calendario_asignacion";
    }
    // ==========================================================

    @GetMapping("/carga-excel-un-dia")
    public String mostrarFormularioCargaExcelUnDia(@RequestParam String fecha, Model model) {
        LocalDate fechaCarga = LocalDate.parse(fecha);

        boolean turnosExistentes = !turnoService.listarTurnosPorFecha(fechaCarga).isEmpty();

        model.addAttribute("fechaCarga", fecha);
        model.addAttribute("turnosExistentes", turnosExistentes);

        return "carga_excel";
    }

    // Usa importarExcelSegmentosDiaUnico para la carga detallada
    @PostMapping("/procesar-excel-un-dia")
    public String procesarExcelUnDia(
            @RequestParam("file") MultipartFile file,
            @RequestParam("fechaCarga") String fechaCarga,
            RedirectAttributes redirectAttributes) {

        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Por favor, selecciona un archivo para cargar.");
            return "redirect:/api/admin/turnos/carga-excel-un-dia?fecha=" + fechaCarga;
        }

        try {
            LocalDate fechaArchivo = LocalDate.parse(fechaCarga);
            ExcelService.ImportResult resultado = excelService.importarExcelSegmentosDiaUnico(file, fechaArchivo);

            if (resultado.getGuardados() > 0) {
                redirectAttributes.addFlashAttribute("success",
                        "Importación detallada finalizada. Se guardaron " + resultado.getGuardados() + " segmentos de turno.");
            } else {
                redirectAttributes.addFlashAttribute("error",
                        "Importación fallida. Se guardaron 0 segmentos. Verifique que los códigos de turno en el Excel de detalles coincidan con los del archivo semanal.");
            }

            if (!resultado.getFilasSaltadas().isEmpty()) {
                redirectAttributes.addFlashAttribute("advertencia",
                        "Advertencia: Se saltaron " + resultado.getFilasSaltadas().size() + " filas. (Ej: " + resultado.getFilasSaltadas().get(0) + ")");
            }

            return "redirect:/api/admin/turnos/revision-turnos?fecha=" + fechaCarga;

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Error al procesar el archivo: " + e.getMessage());
            return "redirect:/api/admin/turnos/carga-excel-un-dia?fecha=" + fechaCarga;
        }
    }


    // ==========================================================
    // REVISIÓN DE TURNOS (MÉTODO MODIFICADO)
    // ==========================================================
    @GetMapping("/revision-turnos")
    public String mostrarRevisionTurnos(
            @RequestParam("fecha")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fecha,
            Model model) {

        List<Turno> turnosDelDia = turnoService.listarTurnosPorFecha(fecha);

        // --- 5. Lógica para Turnos Especiales ---
        // 5a. Obtener la lista completa de definiciones de turnos (MRT, MV, SLC, etc.)
        List<TipoTurno> tipos = tipoTurnoRepository.findAll();

        // 5b. Convertir la lista a un mapa para búsquedas rápidas en Thymeleaf
        Map<String, TipoTurno> tiposMap = tipos.stream()
                .collect(Collectors.toMap(TipoTurno::getCodigo, t -> t));

        model.addAttribute("fechaRevision", fecha);
        model.addAttribute("turnos", turnosDelDia);
        model.addAttribute("tiposMap", tiposMap); // <-- 6. Pasar el mapa a la vista

        return "revision_turnos";
    }

    @GetMapping("/editar/{id}")
    public String mostrarFormularioEdicion(@PathVariable Long id, Model model) {
        Optional<Turno> turnoOptional = turnoService.obtenerPorId(id);
        if (turnoOptional.isPresent()) {
            model.addAttribute("turno", turnoOptional.get());
            model.addAttribute("empleados", empleadoService.listarTodos());
            return "turno_form_edicion";
        }
        return "redirect:/api/admin/turnos/planificacion/calendario";
    }

    @PostMapping("/eliminar/{id}")
    public String eliminarTurno(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            turnoService.eliminarTurno(id);
            redirectAttributes.addFlashAttribute("success", "Turno eliminado correctamente.");
            return "redirect:/api/admin/turnos/planificacion/calendario";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al eliminar el turno: " + e.getMessage());
            return "redirect:/api/admin/turnos/planificacion/calendario";
        }
    }

    @GetMapping("/carga-semanal")
    public String mostrarFormularioCargaSemanal(Model model) {
        return "carga_semanal_form";
    }

    @GetMapping("/asignar-segmentos")
    public String mostrarFormularioAsignacionSegmentos(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            Model model) {

        LocalDate hoy = LocalDate.now();
        LocalDate inicioSemana = (fechaInicio == null) ?
                hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) :
                fechaInicio.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        LocalDate finSemana = inicioSemana.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        LocalDate semanaAnterior = inicioSemana.minusWeeks(1);
        LocalDate semanaSiguiente = inicioSemana.plusWeeks(1);

        List<Empleado> empleados = empleadoService.listarTodos();
        List<Turno> turnosExistentes = turnoService.listarTurnosPorSemanaYEmpleados(inicioSemana, finSemana, empleados);

        Map<Long, Map<LocalDate, String>> turnosPorEmpleadoYDia = turnosExistentes.stream()
                .filter(t -> t.getEmpleado() != null && t.getEmpleado().getId() != null)
                .collect(Collectors.groupingBy(
                        turno -> turno.getEmpleado().getId(),
                        Collectors.toMap(
                                Turno::getFechaTurno,
                                Turno::getCodigoTurno,
                                (existingValue, newValue) -> existingValue
                        )
                ));

        model.addAttribute("fechaInicio", inicioSemana);
        model.addAttribute("fechaFin", finSemana);
        model.addAttribute("semanaAnterior", semanaAnterior);
        model.addAttribute("semanaSiguiente", semanaSiguiente);
        model.addAttribute("empleados", empleados);
        model.addAttribute("turnosCargados", turnosPorEmpleadoYDia);

        return "asignacion_segmentos_form";
    }

    @PostMapping("/procesar-semanal")
    public String procesarExcelSemanal(
            @RequestParam("file") MultipartFile file,
            @RequestParam("fechaInicio") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            RedirectAttributes redirectAttributes) {

        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Por favor, selecciona un archivo para cargar.");
            return "redirect:/api/admin/turnos/asignar-segmentos?fechaInicio=" + fechaInicio;
        }

        try {
            ExcelService.ImportResult resultado = excelService.importarDesdeExcel(file, fechaInicio);

            redirectAttributes.addFlashAttribute("success",
                    "Planificación semanal procesada con éxito. Se guardaron " + resultado.getGuardados() + " registros.");

            if (!resultado.getFilasSaltadas().isEmpty()) {
                redirectAttributes.addFlashAttribute("advertencia",
                        "Advertencia: Se saltaron " + resultado.getFilasSaltadas().size() + " filas (DNI no encontrado o vacío).");
            }
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error",
                    "Error al procesar el archivo: " + e.getMessage());
        }
        return "redirect:/api/admin/turnos/asignar-segmentos?fechaInicio=" + fechaInicio;
    }
}