package com.example.turnosempresa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Agrega o verifica estas:
import org.springframework.boot.CommandLineRunner; // Necesaria para el método runPasswordGenerator
import org.springframework.context.annotation.Bean;      // Necesaria para el método runPasswordGenerator
import org.springframework.security.crypto.password.PasswordEncoder; // Necesaria para la i

@SpringBootApplication
public class TurnosEmpresaApplication {

    public static void main(String[] args) {
        SpringApplication.run(TurnosEmpresaApplication.class, args);
    }


}