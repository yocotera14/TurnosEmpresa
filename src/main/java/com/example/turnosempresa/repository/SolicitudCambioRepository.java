package com.example.turnosempresa.repository;

import com.example.turnosempresa.model.SolicitudCambio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SolicitudCambioRepository extends JpaRepository<SolicitudCambio, Long> {

    // 1. Historial del empleado (Solicitudes enviadas por él)
    List<SolicitudCambio> findByEmpleadoIdOrderByFechaSolicitudDesc(Long empleadoId);

    // 2. Notificaciones/Acciones pendientes (Solicitudes recibidas por él, estado PENDIENTE)
    List<SolicitudCambio> findByColegaIdAndEstadoOrderByFechaSolicitudDesc(Long colegaId, String estado);

    // 3. Reporte Admin (Todas las solicitudes por estado)
    List<SolicitudCambio> findByEstadoOrderByFechaSolicitudDesc(String estado);
}