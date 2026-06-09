package com.example.turnosempresa.security;

import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.repository.EmpleadoRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
public class EmpleadoDetailsService implements UserDetailsService {

    private final EmpleadoRepository empleadoRepository;

    public EmpleadoDetailsService(EmpleadoRepository empleadoRepository) {
        this.empleadoRepository = empleadoRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        // ✅ Busca por EMAIL (usado como username de login)
        Empleado empleado = empleadoRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado: " + email));

        // --- CORRECCIÓN ---
        // Dado que tu clase Empleado YA IMPLEMENTA UserDetails,
        // debes devolver la instancia de Empleado directamente.
        // Spring Security usará los métodos getPassword(), getUsername(), etc.,
        // que ya están definidos en tu entidad Empleado.

        return empleado;

        /*
        // --- CÓDIGO ANTERIOR (INCORRECTO PARA TU ARQUITECTURA) ---
        // Mapea el rol
        List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                // ✅ Usa el campo 'rol_empleado' mapeado a getRol()
                new SimpleGrantedAuthority("ROLE_" + empleado.getRol().name())
        );

        // Retorna el objeto UserDetails genérico
        return new org.springframework.security.core.userdetails.User(
                empleado.getEmail(),             // Username
                empleado.getContrasenaHash(),    // ✅ Contraseña hasheada (Campo corregido)
                empleado.isActivo(),             // Cuenta activa
                true, true, true,
                authorities
        );
        */
    }
}