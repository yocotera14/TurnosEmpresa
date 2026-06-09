package com.example.turnosempresa.service;

import com.example.turnosempresa.model.Turno;
import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.repository.TurnoRepository;
import com.example.turnosempresa.exception.CargaTurnosExistenteException; // Se mantiene por si se usa en otros contextos

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class TurnoService {

    private static final Logger log = LoggerFactory.getLogger(TurnoService.class);

    private final TurnoRepository turnoRepository;

    public TurnoService(TurnoRepository turnoRepository) {
        this.turnoRepository = turnoRepository;
    }

    /**
     * Devuelve una lista de todos los registros de turnos diarios.
     */
    public List<Turno> listarTodos() {
        return turnoRepository.findAll();
    }

    /**
     * Obtiene un registro de turno diario por su ID.
     */
    public Optional<Turno> obtenerPorId(Long id) {
        return turnoRepository.findById(id);
    }

    /**
     * Obtiene todos los turnos asignados a una fecha específica.
     */
    public List<Turno> listarTurnosPorFecha(LocalDate fecha) {
        return turnoRepository.findByFechaTurno(fecha);
    }
    public List<Turno> findTurnosByEmpleadoEmail(String email) {
        // Llama al método del repositorio que Spring Data JPA implementa.
        return turnoRepository.findByEmpleadoEmail(email);
    }

    public List<Turno> findTurnosByEmpleadoEmailAndFechaTurno(String email, LocalDate fecha) {
        return turnoRepository.findByEmpleadoEmailAndFechaTurno(email, fecha);
    }
    /**
     * ✅ MÉTODO CRÍTICO: Usado por el controlador para llenar la tabla dinámica semanal.
     * Realiza una consulta eficiente buscando todos los turnos entre dos fechas y para un conjunto de empleados.
     */
    public List<Turno> listarTurnosPorSemanaYEmpleados(
            LocalDate inicioSemana,
            LocalDate finSemana,
            List<Empleado> empleados) {

        // Llama a la consulta eficiente del repositorio
        return turnoRepository.findAllByFechaTurnoBetweenAndEmpleadoIn(inicioSemana, finSemana, empleados);
    }

    /**
     * Guarda un único registro de turno diario.
     */
    public Turno guardarTurno(Turno turno) {
        return turnoRepository.save(turno);
    }

    /**
     * Método obsoleto: La lógica de guardado masivo debe hacerse en ExcelService usando saveAll (batching).
     * Este método solo recibe el lote final y lo guarda.
     */
    @Transactional
    public void cargarTurnosDesdeExcel(List<Turno> nuevosTurnos) throws CargaTurnosExistenteException {
        if (nuevosTurnos == null || nuevosTurnos.isEmpty()) {
            log.warn("⚠️ Lista de turnos vacía o nula.");
            return;
        }

        // Simplemente guardamos el lote completo, asumiendo que ExcelService ya gestionó la eliminación
        // de turnos antiguos y la validación de datos.
        log.info("📝 Guardando lote de {} turnos.", nuevosTurnos.size());
        turnoRepository.saveAll(nuevosTurnos);
        log.info("✅ Lote de turnos guardado correctamente.");
    }

    /**
     * Elimina un registro de turno diario por su ID.
     */
    public void eliminarTurno(Long id) {
        log.info("🗑️ Eliminando turno con ID {}", id);
        turnoRepository.deleteById(id);
    }
}