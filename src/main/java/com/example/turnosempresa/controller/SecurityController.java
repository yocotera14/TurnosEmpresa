package com.example.turnosempresa.controller;

import org.springframework.stereotype.Controller; // Usamos @Controller, no @RestController
import org.springframework.web.bind.annotation.GetMapping;

@Controller // Importante: usamos @Controller para devolver vistas (HTML)
public class SecurityController {

    // Mapea la ruta /login y devuelve el nombre de la vista 'login.html'
    @GetMapping("/login")
    public String login() {
        // Thymeleaf buscará el archivo en src/main/resources/templates/login.html
        return "login";
    }
}
