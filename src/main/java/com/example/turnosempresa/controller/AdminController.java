package com.example.turnosempresa.controller;

import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.model.SolicitudCambio;
import com.example.turnosempresa.service.EmpleadoService;
import com.example.turnosempresa.service.ExcelService;
import com.example.turnosempresa.repository.SolicitudCambioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Comparator;
import java.time.LocalDate;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final EmpleadoService empleadoService;
    private final ExcelService excelService;
    private final SolicitudCambioRepository solicitudCambioRepository;

    // DTO para simplificar la respuesta del reporte de solicitudes
    public record ReporteSolicitudDTO(
            Long id,
            String solicitante,
            String colega,
            String estado,
            String detalles,
            LocalDate fechaSolicitud,
            int semana,
            int anio
    ) {}


    // ==============================================
    //             MÓDULO DE GESTIÓN DE EMPLEADOS
    // ==============================================

    @GetMapping("/usuarios/crear")
    public String mostrarFormularioRegistro(Model model) {
        model.addAttribute("usuario", new Empleado());
        return "usuario_form";
    }

    @GetMapping("/usuarios/ver")
    public String mostrarListaUsuarios(Model model) {
        List<Empleado> listaEmpleados = empleadoService.listarTodos();
        model.addAttribute("usuarios", listaEmpleados);
        return "usuario_list";
    }

    @GetMapping("/usuarios/editar/{id}")
    public String mostrarFormularioEdicion(@PathVariable Long id, Model model) {

        Empleado empleadoAEditar = empleadoService.findById(id);

        if (empleadoAEditar == null) {
            return "redirect:/api/admin/usuarios/ver?error=empleado_no_encontrado";
        }

        model.addAttribute("usuario", empleadoAEditar);
        return "usuario_form";
    }

    @PostMapping("/usuarios/guardar")
    public String guardarUsuario(@ModelAttribute("usuario") Empleado empleado, Model model) {
        try {
            if (empleado.getId() == null) {
                empleadoService.guardar(empleado);
            } else {
                empleadoService.actualizar(empleado.getId(), empleado);
            }
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("usuario", empleado);
            return "usuario_form";
        } catch (Exception e) {
            model.addAttribute("error", "Error inesperado al guardar: " + e.getMessage());
            model.addAttribute("usuario", empleado);
            return "usuario_form";
        }

        return "redirect:/api/admin/usuarios/ver";
    }

    @PostMapping("/usuarios/eliminar/{id}")
    public String eliminarUsuario(@PathVariable Long id, RedirectAttributes redirectAttributes) {

        try {
            empleadoService.deleteById(id);
            redirectAttributes.addFlashAttribute("success",
                    "El usuario con ID " + id + " ha sido eliminado correctamente.");

        } catch (Exception e) {
            String mensajeError = "No se pudo eliminar el usuario (posiblemente esté asociado a turnos o solicitudes).";
            redirectAttributes.addFlashAttribute("error", mensajeError);
        }

        return "redirect:/api/admin/usuarios/ver";
    }

    // ==============================================
    //             MÓDULO DE REPORTES (NUEVO)
    // ==============================================

    /**
     * Muestra el reporte de solicitudes ACEPTADAS y PENDIENTES.
     * Mapeado a: /api/admin/solicitudes/reporte
     */
    @GetMapping("/solicitudes/reporte")
    public String showSolicitudesReporte(Model model) {

        List<SolicitudCambio> solicitudesAceptadas = solicitudCambioRepository.findByEstadoOrderByFechaSolicitudDesc("ACEPTADA");
        List<SolicitudCambio> solicitudesPendientes = solicitudCambioRepository.findByEstadoOrderByFechaSolicitudDesc("PENDIENTE");

        // Función de mapeo (usando el DTO local)
        java.util.function.Function<SolicitudCambio, ReporteSolicitudDTO> mapToDto = s -> new ReporteSolicitudDTO(
                s.getId(),
                s.getEmpleado().getNombre() + " " + s.getEmpleado().getApellido(),
                s.getColega().getNombre() + " " + s.getColega().getApellido(),
                s.getEstado(),
                s.getDetalles(),
                s.getFechaSolicitud(),
                s.getSemana(),
                s.getAnio()
        );

        List<ReporteSolicitudDTO> reporteAceptadas = solicitudesAceptadas.stream()
                .map(mapToDto)
                .collect(Collectors.toList());

        List<ReporteSolicitudDTO> reportePendientes = solicitudesPendientes.stream()
                .map(mapToDto)
                .collect(Collectors.toList());

        model.addAttribute("reporteAceptadas", reporteAceptadas);
        model.addAttribute("reportePendientes", reportePendientes);

        return "admin_solicitudes_reporte"; // Nueva plantilla
    }


    // ==============================================
    //           MÓDULO DE GESTIÓN DE TURNOS (Ejemplo)
    // ==============================================

    @GetMapping("/turnos/carga-excel")
    public String mostrarFormularioCarga(Model model) {
        model.addAttribute("empleados", empleadoService.listarTodos());
        return "carga_excel";
    }

    // Este mapping se movió a AdminHomeController
    // @GetMapping("/admin/home")
    // public String showAdminPanel() {
    //     return "admin";
    // }

}