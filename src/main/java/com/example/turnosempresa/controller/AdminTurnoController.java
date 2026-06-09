package com.example.turnosempresa.controller;

import com.example.turnosempresa.service.ExcelService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;

@Controller
@RequestMapping("/admin/turnos")
public class AdminTurnoController {

    private final ExcelService excelService;

    // Inyección por constructor
    public AdminTurnoController(ExcelService excelService) {
        this.excelService = excelService;
    }

    @GetMapping
    public String mostrarPaginaSubida() {
        return "admin_turnos";
    }

    @PostMapping("/subir")
    public String subirExcelTurnos(@RequestParam("file") MultipartFile file,
                                   @RequestParam("fechaTurno")
                                   @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaTurno,
                                   Model model) {
        try {
            // ✅ CORRECCIÓN FINAL: Pasamos el archivo y la fecha al servicio
            excelService.importarDesdeExcel(file, fechaTurno);

            model.addAttribute("mensaje", "✅ Turnos cargados correctamente para la fecha " + fechaTurno);
            model.addAttribute("registrosCargados", "Verifica los turnos en la base de datos.");
            model.addAttribute("fechaTurno", fechaTurno);

        } catch (Exception e) {
            model.addAttribute("mensaje", "❌ Error al procesar el archivo: " + e.getMessage());
        }

        return "admin_turnos";
    }
}