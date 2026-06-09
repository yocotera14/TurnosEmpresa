// RUTA: ACTUAL/web1/app_horarios/TurnosEmpresa/src/main/java/com/example/turnosempresa/service/ExcelService.java

package com.example.turnosempresa.service;

import com.example.turnosempresa.model.Turno;
import com.example.turnosempresa.model.Empleado;
import com.example.turnosempresa.model.TipoTurno;
import com.example.turnosempresa.repository.TurnoRepository;
import com.example.turnosempresa.repository.EmpleadoRepository;
import com.example.turnosempresa.repository.TipoTurnoRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.EncryptedDocumentException;
import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalTime;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern; // <-- ¡ESTA ES LA CORRECCIÓN!


@Service
@RequiredArgsConstructor
public class ExcelService {

    private final EmpleadoRepository empleadoRepository;
    private final TurnoRepository turnoRepository;
    private final TipoTurnoRepository tipoTurnoRepository;

    private final DataFormatter dataFormatter = new DataFormatter();

    // El Patrón ya no debe marcar error gracias a la importación
    private static final Pattern TIME_PATTERN = Pattern.compile("(\\d{1,2}:\\d{2})");


    /**
     * IMPORTADOR SEMANAL (Existente)
     */
    public ImportResult importarDesdeExcel(MultipartFile file, LocalDate fechaInicio) {
        List<String> filasSaltadas = new ArrayList<>();
        List<Turno> turnosParaGuardar = new ArrayList<>();
        int guardados = 0;
        int rowCount = 0;
        int[] indicesDias = {6, 7, 8, 9, 10, 11, 12};

        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            int firstDataRow = sheet.getFirstRowNum() + 1;

            for (int i = firstDataRow; i <= sheet.getLastRowNum(); i++) {
                rowCount = i + 1;
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String dniRaw = safeGetCellString(row.getCell(0));
                String dni = dniRaw.replace("D", "").replace("d", "").trim();

                Optional<Empleado> empleadoOpt = empleadoRepository.findByDni(dni);
                if (empleadoOpt.isEmpty()) {
                    filasSaltadas.add("Fila " + rowCount + ": Empleado no encontrado con DNI -> " + dni);
                    continue;
                }
                Empleado empleado = empleadoOpt.get();

                String tipo = safeGetCellString(row.getCell(2));
                String bas = safeGetCellString(row.getCell(3));
                String cond = safeGetCellString(row.getCell(4));
                String saldo = safeGetCellString(row.getCell(5));

                for (int j = 0; j < indicesDias.length; j++) {
                    int colIndex = indicesDias[j];
                    String codigoRaw = safeGetCellString(row.getCell(colIndex));
                    String codigoTurno = limpiarCeldaTurno(codigoRaw);
                    LocalDate fechaTurno = fechaInicio.plusDays(j);

                    if (!codigoTurno.isEmpty()) {
                        Turno turno = Turno.builder()
                                .empleado(empleado)
                                .fechaTurno(fechaTurno)
                                .codigoTurno(codigoTurno)
                                .saldo(saldo)
                                .tipo(tipo)
                                .bas(bas)
                                .cond(cond)
                                .build();
                        turnosParaGuardar.add(turno);
                        guardados++;
                    }
                }
            }

            if (!turnosParaGuardar.isEmpty()) {
                LocalDate finSemana = fechaInicio.plusDays(6);
                List<Empleado> empleadosEnExcel = turnosParaGuardar.stream().map(Turno::getEmpleado).distinct().collect(Collectors.toList());
                List<Turno> turnosViejos = turnoRepository.findAllByFechaTurnoBetweenAndEmpleadoIn(fechaInicio, finSemana, empleadosEnExcel);
                if(!turnosViejos.isEmpty()) {
                    turnoRepository.deleteAll(turnosViejos);
                }
                turnoRepository.saveAll(turnosParaGuardar);
            }

        } catch (Exception e) {
            throw new RuntimeException("Error al procesar Excel semanal (Fila " + rowCount + "): " + e.getMessage(), e);
        }

        return new ImportResult(guardados, filasSaltadas);
    }


    /**
     * IMPORTADOR DIARIO (Lógica corregida para NO BORRAR turnos de otros empleados)
     */
    public ImportResult importarExcelSegmentosDiaUnico(MultipartFile file, LocalDate fechaCarga) {
        List<String> filasSaltadas = new ArrayList<>();
        List<Turno> segmentosParaGuardar = new ArrayList<>();
        int guardados = 0;
        int rowCount = 0;

        List<Turno> turnosExistentesHoy = turnoRepository.findByFechaTurno(fechaCarga);

        Map<String, Empleado> mapaTurnoAEmpleado = turnosExistentesHoy.stream()
                .filter(t -> t.getEmpleado() != null && t.getCodigoTurno() != null)
                .collect(Collectors.toMap(
                        Turno::getCodigoTurno,
                        Turno::getEmpleado,
                        (emp1, emp2) -> emp1
                ));

        if (turnosExistentesHoy.isEmpty()) {
            filasSaltadas.add("No se encontraron turnos semanales base para la fecha " + fechaCarga + ".");
        }

        Set<Long> idEmpleadosProcesados = new HashSet<>();

        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            int firstDataRow = sheet.getFirstRowNum() + 1;

            for (int i = firstDataRow; i <= sheet.getLastRowNum(); i++) {
                rowCount = i + 1;
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String codigoTurnoDetalle = safeGetCellString(row.getCell(0));

                Empleado empleadoAsignado = mapaTurnoAEmpleado.get(codigoTurnoDetalle);

                if (empleadoAsignado == null) {
                    filasSaltadas.add("Fila " + rowCount + ": No se encontró un empleado asignado al código '" + codigoTurnoDetalle + "' en el archivo semanal.");
                    continue;
                }

                idEmpleadosProcesados.add(empleadoAsignado.getId());

                Turno turnoSegmento = Turno.builder()
                        .empleado(empleadoAsignado)
                        .fechaTurno(fechaCarga)
                        .codigoTurno(codigoTurnoDetalle)
                        .toma(safeGetCellString(row.getCell(1)))
                        .deja(safeGetCellString(row.getCell(2)))
                        .aplica(safeGetCellString(row.getCell(3)))
                        .horaInicioEfectiva(safeGetCellTime(row.getCell(4)))
                        .horaFinEfectiva(safeGetCellTime(row.getCell(5)))
                        .procede(safeGetCellString(row.getCell(6)))
                        .carreraConducir(safeGetCellString(row.getCell(7)))
                        .origen(safeGetCellString(row.getCell(8)))
                        .destino(safeGetCellString(row.getCell(9)))
                        .horaSalidaSegmento(safeGetCellTime(row.getCell(10)))
                        .horaLlegadaSegmento(safeGetCellTime(row.getCell(11)))
                        .trenContinuaRef(safeGetCellString(row.getCell(12)))
                        .tipoTurno(safeGetCellString(row.getCell(13)))
                        .refBandera(safeGetCellString(row.getCell(14)))
                        .numeroCarreras(safeGetCellInt(row.getCell(15)))
                        .notas(safeGetCellString(row.getCell(16)))
                        .build();

                segmentosParaGuardar.add(turnoSegmento);
                guardados++;
            }

            if (!idEmpleadosProcesados.isEmpty()) {
                List<Turno> turnosSimplesParaBorrar = turnosExistentesHoy.stream()
                        .filter(turno -> turno.getEmpleado() != null &&
                                idEmpleadosProcesados.contains(turno.getEmpleado().getId()) &&
                                (turno.getToma() == null || turno.getToma().isEmpty()))
                        .collect(Collectors.toList());

                if (!turnosSimplesParaBorrar.isEmpty()) {
                    turnoRepository.deleteAll(turnosSimplesParaBorrar);
                }
            }

            if (!segmentosParaGuardar.isEmpty()) {
                turnoRepository.saveAll(segmentosParaGuardar);
            }

        } catch (Exception e) {
            throw new RuntimeException("Error al procesar Excel detallado (Fila " + rowCount + "): " + e.getMessage(), e);
        }

        return new ImportResult(guardados, filasSaltadas);
    }


    // ==========================================================
    // MÉTODO: IMPORTADOR DE TURNOS ESPECIALES (REFORZADO)
    // ==========================================================
    /**
     * Procesa el Excel de Turnos Especiales (Definiciones).
     */
    public ImportResult importarTurnosEspeciales(MultipartFile file) {
        List<String> filasSaltadas = new ArrayList<>();
        List<TipoTurno> tiposParaGuardar = new ArrayList<>();
        int guardados = 0;
        int rowCount = 0;

        try (InputStream is = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(is)) {

            Sheet sheet = workbook.getSheetAt(0);
            int firstDataRow = sheet.getFirstRowNum() + 1;

            for (int i = firstDataRow; i <= sheet.getLastRowNum(); i++) {
                rowCount = i + 1;
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String codigo = safeGetCellString(row.getCell(0));

                if (codigo.isEmpty() || codigo.equalsIgnoreCase("Nombre Turno") || codigo.contains("TURNOS ESPECIALES") || codigo.contains("TURNO CONDUCTORES MANIOBRISTAS") || codigo.contains("TURNOS A LA ORDEN")) {
                    continue;
                }

                String col1 = safeGetCellString(row.getCell(1));
                String col2 = safeGetCellString(row.getCell(2));
                String base = safeGetCellString(row.getCell(3));

                // Intentamos leer las horas de forma robusta
                LocalTime inicioHora = safeGetCellTime(row.getCell(1));
                LocalTime finHora = safeGetCellTime(row.getCell(2));

                String descripcion = null;

                // --- Lógica clave: Determinar si es día libre ---
                // Si la hora de inicio es nula, SÍ es un día libre (ej. SLC, CURSO VIRTUAL).
                boolean esDiaLibre = (inicioHora == null);

                if (esDiaLibre) {
                    // Si no hay hora, la Col 1 (Inicio) es la descripción completa (ej. "Sin Licencia de condcir").
                    descripcion = col1;
                } else if (col1 != null && !col1.trim().isEmpty()) {
                    // Si SÍ hay hora, pero la Col 1 contiene texto adicional (ej. EMO, 07:30 HRS (EN AYUNAS)).
                    // Si el texto de Col 1 no es solo la hora (ej. "6:00"), guardamos el texto como descripción.
                    if (!col1.matches("^\\d{1,2}:\\d{2}.*")) {
                        descripcion = col1;
                    }
                }

                TipoTurno tipoTurno = tipoTurnoRepository.findByCodigo(codigo)
                        .orElse(new TipoTurno());

                tipoTurno.setCodigo(codigo);
                tipoTurno.setHoraInicio(inicioHora);
                tipoTurno.setHoraFin(finHora);
                tipoTurno.setBase(base.isEmpty() ? null : base);
                tipoTurno.setEsDiaLibre(esDiaLibre);

                if (descripcion != null) {
                    tipoTurno.setDescripcion(descripcion);
                } else {
                    tipoTurno.setDescripcion(null);
                }

                tiposParaGuardar.add(tipoTurno);
                guardados++;
            }

            if (!tiposParaGuardar.isEmpty()) {
                tipoTurnoRepository.saveAll(tiposParaGuardar);
            }

        } catch (Exception e) {
            throw new RuntimeException("Error al procesar Excel de Turnos Especiales (Fila " + rowCount + "): " + e.getMessage(), e);
        }

        return new ImportResult(guardados, filasSaltadas);
    }


    // --- MÉTODOS UTILITARIOS UNIFICADOS ---

    /**
     * ✅ MÉTODO UNIFICADO
     * Intenta extraer una hora (LocalTime) de una celda, manejando formatos de Excel y texto.
     */
    private LocalTime safeGetCellTime(Cell cell) {
        if (cell == null) {
            return null;
        }

        try {
            // 1. Manejo de formato de hora nativo de Excel
            if (cell.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalTime();
            }

            // 2. Manejo de texto y números sin formato de hora
            String rawString = safeGetCellString(cell);
            if (rawString.isBlank()) {
                return null;
            }

            // Buscamos patrones HH:mm o H:mm usando regex
            Matcher matcher = TIME_PATTERN.matcher(rawString);
            if (matcher.find()) {
                String timeCandidate = matcher.group(1);

                // Aseguramos que tenga 5 caracteres (HH:mm) para el parseo
                if (timeCandidate.length() == 4) { // H:mm (ej. 6:00)
                    timeCandidate = "0" + timeCandidate;
                }

                // Aseguramos que sea HH:mm:00
                if (timeCandidate.length() == 5) {
                    return LocalTime.parse(timeCandidate + ":00");
                }
            }

            return null; // No se encontró un patrón de hora válido
        } catch (Exception e) {
            return null;
        }
    }


    private String safeGetCellString(Cell cell) {
        if (cell == null) {
            return "";
        }
        return dataFormatter.formatCellValue(cell).trim();
    }

    private Integer safeGetCellInt(Cell cell) {
        if (cell == null) return null;
        if (cell.getCellType() == CellType.NUMERIC) {
            return (int) cell.getNumericCellValue();
        }
        try {
            return Integer.parseInt(safeGetCellString(cell));
        } catch (NumberFormatException e) {
            return null;
        }
    }


    private String limpiarCeldaTurno(String val) {
        if (val == null) return "";
        val = val.trim();
        if (val.equalsIgnoreCase("D")) return "";
        return val;
    }

    public static class ImportResult {
        private final int guardados;
        private final List<String> filasSaltadas;
        public ImportResult(int guardados, List<String> filasSaltadas) {
            this.guardados = guardados;
            this.filasSaltadas = filasSaltadas;
        }
        public int getGuardados() { return guardados; }
        public List<String> getFilasSaltadas() { return filasSaltadas; }
    }
}