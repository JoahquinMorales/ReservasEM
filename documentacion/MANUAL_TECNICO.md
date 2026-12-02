# Manual Técnico y Arquitectura del Sistema • ReservasEM

## 1. Identificación del Proyecto
* **Nombre:** Sistema de Gestión de Reservas de Recintos Deportivos
* **Institución:** Escuela Militar del Libertador Bernardo O'Higgins
* **Plataforma:** Android 8.0 (API 26) hasta Android 15 (API 35)
* **Lenguaje:** Kotlin 2.2.10 (Android) y Java 17 (Backend Spring Boot 3)
* **Framework UI:** Jetpack Compose con Material Design 3

---

## 2. Pila Tecnológica
* **UI:** Jetpack Compose, Material 3 (Modo Claro / Oscuro adaptativo), Canvas táctico.
* **Navegación:** Jetpack Navigation Compose con `NavHost` y rutas desacopladas por rol.
* **Gestión de Estado / ViewModels:** Arquitectura MVVM con `StateFlow`, `MutableStateFlow`, `combine` y `viewModelFactory`.
* **Base de Datos Local:** Room 2.7.1 (SQLite con KSP, versión 8), 8 entidades relacionales bajo patrón **Offline-First**.
* **Persistencia de Preferencias:** DataStore Preferences 1.0.0 (sesión activa, modo oscuro y estado de sincronización).
* **Seguridad, Permisos y Biometría:** AndroidX Biometric 1.1.0 (`BiometricPrompt`), gestión adaptativa de permisos en tiempo de ejecución (`PermisosHelper`: cámara, micrófono, galería y notificaciones para API 26–35) y validadores estrictos de formularios.
* **Capa de Red:** Retrofit 2.11.0, OkHttp 4.12.0 con Logging Interceptor y Gson.
* **APIs Externas:** Open-Meteo REST API (`https://api.open-meteo.com/`) para meteorología en tiempo real sobre el campus.
* **Backend Microservicio:** Spring Boot 3.x (Spring Web, Spring Data JPA, Spring Actuator, perfiles H2 y PostgreSQL + Docker) con trazabilidad de usuarios (`historial_usuarios`) y mantención de recintos.
* **Chatbot Interactivo:** Motor basado en reglas (`MotorChatbotReservas`) con acciones directas en 1 toque, memoria de conversación, dictado por voz nativo (`RecognizerIntent`), alertas de clima y sincronización Spring Boot.
* **Identidad Visual y Firma de Paquetes:** Ícono institucional adaptativo (`ic_launcher_foreground_logo.png`) y Keystore RSA 2048 bits (`app/release.keystore`), esquema APK Signature v2.

---

## 3. Modelo de Entidades Room (Base de Datos Local)
1. **`usuarios`:** Identificación, credenciales, correo institucional, rol (`ADMIN` / `USUARIO`), estado de aprobación de cuenta.
2. **`canchas`:** 14 recintos deportivos oficiales (Gimnasio techado, Pista atlética, Polígono de tiro, Canchas de fútbol, Piscina temperada, Tenis, etc.), estado de mantención y motivo.
3. **`reservas`:** Reservas registradas con folio único global, fecha ISO, bloque horario, motivo, aforo, implementos deportivos, estado de asistencia y código de pase militar.
4. **`eventos`:** Torneos militares inter-ramas o campeonatos institucionales.
5. **`equipos`:** Equipos deportivos inscritos por batallón o rama.
6. **`partidos`:** Fixture y llaves eliminatorias de torneos.
7. **`lista_espera`:** Asignación automática y notificación ante cancelaciones de recintos con alta demanda.
8. **`notificaciones`:** Sistema de alertas para autorizaciones, rechazos, mantenciones y torneos.

*(En el microservicio Spring Boot se mantiene además la tabla `historial_usuarios` para auditoría de altas, cambios de estado y eliminaciones de cuentas, así como las marcas de auditoría `fechaActualizacionEstado`, `actualizadoPor` en `usuarios` y `fechaMantencion` en `canchas`.)*

---

## 4. Endpoints REST (Microservicio Spring Boot)
* `POST /api/v1/auth/login`: Validación de credenciales centralizadas (con migración transparente a BCrypt).
* `POST /api/v1/auth/register`: Registro de nuevos usuarios en la base central y registro inicial en `historial_usuarios`.
* `GET /api/v1/auth/usuarios`: Listado sincronizado de usuarios.
* `PATCH /api/v1/auth/usuarios/{id}/estado`: Actualización del estado de cuenta (`PENDIENTE`, `APROBADO`, `RECHAZADO`) con registro en historial.
* `GET /api/v1/auth/usuarios/{id}/historial`: Consulta del historial de auditoría de un usuario.
* `DELETE /api/v1/auth/usuarios/{id}`: Eliminación sincronizada de usuario registrando el evento `"ELIMINADO"` en `historial_usuarios`.
* `GET /api/v1/canchas`: Sincronización del catálogo de canchas.
* `PATCH /api/v1/canchas/{id}/mantencion`: Activación/desactivación sincronizada de mantención con motivo obligatorio y marca de fecha (`fechaMantencion`).
* `GET /api/v1/reservas`: Consulta de reservas centralizadas (con filtros opcionales por correo, RUT o estado).
* `GET /api/v1/reservas/usuario/{correo}`: Consulta remota de reservas filtradas por correo del usuario.
* `POST /api/v1/reservas`: Creación o actualización individual de reserva.
* `POST /api/v1/reservas/sincronizar`: Recepción y conciliación (upsert por folio) de reservas locales hacia el servidor.
* `PATCH /api/v1/reservas/{folio}/estado`: Aprobación o rechazo sincronizado de solicitudes por el Administrador.
* `DELETE /api/v1/reservas/{folio}`: Cancelación sincronizada de reserva y liberación de bloque horario.
* `GET /actuator/health`: Verificación pública de disponibilidad del microservicio (`200 OK`).

---

## 5. Procedimiento de Instalación del APK Firmado
1. Ubicar el archivo firmado en modo release en:
   `release/app-release.apk`
2. Instalar en cualquier dispositivo Android o emulador mediante comando:
   ```bash
   adb install -r release/app-release.apk
   ```
3. O bien, transferir el archivo `.apk` directamente al teléfono y abrirlo para instalarlo.
