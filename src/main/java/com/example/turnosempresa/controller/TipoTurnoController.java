package com.example.turnosempresa.controller;

import com.example.turnosempresa.model.TipoTurno;
import com.example.turnosempresa.repository.TipoTurnoRepository;
import com.example.turnosempresa.service.ExcelService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/api/admin/turnos-especiales")
@RequiredArgsConstructor
public class TipoTurnoController {

    private final TipoTurnoRepository tipoTurnoRepository;
    private final ExcelService excelService;

    @GetMapping
    public String mostrarFormulario(Model model) {
        List<TipoTurno> tiposActuales = tipoTurnoRepository.findAll();
        model.addAttribute("tiposDeTurno", tiposActuales);
        return "turnos_especiales";
    }

    @PostMapping("/cargar-excel")
    public String cargarExcelEspeciales(@RequestParam("file") MultipartFile file,
                                        RedirectAttributes redirectAttributes) {
        if (file.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Por favor, selecciona un archivo Excel.");
            return "redirect:/api/admin/turnos-especiales";
        }

        try {
            ExcelService.ImportResult resultado = excelService.importarTurnosEspeciales(file);
            redirectAttributes.addFlashAttribute("success", "Se procesaron " + resultado.getGuardados() + " definiciones de turnos.");

            if (!resultado.getFilasSaltadas().isEmpty()) {
                redirectAttributes.addFlashAttribute("advertencia", "Se saltaron " + resultado.getFilasSaltadas().size() + " filas.");
            }

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Error al procesar el archivo: " + e.getMessage());
        }

        return "redirect:/api/admin/turnos-especiales";
    }
}