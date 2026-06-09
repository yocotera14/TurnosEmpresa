package com.example.turnosempresa.controller;

import com.example.turnosempresa.model.Empleado;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Este controlador maneja las peticiones relacionadas con vistas HTML
 * para la gestión de empleados (CRUD básico, formularios).
 */
@Controller
@RequestMapping("/empleados") // O la ruta que uses para acceder al formulario
public class EmpleadoMVCController {

    // Aquí inyectarías tu EmpleadoService si necesitaras guardar o buscar datos.
    // private final EmpleadoService empleadoService;

    // ... Constructor ...

    /**
     * Muestra el formulario para crear un nuevo usuario o editar uno existente.
     * Esta es la ruta que dispara el error THYMELEAF si el objeto 'usuario' es nulo.
     * En la línea 34 de tu 'usuario_form.html', se espera que 'usuario' exista.
     */
    @GetMapping("/formulario") // Ej: GET /empleados/formulario
    public String showForm(Model model) {

        // ** SOLUCIÓN AL ERROR DE THYMELEAF:**
        // Siempre inyecta un objeto 'usuario' al modelo, incluso si es nuevo.
        // Asegúrate de que tu plantilla Thymeleaf usa 'usuario' como nombre de objeto.
        model.addAttribute("usuario", new Empleado());

        // Retorna el nombre de la plantilla HTML (sin la extensión .html)
        return "usuario_form";
    }

    // Si tienes un método para EDITAR, también debes inyectar el objeto:
    // @GetMapping("/editar/{id}")
    // public String showEditForm(@PathVariable Long id, Model model) {
    //    Empleado empleado = empleadoService.findById(id).orElseThrow(...);
    //    model.addAttribute("usuario", empleado);
    //    return "usuario_form";
    // }

    // ... otros métodos (guardar, eliminar, listar) ...
}
