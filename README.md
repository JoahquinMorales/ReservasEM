# ReservasEM — Sistema de Gestión de Reservas de Recintos Deportivos • Escuela Militar de Chile

Aplicación móvil nativa Android (Kotlin + Jetpack Compose Material 3) integrada con un microservicio **Spring Boot 3** y la API externa **Open-Meteo** para la planificación, reserva, monitoreo operativo y fiscalización de recintos deportivos y polígonos de la **Escuela Militar del Libertador Bernardo O'Higgins**.

---

## 👥 Integrantes del Equipo (EFT DSY1105)

| Integrante | Usuario GitHub / Git | Rol en el Proyecto | Commits Registrados |
| :--- | :--- | :--- | :---: |
| **Joahquin Morales** | `JoahquinMorales` | Arquitectura MVVM, Compose UI, Roles POO, Pruebas Unitarias, Chatbot y Firma APK | 16+ |
| **Sergio Moya** | `NA-D3` | Permisos nativos (`PermisosHelper`), Navegación, Pantallas de Acceso/Perfil e Identidad Visual | 4 |
| **Mateo Caprile** | `CaprilePy` | Microservicio Spring Boot, Auditoría `historial_usuarios` y Sincronización Bidireccional | 3 |
| **Matías Pinto** | `Matías Pinto` / `Matias` | Identidad visual oficial institucional (íconos adaptativos y branding Escuela Militar) | 2 |

---

## 📋 Cumplimiento de Requisitos EFT DSY1105

| Criterio / Indicador | Estado | Implementación Verificable |
| :--- | :---: | :--- |
| **Interfaz Material 3 + Diseño Responsivo** | ✅ | Jetpack Compose M3, paleta táctica institucional (`#1C2A1E`, `#D4AF37`, `#3A5A40`), Modo Claro/Oscuro y soporte adaptativo (`material3-window-size-class`). |
| **Navegación fluida con animaciones** | ✅ | `NavHost` en `AppNavigation.kt` con transiciones suaves (`fadeIn`/`fadeOut` + `slideInHorizontally`/`slideOutHorizontally`), control de backstack y Splash Screen. |
| **Formularios validados + feedback visual** | ✅ | Validación en tiempo real (`Validadores.kt`) de RUT chileno módulo 11, correo, contraseña segura, aforo, motivo operativo, recuperación de contraseña y edición de perfil. |
| **4 Roles diferenciados con POO (Herencia y Polimorfismo)** | ✅ | Jerarquía `abstract class PerfilRolUsuario` con 4 subclases (`RolOficialAdmin`, `RolInstructor`, `RolCadete`, `RolExternoConvenio`) y `FabricaRoles` en `model/RolPolitica.kt`. |
| **Autenticación completa** | ✅ | Login, Registro, **Recuperación de contraseña** (`POST /api/v1/auth/recuperar`), **Edición de perfil** (`PUT /api/v1/auth/perfil`), Biometría nativa y Google Identity. |
| **Almacenamiento local (Offline-First)** | ✅ | **Room 2.7.1** (SQLite, 8 entidades relacionales) + **DataStore Preferences** (sesión, tema oscuro, preferencias). |
| **Recursos nativos del dispositivo (5)** | ✅ | Cámara (fotografía de perfil/credencial), Galería, Biometría (`androidx.biometric`), Micrófono / Dictado por voz (`RecognizerIntent`) y Notificaciones locales (`PermisosHelper`). |
| **Microservicio propio (Spring Boot)** | ✅ | `backend-reservasem` (Spring Boot 3 + JPA + H2/PostgreSQL + BCrypt + Auditoría `historial_usuarios`) consumido con Retrofit 2 + OkHttp + Gson. |
| **Consumo de API externa** | ✅ | **Open-Meteo Weather API** en tiempo real para temperatura, viento y alertas meteorológicas sobre canchas abiertas. |
| **Pruebas unitarias (JUnit + MockK + Coroutines)** | ✅ | **82 pruebas unitarias Android** (incluyendo `LoginViewModelTest`, `AppViewModelTest`, `AdminViewModelTest`, `DeportesRepositoryTest` y `RolPoliticaTest`) + **3 pruebas de integración Spring Boot** = **85 pruebas aprobadas (0 fallos)**. |
| **APK Firmado con `.jks` en el repositorio** | ✅ | Llave `app/reservasem-release.jks`, configuración `signingConfigs` en `app/build.gradle.kts` y APK release firmado verificado (esquema v2) en `release/app-release.apk`. |

---

## 🛡️ Roles y Privilegios (POO: Herencia y Polimorfismo)

Implementados en `app/src/main/java/cl/duoc/reservasem/model/RolPolitica.kt` y sincronizados con `AuthService.java`:

| Rol (`rol`) | Clase Polimórfica | Límite Reservas Activas | Prioridad | Privilegios Diferenciados |
| :--- | :--- | :---: | :---: | :--- |
| **`ADMIN`** | `RolOficialAdmin` | Ilimitado (`Int.MAX_VALUE`) | Máxima | Panel de Administración completo: aprobar/rechazar reservas y cuentas, activar mantención de canchas, sincronizar servidor, crear torneos y exportar reportes. |
| **`INSTRUCTOR`** | `RolInstructor` | Hasta **5** reservas activas | Prioritaria | Puede reservar recintos con prioridad operacional y **crear/gestionar torneos y eventos** deportivos. |
| **`CADETE`** | `RolCadete` | Hasta **3** reservas activas | Estándar | Puede solicitar reservas en recintos operativos, consultar clima, ver pases, inscribirse en torneos y usar el chatbot basado en reglas. |
| **`EXTERNO`** | `RolExternoConvenio` | Hasta **1** reserva activa | Convenio | Acceso restringido a recintos autorizados por convenio (sin acceso a recintos tácticos restringidos como polígonos de tiro) ni creación de torneos. |

---

## 🔑 Credenciales de Demostración (4 Roles)

| Rol | Correo Electrónico | Contraseña |
| :--- | :--- | :--- |
| **Oficial Administrador (`ADMIN`)** | `admin@escuelamilitar.cl` | `admin_1234` |
| **Instructor Deportivo (`INSTRUCTOR`)** | `instructor@escuelamilitar.cl` | `inst_1234` |
| **Cadete (`CADETE`)** | `cadete@escuelamilitar.cl` | `cadete_1234` |
| **Externo en Convenio (`EXTERNO`)** | `externo@convenio.cl` | `ext_1234` |

*(En la pantalla de Login también se incluyen botones de carga rápida por rol y el flujo interactivo `"¿Olvidaste tu contraseña?"`.)*

---

## 🏛️ Arquitectura del Software (MVVM + Offline-First)

```mermaid
flowchart TD
    subgraph UI ["Capa de Presentación (Jetpack Compose Material 3)"]
        LoginScreen["LoginScreen (4 Roles + Biometría + Recuperar Clave)"]
        CadeteScreen["CadeteScreen (Banner Privilegios + Reservas)"]
        NuevaReserva["NuevaReservaScreen (+ Clima Open-Meteo)"]
        AdminScreen["AdminScreen (Gestión + Sync Spring Boot)"]
        PerfilScreen["PerfilScreen (Edición de Perfil + Privilegios POO)"]
        ChatbotScreen["ChatbotScreen (Chatbot Basado en Reglas + Voz)"]
    end

    subgraph ViewModel ["Capa de Negocio (ViewModels + StateFlow)"]
        LoginVM["LoginViewModel"]
        CadeteVM["CadeteViewModel (+ RolPolitica)"]
        AdminVM["AdminViewModel"]
        ChatbotVM["ChatbotViewModel"]
        AppVM["AppViewModel"]
    end

    subgraph Repository ["Capa de Repositorio (Single Source of Truth)"]
        DeportesRepo["DeportesRepository"]
        PrefsRepo["PreferenciasRepository"]
    end

    subgraph LocalStorage ["Almacenamiento Local (Offline-First)"]
        RoomDB[("Room Database (SQLite)\n8 Entidades Relacionales")]
        DataStore[("DataStore Preferences\nSesión • Tema • Biometría")]
    end

    subgraph RemoteNetwork ["Capa de Red (Retrofit 2 + OkHttp + Gson)"]
        ClimaApi["API Externa: Open-Meteo\nGET /v1/forecast"]
        SpringBootApi["Microservicio Spring Boot\n/api/v1/auth • /canchas • /reservas"]
    end

    UI --> ViewModel
    ViewModel --> Repository
    DeportesRepo --> RoomDB
    DeportesRepo --> RemoteNetwork
    PrefsRepo --> DataStore
```

---

## 🌐 Endpoints REST Utilizados

### 1. Microservicio Propio — Spring Boot (`backend-reservasem`)

| Método | Endpoint | Descripción |
| :---: | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Autenticación centralizada con BCrypt y retorno de rol normalizado. |
| `POST` | `/api/v1/auth/register` | Registro de cuentas nuevas + registro inicial en `historial_usuarios`. |
| `POST` | `/api/v1/auth/recuperar` | Recuperación y restablecimiento de contraseña validando correo institucional y RUT. |
| `PUT` | `/api/v1/auth/perfil` | Actualización de perfil (nombre, teléfono, contraseña opcional) con trazabilidad en `historial_usuarios`. |
| `GET` | `/api/v1/auth/usuarios` | Listado sincronizado de cuentas registradas. |
| `PATCH` | `/api/v1/auth/usuarios/{id}/estado` | Aprobación o rechazo de cuentas (`PENDIENTE`, `APROBADO`, `RECHAZADO`). |
| `GET` | `/api/v1/auth/usuarios/{id}/historial` | Auditoría histórica de cambios de estado de un usuario. |
| `DELETE` | `/api/v1/auth/usuarios/{id}` | Eliminación de usuario dejando trazabilidad `"ELIMINADO"` en historial. |
| `GET` | `/api/v1/canchas` | Catálogo oficial de los 14 recintos deportivos. |
| `PATCH` | `/api/v1/canchas/{id}/mantencion` | Activación/desactivación de mantención con motivo obligatorio y marca temporal. |
| `GET` | `/api/v1/reservas` | Listado general de reservas (con filtros por correo, RUT o estado). |
| `GET` | `/api/v1/reservas/usuario/{correo}` | Reservas asociadas a un usuario específico. |
| `POST` | `/api/v1/reservas` | Creación o actualización individual de reserva. |
| `POST` | `/api/v1/reservas/sincronizar` | Sincronización masiva (upsert por folio) desde Room hacia Spring Boot. |
| `PATCH` | `/api/v1/reservas/{folio}/estado` | Aprobación o rechazo sincronizado de una reserva por folio. |
| `DELETE` | `/api/v1/reservas/{folio}` | Cancelación de reserva por folio y liberación del bloque horario. |
| `GET` | `/actuator/health` | Verificación de salud y disponibilidad del microservicio. |

### 2. API Externa — Open-Meteo Weather API
* **Endpoint:** `GET https://api.open-meteo.com/v1/forecast?latitude=-33.419&longitude=-70.589&current=...&timezone=America/Santiago`
* **Uso:** Muestra temperatura, viento, lluvia y recomendación operacional para recintos al aire libre en `NuevaReservaScreen` y en el chatbot basado en reglas.

---

## 🧪 Pruebas Automatizadas (85 pruebas aprobadas)

El detalle completo de cada caso de prueba se encuentra en [`documentacion/PRUEBAS.md`](documentacion/PRUEBAS.md).

### Suite Android — JUnit 4 + MockK + Coroutines Test (**82 pruebas**)
| Archivo de Prueba | Tests | Cobertura |
| :--- | :---: | :--- |
| `ValidadoresTest.kt` | 16 | RUT chileno, correos, claves, aforo, motivos y términos. |
| `DeportesRepositoryTest.kt` | 11 | Login, recuperación de contraseña, edición de perfil, reservas, mantención y poblamiento inicial (MockK + Coroutines). |
| `ChatbotMotorTest.kt` | 10 | Chatbot basado en reglas, clima, memoria de contexto y acciones directas por rol. |
| `NetworkModelosTest.kt` | 9 | Mapeo WMO Open-Meteo y DTOs de Spring Boot. |
| `HorariosTest.kt` | 7 | Bloques oficiales, días hábiles y categorías institucionales. |
| `LoginViewModelTest.kt` | 7 | Autenticación, 4 roles, validaciones y diálogo de recuperación de contraseña (MockK). |
| `RolPoliticaTest.kt` | 6 | Herencia y polimorfismo de los 4 roles (`ADMIN`, `INSTRUCTOR`, `CADETE`, `EXTERNO`). |
| `ReservaModelTest.kt` | 4 | Códigos de pase militar y formateo de fechas. |
| `DetectorCambiosReservasTest.kt` | 4 | Detección de cambios de estado sin notificaciones duplicadas. |
| `AppViewModelTest.kt` | 4 | Edición de perfil, validaciones y actualización de estado reactivo (MockK). |
| `AdminViewModelTest.kt` | 3 | Sincronización y gestión de mantención desde el panel de administración (MockK). |
| `ExampleUnitTest.kt` | 1 | Prueba base del entorno JUnit. |

### Suite Backend — Spring Boot MockMvc (**3 pruebas de integración**)
* `ReservaFlowIntegrationTest.java`: flujo completo de login/registro/sincronización/aprobación, eliminación por folio `DELETE`, y flujo de recuperación de contraseña (`POST /api/v1/auth/recuperar`) + edición de perfil (`PUT /api/v1/auth/perfil`) con los 4 roles.

### Comandos para ejecutar todas las pruebas
```powershell
# Pruebas unitarias Android (82 passed, 0 failed)
.\gradlew :app:testDebugUnitTest

# Pruebas de integración Backend Spring Boot (3 passed, 0 failed)
cd backend-reservasem
mvn test
```

---

## 📦 Firma Digital (`.jks`) y APK Release Firmado

Todos los artefactos exigidos para despliegue y firma digital se encuentran versionados directamente en el repositorio:

| Artefacto | Ruta en el Repositorio | Detalle |
| :--- | :--- | :--- |
| **Keystore `.jks`** | `app/reservasem-release.jks` | Clave RSA 2048 bits, alias `reservasem`, `CN=Escuela Militar, OU=Deportes, O=Ejercito de Chile, C=CL` |
| **Configuración de firma** | `app/build.gradle.kts` | Bloque `signingConfigs { create("release") { ... } }` apuntando a `reservasem-release.jks` |
| **APK Release Firmado** | `release/app-release.apk` | Verificado con `apksigner verify` (**APK Signature Scheme v2: true**, ~14.0 MB) |

### Compilar e instalar el APK firmado
```powershell
# Compilar APK release firmado
.\gradlew :app:assembleRelease

# Instalar en dispositivo/emulador conectado
adb install -r release\app-release.apk
```

---

## 🚀 Guía de Ejecución Local (Full-Stack)

### Requisitos Previos
* **JDK 17+** y **Maven 3.9+** (`mvn -v`).
* **Android Studio** con SDK 35 y emulador o teléfono físico (`adb devices`).

### 1. Iniciar el Backend Spring Boot
```powershell
cd backend-reservasem
mvn spring-boot:run
```
El servidor quedará escuchando en `http://localhost:8080` y la consola H2 en `http://localhost:8080/h2-console`.

### 2. Iniciar la App Android
1. Abre la raíz del proyecto en **Android Studio**.
2. Configura `BASE_URL_DEBUG` en `gradle.properties` (o usa el valor por defecto en `app/build.gradle.kts`):
   * **Emulador Android:** `http://10.0.2.2:8080/`
   * **Teléfono físico (misma red Wi-Fi):** `http://TU_IP_LOCAL_DEL_PC:8080/` (verifica tu IPv4 con `ipconfig`).
3. Ejecuta **Run** (`Shift + F10`). Si el backend está apagado, la app continúa operando en modo **Offline-First** usando Room.

---

## 📚 Documentación Adicional
* [`documentacion/MANUAL_TECNICO.md`](documentacion/MANUAL_TECNICO.md) — Arquitectura MVVM, 8 entidades Room, catálogo REST y firma `.jks`.
* [`documentacion/PRUEBAS.md`](documentacion/PRUEBAS.md) — Detalle de las 85 pruebas automatizadas (82 Android + 3 Backend).
* [`documentacion/INFORME_CAMBIOS.md`](documentacion/INFORME_CAMBIOS.md) — Historial de cambios y mejoras colaborativas del equipo.
