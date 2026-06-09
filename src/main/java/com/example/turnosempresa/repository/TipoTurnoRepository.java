// RUTA: src/main/java/com/example/turnosempresa/repository/TipoTurnoRepository.java

package com.example.turnosempresa.repository;

import com.example.turnosempresa.model.TipoTurno;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface TipoTurnoRepository extends JpaRepository<TipoTurno, Long> {

    // Lo usaremos en el ExcelService para actualizar si ya existe
    Optional<TipoTurno> findByCodigo(String codigo);
}