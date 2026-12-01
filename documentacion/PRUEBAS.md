# Informe de Pruebas Unitarias Automatizadas • ReservasEM

## 1. Resumen Ejecutivo
* **Herramienta:** JUnit 4 + Kotlin Test
* **Total de pruebas ejecutadas:** 41
* **Aprobadas:** 41 (100%)
* **Fallidas:** 0
* **Omitidas:** 0
* **Tiempo de ejecución:** ~10 segundos

---

## 2. Detalle de Clases y Casos de Prueba

### A. ValidadoresTest (16 pruebas)
1. `validarRut_rutValidoSinPuntos_retornaNull`: Valida RUT válido en formato simple (ej: 11111111-1).
2. `validarRut_rutValidoConPuntos_retornaNull`: Valida formato con puntos de miles.
3. `validarRut_rutConKMayuscula_retornaNull`: Valida dígito verificador 'K'.
4. `validarRut_rutConKMinuscula_retornaNull`: Valida normalización de 'k' a mayúscula.
5. `validarRut_rutVacio_retornaError`: Rechaza campos vacíos.
6. `validarRut_formatoInvalido_retornaError`: Rechaza cadenas sin guion o con caracteres extraños.
7. `validarRut_digitoVerificadorErroneo_retornaError`: Comprueba algoritmo Módulo 11 con dígito alterado.
8. `validarCorreo_correoInstitucionalValido_retornaNull`: Acepta dominios `@ejercito.cl`, `@escuelamilitar.cl`.
9. `validarCorreo_correoSinArroba_retornaError`: Rechaza correos sin `@`.
10. `validarCorreo_correoVacio_retornaError`: Exige ingreso obligatorio.
11. `validarClave_claveSegura_retornaNull`: Acepta claves de más de 5 caracteres con combinación de números o símbolos.
12. `validarClave_claveCorta_retornaError`: Rechaza contraseñas de menos de 5 caracteres.
13. `validarCantidadAsistentes_aforoValido_retornaNull`: Permite números dentro del límite de aforo del recinto.
14. `validarCantidadAsistentes_ceroOMenos_retornaError`: Exige al menos 1 participante.
15. `validarCantidadAsistentes_excedeAforo_retornaError`: Bloquea solicitudes que superan la capacidad física de la cancha.
16. `validarMotivo_motivoDetallado_retornaNull`: Valida justificaciones operativas de longitud requerida.

### B. HorariosTest (7 pruebas)
1. `bloquesHorariosOficiales_contieneBloquesReglamentarios`: Valida los 8 bloques de entrenamiento militar diarios.
2. `proximosDiasHabiles_excluyeFinesDeSemana`: Verifica que la selección excluya sábados y domingos para reservas regulares.
3. `diaSemanaDeFecha_fechaConocida_retornaDiaCorrecto`: Convierte fechas ISO a días de la semana en español.
4. `agregarSemanasAFechaIso_sumaCorrectamente`: Valida cálculo de fechas para reservas recurrentes.
5. `gruposInstitucionales_contieneCategoriasOficiales`: Verifica que existan los grupos de convenio (Militar EM, Colegios, Beneficencia, Federaciones).
6. `obtenerGrupoPorId_idInexistente_retornaDefault`: Fallback seguro a Dotación Escuela Militar.
7. `validarCrucesHorarios_sinConflicto`: Algoritmo de detección de dobles reservas para una misma cancha y bloque.

### C. ReservaModelTest (5 pruebas)
1. `codigoPaseEfectivo_sinPasePrevio_generaCodigoConPrefijo`: Genera identificador seguro con prefijo `EM-PASE-`.
2. `codigoPaseEfectivo_conPaseExistente_retornaElMismo`: Respeta pases ya generados.
3. `fechaVisible_conFechaIso_formateaCorrectamente`: Formatea fechas legibles para el cadete y el oficial.
4. `listaImplementos_parseaCadenaSeparadaPorComas`: Convierte peticiones de material en listas limpias.
5. `folioUnico_formatoCorrecto`: Genera correlativos normalizados `FOLIO-EM-XXXX`.

### D. NetworkModelosTest (13 pruebas)
1. `testMapeoCodigoClimaDespejado`: Mapea WMO 0 a `☀️ Despejado`.
2. `testMapeoCodigoClimaLluvia`: Mapea WMO 61 a alerta de lluvia moderada/fuerte con `🌧️`.
3. `testMapeoCodigoClimaTormenta`: Mapea WMO 95 a alerta de tormenta eléctrica con `⛈️`.
4. `testCondicionClimaTacticoValoresPorDefecto`: Inicializa valores de meteorología de forma segura.
5. `testMapeoReservaModelAReservaDto`: Valida transformación de modelos de Room Database a DTOs de Spring Boot.
6. `testSincronizacionResponseDtoValoresPorDefecto`: Comprueba contrato de respuesta del microservicio central.
7. `testActualizarEstadoReservaDto`: Valida payload de cambio de estado (APROBADA / RECHAZADA).
8. `testCanchaDtoMapeo`: Valida serialización del catálogo centralizado de canchas.
9. `testAuthResponseDto`: Valida token de autenticación y datos de usuario retornado.
10. `testLoginRequestDto`: Valida solicitud de credenciales centralizadas.
11. `testUsuarioDto`: Valida DTO de perfil de usuario.
12. `testReservaDtoConFolioNull`: Manejo resiliente de folios generados dinámicamente.
13. `testSincronizacionResponseDtoConListas`: Valida conciliación de arrays en respuestas remotas.
