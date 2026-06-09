package com.example.turnosempresa.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                // Deshabilitar CSRF para API, aunque podría ser necesario para formularios MVC
                // Si tienes problemas de seguridad en el formulario POST, considera re-habilitarlo
                .csrf(csrf -> csrf.disable())

                .authorizeHttpRequests(auth -> auth
                        // Rutas públicas (login y landing page)
                        .requestMatchers("/login", "/").permitAll()

                        // CLAVE: Permite acceso a todos los recursos estáticos (CSS, JS, imágenes)
                        .requestMatchers("/css/**", "/js/**", "/img/**").permitAll()

                        // Rutas de ADMINISTRADOR: incluye la API de administración y el controlador MVC /empleados/
                        // Esto permite a los ADMINS acceder al formulario GET /empleados/nuevo
                        .requestMatchers("/api/admin/**", "/empleados/**").hasRole("ADMIN") // <-- CAMBIO CLAVE AQUÍ

                        // Rutas de USUARIO
                        .requestMatchers("/api/user/**").hasRole("USER")

                        // Cualquier otra solicitud requiere autenticación
                        .anyRequest().authenticated()
                )

                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        // Redirigir al home (o la página principal después del login)
                        .defaultSuccessUrl("/home", true)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }
}

