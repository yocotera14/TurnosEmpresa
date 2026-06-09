package com.example.turnosempresa.repository;

import com.example.turnosempresa.model.Turno;
import com.example.turnosempresa.model.Empleado;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TurnoRepository extends JpaRepository<Turno, Long> {

    List<Turno> findByFechaTurno(LocalDate fecha);
    Optional<Turno> findById(Long id);
    List<Turno> findByEmpleadoEmail(String email);

    // ✅ Consulta eficiente para la tabla dinámica semanal
    List<Turno> findAllByFechaTurnoBetweenAndEmpleadoIn(LocalDate startDate, LocalDate endDate, List<Empleado> empleados);

    // --- ✅ NUEVO MÉTODO AÑADIDO ---
    // Busca todos los segmentos (Turnos) para un empleado en una fecha específica
    List<Turno> findByEmpleadoEmailAndFechaTurno(String email, LocalDate fecha);
}