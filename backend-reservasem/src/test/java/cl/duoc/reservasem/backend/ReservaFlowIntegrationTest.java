package cl.duoc.reservasem.backend;

import cl.duoc.reservasem.backend.entity.UsuarioEntity;
import cl.duoc.reservasem.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:reservasem_test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ReservaFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Test
    void flujoBidireccionalCompletoEstudianteYAdministrador() throws Exception {
        String reservaJson = """
                {
                  "canchaId": 1,
                  "nombreCancha": "Cancha de Fútbol Principal (Estadio Militar)",
                  "fecha": "2026-12-01",
                  "diaSemana": "Martes",
                  "bloqueHorario": "16:15 - 17:45",
                  "rutSolicitante": "20.111.222-3",
                  "nombreSolicitante": "Cadete Prueba",
                  "correoSolicitante": "cadete@escuelamilitar.cl",
                  "tipoInstitucion": "Cadete Escuela Militar",
                  "motivo": "Entrenamiento Selección",
                  "estado": "PENDIENTE",
                  "codigoPase": "EM-PASE-TEST-001",
                  "folio": "FOLIO-EM-TEST0001",
                  "cantidadAsistentes": 18
                }
                """;

        // 1. Estudiante crea reserva
        mockMvc.perform(post("/api/v1/reservas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reservaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.folio").value("FOLIO-EM-TEST0001"))
                .andExpect(jsonPath("$.estado").value("PENDIENTE"));

        // 2. Administrador consulta reservas y aprueba por folio
        mockMvc.perform(patch("/api/v1/reservas/FOLIO-EM-TEST0001/estado")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"APROBADA\",\"observacion\":\"Autorizada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("APROBADA"));

        // 3. Estudiante consulta sus reservas por correo y recibe estado APROBADA
        mockMvc.perform(get("/api/v1/reservas").param("correo", "cadete@escuelamilitar.cl"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].folio").value("FOLIO-EM-TEST0001"))
                .andExpect(jsonPath("$[0].estado").value("APROBADA"));

        // 4. Healthcheck responde 200 OK
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void flujoRegistroYLoginConBcryptYPrevencionDeDuplicados() throws Exception {
        String registerJson = """
                {
                  "correo": "nuevo.cadete@escuelamilitar.cl",
                  "contrasena": "claveSegura2026",
                  "nombre": "Cadete Nuevo Test",
                  "rol": "USUARIO",
                  "tipoSolicitante": "Cadete Escuela Militar • 2da Compañía"
                }
                """;

        // 1. Registro exitoso (201 Created)
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.correo").value("nuevo.cadete@escuelamilitar.cl"))
                .andExpect(jsonPath("$.usuario.estadoCuenta").value("APROBADO"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Verifica que la contraseña quedó hasheada con BCrypt en la BD
        UsuarioEntity guardado = usuarioRepository.findByCorreoIgnoreCase("nuevo.cadete@escuelamilitar.cl")
                .orElseThrow();
        assertNotEquals("claveSegura2026", guardado.getContrasena());
        assertTrue(guardado.getContrasena().startsWith("$2"));

        // 2. Registro duplicado rechazado (409 Conflict)
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").exists());

        // 3. Login válido con contraseña correcta (200 OK)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"nuevo.cadete@escuelamilitar.cl\",\"contrasena\":\"claveSegura2026\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.nombre").value("Cadete Nuevo Test"));

        // 4. Login con contraseña incorrecta (401 Unauthorized)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"nuevo.cadete@escuelamilitar.cl\",\"contrasena\":\"claveIncorrecta\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void flujoRecuperacionContrasenaYActualizacionPerfilConRolesDiferenciados() throws Exception {
        // 1. Registrar usuario con rol INSTRUCTOR
        String registroInstructor = """
                {
                  "correo": "instructor.test@escuelamilitar.cl",
                  "contrasena": "claveInicial1",
                  "nombre": "Instructor Original",
                  "rol": "INSTRUCTOR",
                  "tipoSolicitante": "Profesor / Instructor Militar • Rama Natación"
                }
                """;
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroInstructor))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario.rol").value("INSTRUCTOR"));

        // 2. Recuperar contraseña (POST /api/v1/auth/recuperar)
        mockMvc.perform(post("/api/v1/auth/recuperar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"instructor.test@escuelamilitar.cl\",\"nuevaContrasena\":\"nuevaClave99\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").exists());

        // 3. Iniciar sesión con la nueva contraseña
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"instructor.test@escuelamilitar.cl\",\"contrasena\":\"nuevaClave99\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol").value("INSTRUCTOR"));

        // 4. Actualizar perfil (PUT /api/v1/auth/perfil)
        String actualizarPerfil = """
                {
                  "correo": "instructor.test@escuelamilitar.cl",
                  "nombre": "Instructor Actualizado",
                  "tipoSolicitante": "Profesor / Instructor Militar • Jefatura Natación",
                  "nuevaContrasena": ""
                }
                """;
        mockMvc.perform(put("/api/v1/auth/perfil")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizarPerfil))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Instructor Actualizado"));
    }
}
