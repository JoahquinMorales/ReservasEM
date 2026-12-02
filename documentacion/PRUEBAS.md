# Informe de Pruebas Unitarias Automatizadas • ReservasEM

## 1. Resumen Ejecutivo
* **Herramienta Android:** JUnit 4 + Kotlin Test (`:app:testDebugUnitTest`)
* **Total de pruebas unitarias Android:** 51
* **Aprobadas:** 51 (100%)
* **Fallidas:** 0
* **Omitidas:** 0
* **Pruebas de Integración Backend (Spring Boot):** 2/2 aprobadas (`ReservaFlowIntegrationTest`)

---

## 2. Detalle de Clases y Casos de Prueba (Android)

### A. `ValidadoresTest` (16 pruebas)
1. `validarNombre_conNombreValido_retornaNull`: Acepta nombres institucionales válidos.
2. `validarNombre_conTextoVacio_retornaMensajeError`: Rechaza campos vacíos.
3. `validarNombre_conMenosDe3Caracteres_retornaMensajeError`: Exige longitud mínima.
4. `validarCorreo_conCorreoInstitucionalValido_retornaNull`: Acepta dominios institucionales válidos.
5. `validarCorreo_conFormatoInvalido_retornaMensajeError`: Rechaza correos mal formateados.
6. `validarClave_conClaveSegura_retornaNull`: Acepta contraseñas válidas con números o símbolos.
7. `validarClave_conMenosDe5Caracteres_retornaMensajeError`: Rechaza contraseñas demasiado cortas.
8. `validarClave_sinNumerosNiSimbolos_retornaMensajeError`: Exige complejidad mínima.
9. `validarMotivo_conTextoValido_retornaNull`: Acepta justificaciones de reserva válidas.
10. `validarMotivo_conTextoVacio_retornaMensajeError`: Rechaza motivos vacíos.
11. `validarMotivoMantencion_cuandoEstaEnMantencionYVacio_retornaError`: Obliga a detallar motivo al bloquear un recinto.
12. `validarMotivoMantencion_cuandoNoEstaEnMantencion_retornaNull`: Permite motivo vacío en recintos operativos.
13. `validarIntegrantes_conDotacionValida_retornaNull`: Valida cantidad de integrantes de escuadra.
14. `validarIntegrantes_conMenosDeDos_retornaError`: Exige mínimo de integrantes.
15. `validarIntegrantes_conTextoNoNumerico_retornaError`: Rechaza valores no numéricos.
16. `validarTerminos_conAceptacion_retornaNull`: Verifica aceptación obligatoria de términos.

### B. `HorariosTest` (7 pruebas)
1. `bloquesOficiales_contieneSieteBloquesReglamentarios`: Valida los 7 bloques oficiales de entrenamiento diario.
2. `diasHabiles_contieneCincoDiasLaborables`: Verifica los 5 días hábiles reglamentarios.
3. `hoyHabil_nuncaEsFinDeSemana`: Garantiza cálculo de fecha hábil excluyendo sábado y domingo.
4. `diaSemanaDeFecha_traduceCorrectamenteAEspanol`: Convierte fechas `LocalDate` a días en español.
5. `sumarSemanas_calculaFechaCorrectamente`: Valida desplazamiento semanal para reservas recurrentes.
6. `obtenerGrupoPorId_retornaGrupoCorrectoOFallback`: Comprueba búsqueda de sector institucional con fallback seguro.
7. `detectarGrupoDeTipo_reconoceCategoriasDeInstitucion`: Clasifica dotación militar, colegios, beneficencia y federaciones.

### C. `ReservaModelTest` (4 pruebas)
1. `codigoPaseEfectivo_cuandoCodigoPaseExiste_retornaCodigoAsignado`: Respeta códigos de pase persistidos.
2. `codigoPaseEfectivo_cuandoCodigoPaseEstaVacio_generaFormatoEstandar`: Genera formato oficial `EM-PASE-`.
3. `fechaVisible_cuandoFechaEstaVacia_retornaDiaSemana`: Fallback seguro al día de la semana.
4. `fechaVisible_cuandoFechaEsIso_retornaFormatoCorto`: Formatea fechas ISO para visualización legible.

### D. `NetworkModelosTest` (9 pruebas)
1. `testMapeoCodigoClimaDespejado`: Mapea código WMO 0 a `☀️ Despejado`.
2. `testMapeoCodigoClimaLluvia`: Mapea código WMO 61 a lluvia moderada/fuerte con `🌧️`.
3. `testMapeoCodigoClimaTormenta`: Mapea código WMO 95 a tormenta eléctrica con `⛈️`.
4. `testCondicionClimaTacticoValoresPorDefecto`: Inicialización segura del modelo climático.
5. `testMapeoReservaModelAReservaDto`: Conversión de entidad Room a DTO REST de Spring Boot.
6. `testFolioGlobalPersonalizadoRespetaIdentificadorUnico`: Integridad del folio único en sincronización.
7. `testActualizarEstadoReservaDtoConstruccion`: Payload `PATCH` para aprobación/rechazo de reservas.
8. `testRegisterRequestDtoYUsuarioDtoConstruccion`: Contratos de registro y usuario centralizado.
9. `testSincronizacionResponseDtoValoresPorDefecto`: Contrato de respuesta de sincronización.

### E. `DetectorCambiosReservasTest` (4 pruebas)
1. `cadeteNotificaSoloAlTransicionarDePendienteAAprobadaSinDuplicar`: Evita alertas duplicadas al aprobar.
2. `cadeteNotificaAlTransicionarDePendienteARechazadaYNoNotificaAntiguas`: Detecta rechazos nuevos sin re-notificar antiguos.
3. `adminNotificaSoloReservasNuevasYSinDuplicarEnRefrescosPosteriores`: Control de avisos al Administrador en polling.
4. `serializacionYDeserializacionDeEstadosYFoliosEsConsistente`: Persistencia consistente de snapshots en DataStore.

### F. `ChatbotMotorTest` (10 pruebas)
1. `climaAdverso_recomiendaRecintoTechadoYOfreceReserva`: Ante lluvia/viento (Open-Meteo), recomienda recintos techados con reserva en 1 toque.
2. `reservaExteriorConLluvia_ofreceAlternativaTechadaSecundaria`: Mantiene la reserva solicitada y sugiere botón secundario techado.
3. `comandoSincronizarServidor_retornaAccionSincronizacion`: Genera acción de sincronización bidireccional con Spring Boot.
4. `cadeteCancelarReserva_retornaAccionCancelarConReservaActiva`: Identifica la reserva activa y ofrece cancelación en 1 toque.
5. `recomendadorPorAforo_filtraCanchasConCapacidadSuficiente`: Filtra recintos operativos según la cantidad de asistentes.
6. `memoriaDeContexto_resuelveRecintoDelTurnoAnterior`: Resuelve referencias entre turnos (ej. «¿Cómo está el tenis?» → «Resérvalo mañana en la tarde»).
7. `adminAprobarPendienteUnica_ofreceAprobarYRechazar`: Ofrece botones directos de aprobación y rechazo para el Oficial Administrador.
8. `adminRechazarConMotivo_extraeMotivoCorrectamente`: Extrae automáticamente el motivo desde la consulta en lenguaje natural.
9. `adminConfirmarUsuariosPendientes_ofreceAccionDirecta`: Permite aprobar cuentas pendientes directamente desde el chat.
10. `adminMantencionPorVozOTexto_extraeMotivoYAlternaEstado`: Permite activar/desactivar mantención de recintos con motivo desde texto o voz.

### G. `ExampleUnitTest` (1 prueba)
1. `addition_isCorrect`: Verificación base del entorno JUnit.

---

## 3. Pruebas de Integración Backend (Spring Boot)
* **`ReservaFlowIntegrationTest` (2 pruebas):**
  1. Flujo completo de autenticación, registro, sincronización de reservas, aprobación/rechazo por folio (`PATCH`) y verificación de persistencia.
  2. Eliminación de reserva por folio (`DELETE /api/v1/reservas/{folio}`) con respuesta `204 No Content` y `404 Not Found` para folios inexistentes.
