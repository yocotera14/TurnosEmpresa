package com.example.turnosempresa.controller;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    /**
     * Este método mapea la ruta '/home', que es la URL de éxito tras el login.
     * Redirige al panel correcto basado en el rol del usuario autenticado.
     * @return El nombre de la vista (admin o user_home).
     */
    @GetMapping("/home")
    public String home() {
        // Obtiene la información de autenticación del usuario actual
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        // Itera sobre los roles/autoridades del usuario
        for (GrantedAuthority authority : auth.getAuthorities()) {
            String role = authority.getAuthority();

            // Los roles en Spring Security tienen el prefijo "ROLE_" (ej: ROLE_ADMIN)
            if (role.equals("ROLE_ADMIN")) {
                // Si es administrador, devuelve la vista 'admin.html'
                return "admin";
            }
        }

        // Si no tiene el rol ADMIN (asumimos que es un USER estándar), devuelve 'user_home.html'
        return "user_home";
    }

    /**
     * Mapeo para la ruta raíz (opcional)
     */
    @GetMapping("/")
    public String root() {
        // Simplemente redirige a la página principal, que será protegida si el usuario está logueado
        // Si no está logueado, Spring Security lo llevará automáticamente a /login
        return "redirect:/home";
    }
}

