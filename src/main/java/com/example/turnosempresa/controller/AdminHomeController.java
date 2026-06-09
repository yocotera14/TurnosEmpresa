package com.example.turnosempresa.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminHomeController {

    // ✅ Mapea la URL principal /admin/home a la plantilla "admin"
    @GetMapping("/admin/home")
    public String showAdminPanel() {
        return "admin"; // Retorna la plantilla Thymeleaf admin.html
    }
}