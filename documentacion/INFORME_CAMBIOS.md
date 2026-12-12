# Informe de Cambios y Mejoras Arquitectónicas • ReservasEM

Documento de registro de mejoras técnicas, refactorización MVVM, sistema de diseño militar táctico e integraciones realizadas por el equipo de desarrollo.

---

## 1. Sincronización de Usuarios, Auditoría y Mantención de Canchas con Backend Spring Boot
* **Fecha:** 2026-12-02
* **Autor / Commits:** `CaprilePy` (`77f30a4`, `7b88d78`)
* **Descripción general:** Se implementó la sincronización bidireccional entre la aplicación Android y el microservicio Spring Boot para la eliminación/gestión de usuarios y el estado de mantención de canchas, incorporando además trazabilidad histórica de cuentas en el backend.

### Cambios en el Backend (`backend-reservasem`)
* **Auditoría de usuarios (`HistorialUsuarioEntity.java` y `HistorialUsuarioRepository.java`):**
  * Nueva entidad JPA mapeada a la tabla `historial_usuarios` que registra `idUsuario`, `correo`, `estadoCuenta`, `fechaActualizacion` y `actualizadoPor`.
  * Consulta ordenada cronológicamente mediante `findByIdUsuarioOrderByFechaActualizacionDesc`.
* **Extensión de `UsuarioEntity.java`:**
  * Se agregaron los campos de auditoría `fechaActualizacionEstado` (`LocalDateTime`) y `actualizadoPor` (`String`).
* **Gestión y trazabilidad en `AuthService.java` y `AuthController.java`:**
  * Al registrar un usuario (`POST /api/v1/auth/register`), se guarda automáticamente el evento inicial en `historial_usuarios` (`actualizadoPor = "REGISTRO_APP"`).
  * Nuevo endpoint `PATCH /api/v1/auth/usuarios/{id}/estado`: actualiza el estado de la cuenta (`PENDIENTE`, `APROBADO`, `RECHAZADO`), valida estados permitidos y registra el cambio en el historial.
  * Nuevo endpoint `GET /api/v1/auth/usuarios/{id}/historial`: devuelve el historial completo de cambios de estado del usuario.
  * Nuevo endpoint `DELETE /api/v1/auth/usuarios/{id}`: registra el estado `"ELIMINADO"` en `historial_usuarios` (con parámetro `eliminadoPor`, por defecto `"admin"`) y elimina el usuario de la tabla principal.
* **Mantención de canchas en `CanchaEntity.java` y `CanchaController.java`:**
  * Se añadió el campo `fechaMantencion` (`LocalDateTime`) en `CanchaEntity`.
  * Nuevo endpoint `PATCH /api/v1/canchas/{id}/mantencion`: permite activar o desactivar la mantención de una cancha exigiendo un `motivoMantencion` obligatorio cuando `enMantencion = true`, guardando la fecha y hora de actualización.
* **Base de datos H2 embebida:**
  * Actualización y resolución de conflictos en `backend-reservasem/data/reservasem.mv.db`.

### Cambios en la App Android (`app`)
* **Capa de red (`SpringBootApiServicio.kt`):**
  * Se incorporaron los endpoints Retrofit `PATCH api/v1/canchas/{id}/mantencion` (`actualizarMantencionCancha`) y `DELETE api/v1/auth/usuarios/{id}` (`eliminarUsuarioAuth`).
* **Capa de repositorio (`DeportesRepository.kt`):**
  * Se integró `SpringBootApiServicio` (por defecto `RetrofitCliente.springBootService`) dentro de `DeportesRepository`.
  * `eliminarUsuario(idUsuario)` ahora sincroniza el borrado con `DELETE /api/v1/auth/usuarios/{id}` y mantiene tolerancia a fallos offline eliminando igualmente el registro en Room.
  * `actualizarEstadoCancha(cancha)` ahora envía `PATCH /api/v1/canchas/{id}/mantencion` al backend antes de persistir el cambio en Room y gestionar las reservas afectadas.

---

## 2. Identidad Visual Oficial e Ícono de la Aplicación
* **Fecha:** 2026-11-30 a 2026-12-01
* **Autores / Commits:** `Matías Pinto` (`2291fae`), `NA-D3` (`a55ebcb`)
* **Descripción general:** Se incorporó el logotipo institucional oficial de la Escuela Militar como ícono lanzador de la aplicación Android.

### Detalle de cambios
* Incorporación del recurso base oficial (`Logo_EM.jpg`) y su adaptación gráfica en `app/src/main/res/drawable-nodpi/ic_launcher_foreground_logo.png`.
* Configuración de íconos adaptativos en `mipmap-anydpi-v26/ic_launcher.xml` e `ic_launcher_round.xml`.
* Generación y reemplazo de íconos en formato PNG (`ic_launcher.png` e `ic_launcher_round.png`) para todas las densidades (`mdpi`, `hdpi`, `xhdpi`, `xxhdpi`, `xxxhdpi`), eliminando los íconos WebP por defecto.
* Actualización de paleta en `values/colors.xml` y referencias del launcher en `AndroidManifest.xml`.

---

## 3. Gestión Formal de Permisos en Tiempo de Ejecución
* **Fecha:** 2026-11-30
* **Autor / Commit:** `NA-D3` (`4fd3268`)
* **Descripción general:** Se implementó un flujo unificado y seguro de solicitud y verificación de permisos Android acorde a las distintas versiones del sistema operativo (API 26 a API 35).

### Detalle de cambios
* **Nuevo módulo `utils/PermisosHelper.kt`:**
  * Verificación centralizada de permisos para **Cámara** (`CAMERA`), **Micrófono** (`RECORD_AUDIO`), **Galería** (`READ_MEDIA_IMAGES` / `READ_MEDIA_VISUAL_USER_SELECTED` en Android 14+, `READ_MEDIA_IMAGES` en Android 13 y `READ_EXTERNAL_STORAGE` en versiones anteriores) y **Notificaciones** (`POST_NOTIFICATIONS` en Android 13+ / `NotificationManagerCompat` en versiones previas).
  * Utilidades para abrir directamente los ajustes de la aplicación (`abrirAjustesAplicacion`) y los ajustes de notificaciones (`abrirAjustesNotificaciones`).
  * Componente reutilizable Material 3 `DialogoPermisoRequerido` para orientar al usuario cuando un permiso es denegado.
* **Integración en pantallas y manifiesto:**
  * Declaración de permisos en `AndroidManifest.xml`.
  * Integración del chequeo y solicitud de permisos en `ImagenInteligente.kt` (cámara/galería), `ChatbotScreen.kt` (micrófono para dictado por voz), `NotificacionesScreen.kt` y `PreferenciasScreen.kt` (notificaciones del sistema).

---

## 4. Refinamiento de Navegación y Pantallas de Acceso/Configuración
* **Fecha:** 2026-11-30
* **Autor / Commit:** `NA-D3` (`ca96be2`)
* **Descripción general:** Mejoras en los flujos de navegación y limpieza visual/estructural de las pantallas de inicio de sesión y ajustes.

### Detalle de cambios
* Ajustes de rutas y navegación en `AppNavigation.kt`.
* Refactorización de `LoginScreen.kt`, `LoginViewModel.kt`, `ConfiguracionScreen.kt`, `PerfilScreen.kt`, `PreferenciasScreen.kt` y ajustes en `Validadores.kt`.

---

## 5. Evolución del Chatbot Basado en Reglas y Documentación Técnica
* **Fecha:** 2026-11-30 a 2026-12-02
* **Autor / Commits:** `JoahquinMorales` (`4a0b52a`, `8c51974`)
* **Descripción general:** Mejora integral del chatbot determinístico y consolidación de la documentación técnica y de pruebas.

### Detalle de cambios
* **Chatbot basado en reglas (`ChatbotModel.kt`, `ChatbotViewModel.kt`, `ChatbotScreen.kt`, `AppScaffold.kt`):**
  * Motor `MotorChatbotReservas` con acciones directas en 1 toque (navegar a reservas, cancelar, revisar estado, abrir clima), memoria de contexto conversacional, dictado por voz nativo (`RecognizerIntent`) e integración con el estado de recintos y reservas.
  * Suite de pruebas unitarias dedicadas en `ChatbotMotorTest.kt` (elevando el total del proyecto a 51 pruebas unitarias Android y 2 pruebas de integración en backend).
* **Documentación (`MANUAL_TECNICO.md`, `PRUEBAS.md`):**
  * Actualización del manual de arquitectura, catálogo de endpoints REST, tabla de evidencias de pruebas unitarias e instrucciones de instalación del APK release firmado.

---

## 6. Consolidación Final EFT DSY1105 (4 Roles POO, Recuperación/Perfil, Animaciones, MockK y Firma `.jks`)
* **Fecha:** 2026-12-12
* **Descripción general:** Implementación integral de los requisitos finales de la evaluación EFT DSY1105 en la aplicación Android, microservicio Spring Boot, suite de pruebas automatizadas y artefactos de firma digital.

### Detalle de cambios
* **4 Roles con Herencia y Polimorfismo (`model/RolPolitica.kt`, `DatosDemostracion.kt`, `DataSeeder.java`):**
  * Creación de `abstract class PerfilRolUsuario` y sus 4 subclases (`RolOficialAdmin`, `RolInstructor`, `RolCadete`, `RolExternoConvenio`) con `FabricaRoles`, integradas en `CadeteViewModel`, `CadeteScreen`, `AppNavigation` y `PerfilScreen`.
  * Reglas diferenciadas por rol: límite de reservas activas, restricción de recintos tácticos para `EXTERNO`, creación de torneos para `ADMIN`/`INSTRUCTOR` y ruta de inicio polimórfica.
* **Recuperación de contraseña y Edición de perfil (Full-Stack):**
  * Backend Spring Boot: nuevos DTOs (`RecuperarContrasenaRequestDto`, `ActualizarPerfilRequestDto`) y endpoints `POST /api/v1/auth/recuperar` y `PUT /api/v1/auth/perfil` en `AuthController` y `AuthService` con trazabilidad en `historial_usuarios`.
  * Android: integración Retrofit + Offline-First en `SpringBootApiServicio` y `DeportesRepository`; flujo de recuperación de contraseña en `LoginViewModel`/`LoginScreen` y edición validada de perfil en `AppViewModel`/`PerfilScreen`.
* **Navegación animada (`AppNavigation.kt`):**
  * Transiciones suaves (`fadeIn`/`fadeOut` + `slideInHorizontally`/`slideOutHorizontally`) configuradas en el `NavHost` principal.
* **Pruebas Unitarias en ViewModels y Repositorio (JUnit + MockK + Coroutines Test):**
  * Se añadieron `io.mockk:mockk:1.13.12` y `kotlinx-coroutines-test:1.8.1` y 5 nuevas suites de pruebas (`LoginViewModelTest`, `AppViewModelTest`, `AdminViewModelTest`, `DeportesRepositoryTest`, `RolPoliticaTest`), alcanzando **82 pruebas unitarias Android** + **3 pruebas de integración Spring Boot** (**85/85 en verde**).
* **Firma digital `.jks` y APK Release versionados:**
  * Incorporación de `app/reservasem-release.jks` referenciado en `app/build.gradle.kts`, habilitación en `.gitignore` y generación/verificación (esquema v2 con `apksigner`) de `release/app-release.apk`.
