package cl.duoc.reservasem.backend.config;

import cl.duoc.reservasem.backend.entity.CanchaEntity;
import cl.duoc.reservasem.backend.entity.UsuarioEntity;
import cl.duoc.reservasem.backend.repository.CanchaRepository;
import cl.duoc.reservasem.backend.repository.UsuarioRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CanchaRepository canchaRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(
            UsuarioRepository usuarioRepository,
            CanchaRepository canchaRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.usuarioRepository = usuarioRepository;
        this.canchaRepository = canchaRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        poblarOMigrarUsuarios();
        poblarCanchasSiVacio();
    }

    private void poblarOMigrarUsuarios() {
        if (usuarioRepository.count() == 0) {
            usuarioRepository.saveAll(List.of(
                    new UsuarioEntity("admin@escuelamilitar.cl", passwordEncoder.encode("admin_2026"), "Mayor (R) Jefe de Deportes EM", "ADMIN", "Oficial Escuela Militar • Jefatura de Deportes EM", "APROBADO"),
                    new UsuarioEntity("cadete@escuelamilitar.cl", passwordEncoder.encode("cadete_1234"), "Cadete 3er Año Ignacio Rojas", "CADETE", "Cadete Escuela Militar • 1ra Compañía EM", "APROBADO"),
                    new UsuarioEntity("profesor.atletismo@escuelamilitar.cl", passwordEncoder.encode("profe_1234"), "Prof. Carlos Valdivia (Rama Atletismo)", "INSTRUCTOR", "Profesor / Instructor Militar • Rama Atletismo EM", "APROBADO"),
                    new UsuarioEntity("deportes.colegio@alcazar.cl", passwordEncoder.encode("colegio_2026"), "Coordinador Deportivo Colegio Alcázar", "EXTERNO", "Colegio / Establecimiento Escolar • Colegio Alcázar de Las Condes", "APROBADO"),
                    new UsuarioEntity("convenio@beneficencia.cl", passwordEncoder.encode("social_2026"), "Directora Fundación Rehabilitación y Deporte", "EXTERNO", "Fundación / Institución de Beneficencia • Fundación Señoras del Ejército", "APROBADO")
            ));
            return;
        }

        // Migra automáticamente contraseñas en texto plano existentes (ej. H2 previo) a BCrypt
        List<UsuarioEntity> existentes = usuarioRepository.findAll();
        boolean huboCambios = false;
        for (UsuarioEntity u : existentes) {
            String pwd = u.getContrasena();
            if (pwd != null && !pwd.startsWith("$2a$") && !pwd.startsWith("$2b$") && !pwd.startsWith("$2y$")) {
                u.setContrasena(passwordEncoder.encode(pwd));
                huboCambios = true;
            }
        }
        if (huboCambios) {
            usuarioRepository.saveAll(existentes);
        }
    }

    private void poblarCanchasSiVacio() {
        if (canchaRepository.count() > 0) {
            return;
        }
        canchaRepository.saveAll(List.of(
                new CanchaEntity(1, "Cancha de Fútbol Principal (Estadio Militar)", "Cancha", "Sector Estadio", 44, false, ""),
                new CanchaEntity(2, "Cancha de Rugby Institucional", "Cancha", "Sector Sur", 36, false, ""),
                new CanchaEntity(3, "Pista Atlética Sintética 400m", "Pista", "Estadio Militar", 80, false, ""),
                new CanchaEntity(4, "Piscina Olímpica Temperada", "Piscina", "Complejo Acuático", 50, true, "Tratamiento químico programado y mantención de calderas"),
                new CanchaEntity(5, "Gimnasio Polideportivo Central", "Gimnasio", "Sector Central", 120, false, ""),
                new CanchaEntity(6, "Sala de Musculación y Fuerza Táctica", "Gimnasio", "Pabellón Físico", 35, false, ""),
                new CanchaEntity(7, "Canchas de Tenis Arcilla (Sector Norte)", "Cancha", "Sector Norte", 12, false, ""),
                new CanchaEntity(8, "Sala de Esgrima y Combate Cuerpo a Cuerpo", "Sala", "Pabellón Combate", 28, false, ""),
                new CanchaEntity(9, "Polígono de Tiro Deportivo Cubierto", "Polígono", "Sector Poniente", 20, false, ""),
                new CanchaEntity(10, "Picadero y Cancha Ecuestre", "Cancha", "Sector Ecuestre", 30, false, ""),
                new CanchaEntity(11, "Cancha de Básquetbol y Vóleibol Exterior", "Cancha", "Patio Deportivo", 24, false, ""),
                new CanchaEntity(12, "Pista de Obstáculos de Pentatlón Militar", "Pista", "Campo Instrucción", 40, true, "Inspección estructural de obstáculos de cuerda y foso"),
                new CanchaEntity(13, "Cancha Sintética de Futbolito N° 1", "Cancha", "Sector Futbolito", 18, false, ""),
                new CanchaEntity(14, "Cancha Sintética de Futbolito N° 2", "Cancha", "Sector Futbolito", 18, false, "")
        ));
    }
}
