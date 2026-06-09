import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;

// --- CLASES Y INTERFACES MOCK/PLACEHOLDER (REEMPLAZAR POR TUS CLASES REALES) ---
// NOTA: Estas clases se incluyen aquí temporalmente. En un proyecto real,
// deberían estar en sus paquetes correspondientes (e.g., entity, repository, service).

// Entidad Empleado
class Empleado {
    private Long id;
    private String email;

    public Long getId() { return id; }
    // Asumiendo constructores y setters necesarios
}

// Entidad Turno
class Turno {
    // Campos del turno...
}

// Entidad Solicitud de Cambio de Turno
class SolicitudCambio {
    private Empleado empleado;

    public void setEmpleado(Empleado empleado) { this.empleado = empleado; }
    // Asumiendo constructores, getters y otros campos...
}

// Repositorio de Empleado
interface EmpleadoRepository {
    Optional<Empleado> findByEmail(String email);
    Optional<Empleado> findById(Long id);
    // Debes inyectar tu repositorio real aquí
}

// Servicio de Usuario (Empleado)
interface UserService {
    List<Turno> obtenerTurnosPorEmpleado(Long empleadoId);
    SolicitudCambio crearSolicitud(SolicitudCambio solicitud);
    List<SolicitudCambio> obtenerSolicitudesPorEmpleado(Long empleadoId);
    // Debes inyectar tu servicio real aquí
}
// --- FIN CLASES Y INTERFACES MOCK ---


/**
 * Controlador REST para manejar las peticiones de los usuarios autenticados
 * (ROLE_USER). Expone endpoints para obtener sus turnos y gestionar solicitudes
 * de cambio.
 */
@RestController
@RequestMapping("/user")
public class UserController {

    private final UserService userService;
    private final EmpleadoRepository empleadoRepository;

    // Inyección de dependencias (se asume que existen implementaciones de UserService y EmpleadoRepository)
    public UserController(UserService userService, EmpleadoRepository empleadoRepository) {
        this.userService = userService;
        this.empleadoRepository = empleadoRepository;
    }

    /**
     * Método de utilidad para obtener el ID del Empleado logueado a partir del contexto de seguridad de Spring.
     * Si el Empleado no se encuentra en la BD, lanza una excepción de error del servidor.
     *
     * @return El ID (Long) del Empleado logueado.
     */
    private Long obtenerEmpleadoIdLogueado() {
        // 1. Obtiene el email (username) del contexto de seguridad
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();

        String email;
        if (principal instanceof UserDetails) {
            email = ((UserDetails) principal).getUsername();
        } else {
            // Caso para un principal que no es UserDetails (e.g., anónimo o un token simple)
            email = principal.toString();
        }

        // 2. Busca el empleado en la BD para obtener su ID
        return empleadoRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Error: Empleado logueado no encontrado en BD. Verifique el mapeo usuario-empleado.")
                )
                .getId();
    }

    /** RUTA 1: Prueba de acceso USER **/
    @GetMapping("/prueba")
    public ResponseEntity<String> pruebaAcceso() {
        return ResponseEntity.ok("Acceso USER: Puedes ver tus horarios y solicitudes.");
    }

    /** RUTA 2: Ver Turnos del empleado logueado **/
    @GetMapping("/turnos")
    public ResponseEntity<List<Turno>> obtenerMisTurnos() {
        Long empleadoId = obtenerEmpleadoIdLogueado();
        // Llama al servicio para obtener los turnos asociados al ID del empleado
        List<Turno> turnos = userService.obtenerTurnosPorEmpleado(empleadoId);
        return ResponseEntity.ok(turnos);
    }

    /** RUTA 3: Crear una nueva solicitud de cambio (POST) **/
    @PostMapping("/solicitudes")
    public ResponseEntity<SolicitudCambio> crearSolicitud(@RequestBody SolicitudCambio solicitud) {
        Long empleadoId = obtenerEmpleadoIdLogueado();

        // Obtener la entidad Empleado de forma segura
        Empleado empleadoLogueado = empleadoRepository.findById(empleadoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        "Empleado no encontrado al intentar crear solicitud.")
                );

        // Asigna la entidad Empleado al objeto SolicitudCambio para mantener la integridad de la referencia
        // y asegurar que la solicitud está ligada al usuario logueado.
        solicitud.setEmpleado(empleadoLogueado);

        SolicitudCambio nuevaSolicitud = userService.crearSolicitud(solicitud);
        return ResponseEntity.ok(nuevaSolicitud);
    }

    /** RUTA 4: Ver Historial de solicitudes del empleado logueado (GET) **/
    @GetMapping("/solicitudes")
    public ResponseEntity<List<SolicitudCambio>> obtenerMisSolicitudes() {
        Long empleadoId = obtenerEmpleadoIdLogueado();
        // Llama al servicio para obtener las solicitudes asociadas al ID del empleado
        List<SolicitudCambio> solicitudes = userService.obtenerSolicitudesPorEmpleado(empleadoId);
        return ResponseEntity.ok(solicitudes);
    }
}