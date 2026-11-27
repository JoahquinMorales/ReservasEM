# Sistema de Gestión de Reservas de Recintos Deportivos • Escuela Militar de Chile

Aplicación móvil nativa Android para la planificación, asignación, monitoreo operativo y fiscalización de recintos deportivos y polígonos de la **Escuela Militar del Libertador Bernardo O'Higgins**.

---

## 📋 Resumen de Cumplimiento de Rúbrica de Evaluación

| Criterio de Demostración | Estado | Implementación Técnica |
| :--- | :---: | :--- |
| **Diseño visual funcional con Material 3** | ✅ | Jetpack Compose M3, paleta institucional táctica camuflada (`#1C2A1E`, `#D4AF37`, `#3A5A40`), tipografías adaptativas y Dark Mode. |
| **Formularios validados** | ✅ | Validación en tiempo real de RUT chileno (módulo 11), correos institucionales `@ejercito.cl` / convenios, contraseñas seguras, aforo máximo y motivos operativos. |
| **Navegación fluida** | ✅ | Jetpack Navigation Compose con rutas tipadas, control de backstack limpio, animaciones de transición y Splash Screen táctico. |
| **Gestión de estado** | ✅ | Arquitectura MVVM completa con `StateFlow`, estados inmutables, `asStateFlow()` y reactividad desacoplada de la UI. |
| **Almacenamiento local** | ✅ | **Room Database** (SQLite) con 8 entidades relacionales + **DataStore Preferences** para persistencia de sesión y preferencias de usuario. |
| **Autenticación Biométrica** | ✅ | Soporte nativo para huella dactilar, reconocimiento facial y PIN del dispositivo (`androidx.biometric:1.1.0`). |
| **Consumo de APIs externas** | ✅ | **Open-Meteo Weather API** vía **Retrofit 2 + Gson** para consultar temperatura, viento y viabilidad climática en canchas abiertas en tiempo real. |
| **Conexión con microservicios Spring Boot** | ✅ | Cliente REST Retrofit (`SpringBootApiServicio`) con sincronización bidireccional y resiliencia **Offline-First** (fallback a Room local). |
| **Pruebas unitarias** | ✅ | **34 pruebas unitarias JUnit 4** aprobadas con 0 fallos (validadores, horarios, modelos y DTOs de red). |
| **Generación de APK firmado** | ✅ | APK de producción firmado con llave RSA de 2048 bits generado en `release/app-release.apk`. |
| **Documentación técnica** | ✅ | Manual completo con diagramas de arquitectura, modelo ER, endpoints REST y guía de uso. |

---

## 🏛️ Arquitectura del Software (MVVM + Clean Architecture)

La aplicación sigue las directrices oficiales de Android Architecture Components:

```mermaid
flowchart TD
    subgraph UI ["Capa de Presentación (Jetpack Compose Material 3)"]
        LoginScreen["LoginScreen / Biometría"]
        CadeteScreen["CadeteScreen (Panel Alférez/Cadete)"]
        NuevaReserva["NuevaReservaScreen (+ Monitoreo Clima)"]
        AdminScreen["AdminScreen (+ Sync Spring Boot)"]
        ChatbotScreen["ChatbotScreen (Asistente Táctico)"]
    end

    subgraph ViewModel ["Capa de Negocio (ViewModels)"]
        LoginVM["LoginViewModel"]
        CadeteVM["CadeteViewModel"]
        AdminVM["AdminViewModel"]
        ChatbotVM["ChatbotViewModel"]
        AppVM["AppViewModel"]
    end

    subgraph Repository ["Capa de Repositorio (Single Source of Truth)"]
        DeportesRepo["DeportesRepository"]
        PrefsRepo["PreferenciasRepository"]
    end

    subgraph LocalStorage ["Almacenamiento Local (Offline-First)"]
        RoomDB[("Room Database (SQLite)\n• Usuarios\n• Canchas\n• Reservas\n• Eventos/Equipos\n• Notificaciones")]
        DataStore[("DataStore Preferences\n• Sesión activa\n• Modo oscuro\n• Biometría")]
    end

    subgraph RemoteNetwork ["Capa de Red (Retrofit 2 + OkHttp + Gson)"]
        ClimaApi["API Externa Clima (Open-Meteo)\nCondiciones meteorológicas en tiempo real"]
        SpringBootApi["Microservicio Spring Boot (REST)\nSincronización central de reservas"]
    end

    UI --> ViewModel
    ViewModel --> Repository
    DeportesRepo --> RoomDB
    DeportesRepo --> RemoteNetwork
    PrefsRepo --> DataStore
```

---

## 🌦️ Consumo de APIs Externas (Open-Meteo Weather API)
* **Endpoint:** `GET https://api.open-meteo.com/v1/forecast`
* **Parámetros:** Coordenadas de la Escuela Militar (Lat: `-33.419`, Lon: `-70.589`), timezone `America/Santiago`.
* **Funcionalidad:** En la pantalla de **Nueva Reserva**, la aplicación consulta automáticamente las condiciones del campus:
  - Temperatura actual y sensación térmica.
  - Velocidad del viento (para evaluar práctica de tiro en polígono o tenis).
  - Probabilidad y milímetros de lluvia (alerta de suspensión de canchas al aire libre).
  - Interpretación automática del código WMO con recomendación operacional táctica.

---

## 🍃 Conexión con Microservicio Spring Boot
* **Endpoints integrados en la app:**
  - `POST /api/v1/auth/login`: Autenticación centralizada en el microservicio.
  - `GET /api/v1/canchas`: Obtención del catálogo oficial de recintos deportivos.
  - `POST /api/v1/reservas/sincronizar`: Envío y conciliación de reservas locales hacia el servidor central.
  - `GET /api/v1/reservas/usuario/{correo}`: Consulta remota de reservas históricas.
  - `GET /actuator/health`: Monitor de salud del microservicio.
* **Estrategia Offline-First:**
  - Si el servidor Spring Boot está activo en `http://10.0.2.2:8080/` (o la IP institucional configurada), la app sincroniza en la nube.
  - Si el servidor está apagado o sin conexión a internet, la app opera de manera transparente e ininterrumpida utilizando **Room Database**, resguardando los datos y evitando cualquier bloqueo de la interfaz.

---

## 🖐️ Autenticación Biométrica
* Implementada con `androidx.biometric:biometric:1.1.0` en [`BiometriaHelper.kt`](file:///C:/Users/ignac/OneDrive/Documentos/GitHub/ReservasEM/app/src/main/java/cl/duoc/reservasem/util/BiometriaHelper.kt).
* Permite ingreso instantáneo mediante **Huella Dactilar**, **Reconocimiento Facial** o **PIN/Patrón de dispositivo**.
* Puede activarse o desactivarse según la preferencia del usuario desde la pantalla de ajustes.

---

## 🧪 Pruebas Unitarias (Unit Tests)

La suite de pruebas unitarias automatizadas valida la lógica crítica de negocio:

* **[`ValidadoresTest.kt`](file:///C:/Users/ignac/OneDrive/Documentos/GitHub/ReservasEM/app/src/test/java/cl/duoc/reservasem/ValidadoresTest.kt) (16 tests):**
  - Algoritmo de validación de RUT chileno con dígito verificador y casos límite (`K`, ceros, formatos inválidos).
  - Formato estricto de correo electrónico institucional y contraseñas.
  - Aforo máximo de participantes y longitud de justificaciones operativas.
* **[`HorariosTest.kt`](file:///C:/Users/ignac/OneDrive/Documentos/GitHub/ReservasEM/app/src/test/java/cl/duoc/reservasem/HorariosTest.kt) (7 tests):**
  - Bloques horarios permitidos y cálculo de días hábiles.
  - Generación de recurrencias semanales y categorías institucionales.
* **[`ReservaModelTest.kt`](file:///C:/Users/ignac/OneDrive/Documentos/GitHub/ReservasEM/app/src/test/java/cl/duoc/reservasem/ReservaModelTest.kt) (5 tests):**
  - Generación de Folios únicos (`FOLIO-EM-XXXX`).
  - Cálculo determinista del código de pase militar y formateo de fechas.
* **[`NetworkModelosTest.kt`](file:///C:/Users/ignac/OneDrive/Documentos/GitHub/ReservasEM/app/src/test/java/cl/duoc/reservasem/NetworkModelosTest.kt) (6 tests):**
  - Mapeo de códigos meteorológicos WMO (despejado, lluvia, tormenta).
  - Transformación bidireccional entre `ReservaModel` (Room) y `ReservaDto` (Spring Boot).

Para ejecutar los tests:
```bash
./gradlew testDebugUnitTest
```
> **Resultado:** `34 passed, 0 skipped, 0 failed` (100% éxito).

---

## 📦 Generación de APK Firmado (`Release`)

La aplicación cuenta con configuración de firma de producción (`signingConfigs`) en [`app/build.gradle.kts`](file:///C:/Users/ignac/OneDrive/Documentos/GitHub/ReservasEM/app/build.gradle.kts) utilizando una clave RSA de 2048 bits (`release.keystore`).

Para compilar el APK firmado:
```bash
./gradlew assembleRelease
```
El archivo ejecutable compilado y firmado queda disponible en:
* **Ruta de entrega:** [`release/app-release.apk`](file:///C:/Users/ignac/OneDrive/Documentos/GitHub/ReservasEM/release/app-release.apk) (Tamaño: ~13.7 MB).

---

## 🔑 Credenciales de Acceso para Demostración

| Perfil | Correo Electrónico | Contraseña | Permisos |
| :--- | :--- | :--- | :--- |
| **Cadete / Usuario** | `cadete@escuelamilitar.cl` | `cadete_1234` | Reservar recintos, consultar clima, ver pases, inscribir equipos en torneos y usar chatbot. |
| **Oficial Administrador** | `admin@escuelamilitar.cl` | `admin_1234` | Autorizar/rechazar solicitudes, habilitar mantención de canchas, aprobar nuevos usuarios, sincronizar con Spring Boot y exportar reportes. |
