package com.example.turnosempresa.repository;

import com.example.turnosempresa.model.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EmpleadoRepository extends JpaRepository<Empleado, Long> {

    Optional<Empleado> findByEmail(String email);
    Optional<Empleado> findByDni(String dni);
}