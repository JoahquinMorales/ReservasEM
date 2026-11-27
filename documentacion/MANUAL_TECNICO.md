# Manual Técnico y Arquitectura del Sistema • ReservasEM

## 1. Identificación del Proyecto
* **Nombre:** Sistema de Gestión de Reservas de Recintos Deportivos
* **Institución:** Escuela Militar del Libertador Bernardo O'Higgins
* **Plataforma:** Android 8.0 (API 26) hasta Android 15 (API 35)
* **Lenguaje:** Kotlin 2.2.10
* **Framework UI:** Jetpack Compose con Material Design 3

---

## 2. Pila Tecnológica
* **UI:** Jetpack Compose, Material 3, Canvas táctico.
* **Navegación:** Jetpack Navigation Compose con NavHost y rutas desacopladas.
* **Inyección de Dependencias / ViewModels:** Architecture Components `viewModelFactory`.
* **Base de Datos Local:** Room 2.7.1 (SQLite con KSP), 8 entidades relacionales.
* **Persistencia de Estado de Usuario:** DataStore Preferences 1.0.0.
* **Seguridad y Biometría:** AndroidX Biometric 1.1.0 (`BiometricPrompt`).
* **Capa de Red:** Retrofit 2.11.0, OkHttp 4.12.0 con Logging Interceptor y Gson.
* **APIs Externas:** Open-Meteo REST API (`https://api.open-meteo.com/`).
* **Backend Microservicio:** Spring Boot 3.x (Spring Web, Spring Data JPA / REST).
* **Firma de Paquetes:** RSA 2048 bits (`release.keystore`).

---

## 3. Modelo de Entidades Room (Base de Datos Local)
1. **`usuarios`:** Identificación, credenciales, correo institucional, rol (ADMIN / USUARIO), estado de aprobación de cuenta.
2. **`canchas`:** 14 recintos deportivos oficiales (Gimnasio techado, Pista atlética, Polígonos de tiro, Canchas de fútbol, Piscinas temperadas, Tenis). Estado de mantención y motivo.
3. **`reservas`:** Reservas registradas con folio único, fecha ISO, bloque horario, motivo, aforo, implementos deportivos y código de pase militar.
4. **`eventos`:** Torneos militares inter-ramas o campeonatos institucionales.
5. **`equipos`:** Equipos deportivos inscritos por batallón o rama.
6. **`partidos`:** Fixture y llaves eliminatorias de torneos.
7. **`lista_espera`:** Asignación automática ante cancelaciones de recintos con alta demanda.
8. **`notificaciones`:** Sistema de alertas para autorizaciones, rechazos y torneos.

---

## 4. Endpoints REST (Microservicio Spring Boot)
* `POST /api/v1/auth/login`: Validación de credenciales centralizadas.
* `GET /api/v1/canchas`: Sincronización del catálogo de canchas.
* `POST /api/v1/reservas/sincronizar`: Recepción y conciliación de solicitudes de reserva.
* `GET /api/v1/reservas/usuario/{correo}`: Consulta histórica del personal.
* `GET /actuator/health`: Verificación de disponibilidad del servicio.

---

## 5. Procedimiento de Instalación del APK Firmado
1. Ubicar el archivo firmado en:
   `release/app-release.apk`
2. Instalar en cualquier dispositivo Android o emulador mediante comando:
   ```bash
   adb install -r release/app-release.apk
   ```
3. O bien, transferir el archivo `.apk` directamente al teléfono y abrirlo para instalarlo.
