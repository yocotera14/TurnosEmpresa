package com.example.turnosempresa.config;

import com.example.turnosempresa.model.Empleado; // Usamos Empleado
import com.example.turnosempresa.model.Rol;    // Usamos Rol Enum
import com.example.turnosempresa.repository.EmpleadoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class DataLoader {

    private final EmpleadoRepository empleadoRepository;
    private final PasswordEncoder passwordEncoder;

    @Bean
    public CommandLineRunner initDatabase() {
        return args -> {
            // Verifica si ya existe un administrador por email de prueba
            if (empleadoRepository.findByEmail("admin@empresa.com").isEmpty()) {
                Empleado admin = new Empleado();
                admin.setNombre("Admin");
                admin.setApellido("Sistema");
                admin.setDni("12345678");

                // 🔑 CREDENCIALES
                admin.setEmail("admin@empresa.com"); // Usado como login/username
                admin.setContrasenaHash(passwordEncoder.encode("password")); // Contraseña: 'password'

                admin.setRol(Rol.ADMIN); // Asigna el rol de administrador
                admin.setActivo(true);

                empleadoRepository.save(admin);
                System.out.println("========================================================================");
                System.out.println("✅ USUARIO ADMIN DE PRUEBA CREADO: Email: admin@empresa.com | Contraseña: password");
                System.out.println("========================================================================");
            }
        };
    }
}