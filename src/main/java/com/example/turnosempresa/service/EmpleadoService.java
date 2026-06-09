package com.example.turnosempresa.service;

import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.repository.EmpleadoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder; // Inyectado para hasheo
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EmpleadoService {

    private final EmpleadoRepository empleadoRepository;
    private final PasswordEncoder passwordEncoder; // Inyectado para hashear

    public List<Empleado> listarTodos() {
        return empleadoRepository.findAll();
    }

    public Empleado findById(Long id) {
        return empleadoRepository.findById(id).orElse(null);
    }

    /**
     * Guarda un nuevo empleado, hasheando su contraseña.
     */
    public Empleado guardar(Empleado empleado) {
        // La contraseña debe ser hasheada antes de guardar
        String rawPassword = empleado.getContrasenaHash();
        if (rawPassword != null && !rawPassword.isEmpty()) {
            empleado.setContrasenaHash(passwordEncoder.encode(rawPassword));
        } else if (empleado.getId() == null) {
            // Si es un nuevo registro y la contraseña está vacía, lanzar error o asignar una por defecto
            throw new IllegalArgumentException("La contraseña es obligatoria para un nuevo empleado.");
        }
        return empleadoRepository.save(empleado);
    }

    /**
     * Actualiza un empleado existente (manejando el cambio opcional de contraseña).
     */
    public Empleado actualizar(Long id, Empleado empleadoDetalles) {
        Empleado empleadoExistente = empleadoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Empleado no encontrado con ID: " + id));

        // 1. Manejar la Contraseña: SOLO se actualiza si el campo NO está vacío.
        String nuevaContrasena = empleadoDetalles.getContrasenaHash();
        if (nuevaContrasena != null && !nuevaContrasena.isEmpty()) {
            empleadoExistente.setContrasenaHash(passwordEncoder.encode(nuevaContrasena));
        }

        // 2. Actualizar el resto de los campos (del formulario)
        empleadoExistente.setNombre(empleadoDetalles.getNombre());
        empleadoExistente.setApellido(empleadoDetalles.getApellido());
        empleadoExistente.setEmail(empleadoDetalles.getEmail());
        empleadoExistente.setDni(empleadoDetalles.getDni());
        empleadoExistente.setRol(empleadoDetalles.getRol());
        empleadoExistente.setActivo(empleadoDetalles.isActivo());

        return empleadoRepository.save(empleadoExistente);
    }
    // En EmpleadoService.java (debes añadirlo)
    public Empleado findByEmail(String email) {
        return empleadoRepository.findByEmail(email).orElse(null);
    }
    public void deleteById(Long id) {
        empleadoRepository.deleteById(id);
    }
}