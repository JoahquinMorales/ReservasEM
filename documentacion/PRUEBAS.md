# Informe de Pruebas Automatizadas • ReservasEM (EFT DSY1105)

## 1. Resumen Ejecutivo
* **Herramientas Android:** JUnit 4 + **MockK 1.13.12** + **kotlinx-coroutines-test 1.8.1** (`:app:testDebugUnitTest`)
* **Total de pruebas unitarias Android:** **82**
* **Aprobadas:** **82 (100%)** | **Fallidas:** **0** | **Omitidas:** **0**
* **Herramientas Backend:** Spring Boot Test + MockMvc (`mvn test`)
* **Pruebas de Integración Backend:** **3/3 aprobadas (100%)** (`ReservaFlowIntegrationTest`)
* **Total Global de Pruebas del Proyecto:** **85/85 aprobadas (100%)**

---

## 2. Pruebas Unitarias de ViewModels, Repositorio y POO (JUnit + MockK + Coroutines)

### A. `LoginViewModelTest` (7 pruebas — MockK + Coroutines)
1. `iniciarSesion_conCredencialesValidas_autenticaYGuardaRolNormalizado`: Verifica login exitoso con repositorio mockeado y actualización de `usuarioAutenticado` y `rolSeleccionado`.
2. `iniciarSesion_conCamposVacios_muestraErroresDeValidacionSinLlamarRepositorio`: Valida feedback inmediato de formulario sin invocar red ni base local.
3. `iniciarSesion_conCredencialesInvalidas_muestraErrorYNoAutentica`: Maneja rechazo de credenciales con mensaje de error controlado.
4. `cargarCredencialesDemo_paraCadaRol_completaFormularioYRolCorrecto`: Valida carga rápida de los 4 roles (`ADMIN`, `INSTRUCTOR`, `CADETE`, `EXTERNO`).
5. `recuperarContrasena_conDatosValidos_invocaRepositorioYReportaExito`: Verifica flujo completo de recuperación de contraseña con feedback positivo.
6. `recuperarContrasena_conClavesNoCoincidentes_muestraErrorSinLlamarRepositorio`: Valida coincidencia obligatoria de nueva contraseña y confirmación.
7. `recuperarContrasena_conCuentaNoEncontrada_muestraErrorDelRepositorio`: Verifica manejo de error cuando el correo/RUT no coincide.

### B. `AppViewModelTest` (4 pruebas — MockK + Coroutines)
1. `actualizarPerfilUsuario_conDatosValidos_actualizaEstadoYPersisteSesion`: Verifica actualización reactiva de `usuarioActivo` y persistencia en `PreferenciasRepository`.
2. `actualizarPerfilUsuario_conNombreCorto_muestraErrorSinLlamarRepositorio`: Valida rechazo de nombres con menos de 3 caracteres.
3. `actualizarPerfilUsuario_conNuevaClaveInvalida_muestraErrorDeValidacion`: Valida complejidad mínima al cambiar contraseña desde el perfil.
4. `cerrarSesion_limpiaUsuarioActivoYPreferencias`: Verifica limpieza de estado reactivo y DataStore al cerrar sesión.

### C. `AdminViewModelTest` (3 pruebas — MockK + Coroutines)
1. `alternarMantencion_conMotivoValido_actualizaEstadoCanchaEnRepositorio`: Valida invocación al repositorio para bloquear recinto y notificar reservas afectadas.
2. `alternarMantencion_sinMotivoCuandoActiva_muestraMensajeErrorYNoActualiza`: Impide poner una cancha en mantención sin especificar motivo.
3. `sincronizarServidor_cuandoBackendRespondeExito_actualizaMensajeOperacion`: Valida sincronización bidireccional con el microservicio Spring Boot.

### D. `DeportesRepositoryTest` (11 pruebas — MockK + Coroutines)
1. `autenticarConBackend_cuandoBackendRespondeExito_sincronizaUsuarioEnRoom`: Verifica login remoto exitoso y persistencia local.
2. `autenticarConBackend_cuandoBackendFalla_haceFallbackARoomLocal`: Valida estrategia **Offline-First** cuando el servidor no responde.
3. `recuperarContrasenaConBackend_cuandoBackendRespondeOk_actualizaRoomYRetornaExito`: Verifica restablecimiento remoto + sincronización local.
4. `recuperarContrasenaConBackend_cuandoSinConexion_actualizaDirectamenteEnRoom`: Verifica recuperación offline validando correo y RUT en Room.
5. `actualizarPerfilConBackend_cuandoBackendRespondeOk_persisteCambiosEnRoom`: Valida `PUT /api/v1/auth/perfil` y persistencia en Room.
6. `actualizarPerfilConBackend_cuandoSinConexion_actualizaLocalmenteEnRoom`: Valida edición de perfil resiliente sin conexión.
7. `crearReserva_insertaEnRoomYNotificaAlSolicitante`: Verifica creación local y generación de notificación.
8. `cancelarReserva_conFolio_eliminaEnBackendYEnRoom`: Verifica sincronización `DELETE /api/v1/reservas/{folio}` y borrado local.
9. `eliminarUsuario_sincronizaConBackendYEliminaDeRoom`: Verifica sincronización `DELETE /api/v1/auth/usuarios/{id}` y borrado en Room.
10. `actualizarEstadoCancha_enMantencion_enviaPatchYNotificaReservasActivas`: Verifica envío `PATCH /api/v1/canchas/{id}/mantencion` y generación de notificación `MANTENCION` a las reservas activas afectadas.
11. `poblarBaseDatosInicialSiVacia_insertaDatosCuandoEstaVacia`: Verifica carga inicial de usuarios (4 roles), 14 canchas, reservas y eventos.

### E. `RolPoliticaTest` (6 pruebas — Herencia y Polimorfismo POO)
1. `fabricaRoles_creaSubclaseCorrectaParaCadaUnoDeLosCuatroRoles`: Comprueba que `FabricaRoles.obtenerPolitica()` instancia `RolOficialAdmin`, `RolInstructor`, `RolCadete` y `RolExternoConvenio`.
2. `fabricaRoles_mantieneCompatibilidadConRolLegacyUsuario`: Garantiza retrocompatibilidad mapeando `"USUARIO"` a `RolCadete`.
3. `evaluarReserva_externoBloqueadoEnPoligonoDeTiroYRestringidoAUnaActiva`: Verifica restricción de recintos tácticos y límite de 1 reserva para `EXTERNO`.
4. `evaluarReserva_cadetePermiteHastaTresReservasActivas`: Verifica límite de 3 reservas activas para `CADETE`.
5. `evaluarReserva_instructorPermiteCincoReservasYCrearEventos`: Verifica prioridad, límite de 5 reservas y permiso `puedeCrearEventos = true` para `INSTRUCTOR`.
6. `evaluarReserva_adminSinLimiteYRutaDeInicioAdmin`: Verifica `rutaInicio() == "admin"` y sin tope de reservas para `ADMIN`.

---

## 3. Pruebas Unitarias de Dominio, Validadores, Horarios, Red y Chatbot

### F. `ValidadoresTest` (16 pruebas)
Validación de nombres, correos institucionales, contraseñas seguras, motivos de reserva y mantención, dotación de integrantes y aceptación de términos.

### G. `HorariosTest` (7 pruebas)
7 bloques oficiales, 5 días hábiles, cálculo de fecha hábil excluyendo fines de semana, traducción al español, recurrencia semanal y clasificación institucional.

### H. `ReservaModelTest` (4 pruebas)
Generación de código de pase militar (`EM-PASE-`), fallback seguro de fecha visible y formateo ISO corto.

### I. `NetworkModelosTest` (9 pruebas)
Códigos WMO de Open-Meteo (despejado, lluvia, tormenta), valores por defecto de clima táctico y transformación de DTOs de Spring Boot (`ReservaDto`, `ActualizarEstadoReservaDto`, `RegisterRequestDto`, `SincronizacionResponseDto`).

### J. `DetectorCambiosReservasTest` (4 pruebas)
Detección de transiciones de estado (`PENDIENTE` → `APROBADA`/`RECHAZADA`) y reservas nuevas para administrador sin alertas duplicadas.

### K. `ChatbotMotorTest` (10 pruebas)
Motor basado en reglas (`MotorChatbotReservas`): recomendaciones ante lluvia/viento, acciones en 1 toque (reservar, cancelar, sincronizar, aprobar/rechazar, mantención), filtro por aforo y memoria de contexto entre turnos.

### L. `ExampleUnitTest` (1 prueba)
Verificación base del entorno JUnit.

---

## 4. Pruebas de Integración Backend (Spring Boot)
* **`ReservaFlowIntegrationTest` (3 pruebas):**
  1. Flujo completo de autenticación, registro, sincronización de reservas, aprobación/rechazo por folio (`PATCH`) y verificación de persistencia.
  2. Eliminación de reserva por folio (`DELETE /api/v1/reservas/{folio}`) con respuesta `204 No Content` y `404 Not Found` para folios inexistentes.
  3. **`flujoRecuperacionContrasenaYActualizacionPerfilConRolesDiferenciados`**: valida registro con roles `INSTRUCTOR` y `EXTERNO`, recuperación de contraseña (`POST /api/v1/auth/recuperar`), login con la nueva clave, actualización de perfil (`PUT /api/v1/auth/perfil`) y verificación de eventos en `GET /api/v1/auth/usuarios/{id}/historial`.
