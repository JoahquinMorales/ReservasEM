package cl.duoc.reservasem.data

import cl.duoc.reservasem.model.CanchaModel
import cl.duoc.reservasem.model.EquipoModel
import cl.duoc.reservasem.model.EventoModel
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.NotificacionModel
import cl.duoc.reservasem.model.PartidoTorneoModel
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.model.UsuarioModel

object DatosDemostracion {

    val usuariosIniciales = listOf(
        UsuarioModel(
            id = 1,
            correo = "admin@escuelamilitar.cl",
            contrasena = "admin_2026",
            nombre = "Mayor (R) Jefe de Deportes EM",
            rol = "ADMIN",
            tipoSolicitante = "Oficial Escuela Militar • Jefatura de Deportes EM",
            estadoCuenta = "APROBADO"
        ),
        UsuarioModel(
            id = 2,
            correo = "cadete@escuelamilitar.cl",
            contrasena = "cadete_1234",
            nombre = "Cadete 3er Año Ignacio Rojas",
            rol = "CADETE",
            tipoSolicitante = "Cadete Escuela Militar • 1ra Compañía EM",
            estadoCuenta = "APROBADO"
        ),
        UsuarioModel(
            id = 3,
            correo = "profesor.atletismo@escuelamilitar.cl",
            contrasena = "profe_1234",
            nombre = "Prof. Carlos Valdivia (Rama Atletismo)",
            rol = "INSTRUCTOR",
            tipoSolicitante = "Profesor / Instructor Militar • Rama Atletismo EM",
            estadoCuenta = "APROBADO"
        ),
        UsuarioModel(
            id = 4,
            correo = "aspirante.soto@escuelamilitar.cl",
            contrasena = "cadete_2026",
            nombre = "Cadete 1er Año Benjamín Soto",
            rol = "CADETE",
            tipoSolicitante = "Cadete Escuela Militar • 2da Compañía EM",
            estadoCuenta = "PENDIENTE"
        ),
        UsuarioModel(
            id = 5,
            correo = "deportes.colegio@alcazar.cl",
            contrasena = "colegio_2026",
            nombre = "Coordinador Deportivo Colegio Alcázar",
            rol = "EXTERNO",
            tipoSolicitante = "Colegio / Establecimiento Escolar • Colegio Alcázar de Las Condes",
            estadoCuenta = "APROBADO"
        ),
        UsuarioModel(
            id = 6,
            correo = "convenio@beneficencia.cl",
            contrasena = "social_2026",
            nombre = "Directora Fundación Rehabilitación y Deporte",
            rol = "EXTERNO",
            tipoSolicitante = "Fundación / Institución de Beneficencia • Fundación Señoras del Ejército",
            estadoCuenta = "APROBADO"
        ),
        UsuarioModel(
            id = 7,
            correo = "torneos@fedachi.cl",
            contrasena = "deporte_2026",
            nombre = "Delegado Técnico Federación Atlética",
            rol = "EXTERNO",
            tipoSolicitante = "Federación / Asociación Deportiva Nacional • FEDACHI",
            estadoCuenta = "PENDIENTE"
        )
    )

    // Las 14 Instalaciones Deportivas Oficiales de la Escuela Militar de Chile
    val canchasOficiales = listOf(
        CanchaModel(
            id = 1,
            nombre = "Cancha de Fútbol Principal (Estadio Militar)",
            categoria = "Cancha",
            capacidad = 44,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 2,
            nombre = "Cancha de Rugby Institucional",
            categoria = "Cancha",
            capacidad = 36,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 3,
            nombre = "Pista Atlética Sintética 400m",
            categoria = "Pista",
            capacidad = 80,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 4,
            nombre = "Piscina Olímpica Temperada",
            categoria = "Piscina",
            capacidad = 50,
            enMantencion = true,
            motivoMantencion = "Tratamiento químico programado y mantención de calderas"
        ),
        CanchaModel(
            id = 5,
            nombre = "Gimnasio Polideportivo Central",
            categoria = "Gimnasio",
            capacidad = 120,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 6,
            nombre = "Sala de Musculación y Fuerza Táctica",
            categoria = "Gimnasio",
            capacidad = 35,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 7,
            nombre = "Canchas de Tenis Arcilla (Sector Norte)",
            categoria = "Cancha",
            capacidad = 12,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 8,
            nombre = "Sala de Esgrima y Combate Cuerpo a Cuerpo",
            categoria = "Sala",
            capacidad = 28,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 9,
            nombre = "Polígono de Tiro Deportivo Cubierto",
            categoria = "Polígono",
            capacidad = 20,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 10,
            nombre = "Picadero y Cancha Ecuestre",
            categoria = "Cancha",
            capacidad = 30,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 11,
            nombre = "Cancha de Básquetbol y Vóleibol Exterior",
            categoria = "Cancha",
            capacidad = 24,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 12,
            nombre = "Pista de Obstáculos de Pentatlón Militar",
            categoria = "Pista",
            capacidad = 40,
            enMantencion = true,
            motivoMantencion = "Inspección estructural de obstáculos de cuerda y foso"
        ),
        CanchaModel(
            id = 13,
            nombre = "Cancha Sintética de Futbolito N° 1",
            categoria = "Cancha",
            capacidad = 18,
            enMantencion = false,
            motivoMantencion = ""
        ),
        CanchaModel(
            id = 14,
            nombre = "Cancha Sintética de Futbolito N° 2",
            categoria = "Cancha",
            capacidad = 18,
            enMantencion = false,
            motivoMantencion = ""
        )
    )

    val reservasIniciales: List<ReservaModel>
        get() {
            val fechaMartes = Horarios.proximaFechaParaDia("Martes")
            val fechaJueves = Horarios.proximaFechaParaDia("Jueves")
            val fechaViernes = Horarios.proximaFechaParaDia("Viernes")
            return listOf(
                ReservaModel(
                    id = 1,
                    canchaId = 1,
                    nombreCancha = "Cancha de Fútbol Principal (Estadio Militar)",
                    correoUsuario = "cadete@escuelamilitar.cl",
                    nombreSolicitante = "Cadete 3er Año Ignacio Rojas",
                    tipoSolicitante = "Cadete Escuela Militar • 1ra Compañía EM",
                    diaSemana = "Martes",
                    bloqueHorario = "16:15 - 17:45",
                    motivoActividad = "Entrenamiento Selección de Fútbol Inter-Escuelas",
                    estado = "APROBADA",
                    motivoRechazo = "",
                    tieneCredencial = true,
                    fecha = fechaMartes,
                    codigoPase = "EM-PASE-001-4821",
                    cantidadAsistentes = 22,
                    nominaParticipantes = "Ignacio Rojas | 20.412.331-K\nMatías Herrera | 20.998.112-4\nDiego Fuentes | 21.104.552-9",
                    implementosSolicitados = "Balones, Petos, Conos",
                    estadoAsistencia = "ASISTIO",
                    horaCheckIn = "16:08"
                ),
                ReservaModel(
                    id = 2,
                    canchaId = 5,
                    nombreCancha = "Gimnasio Polideportivo Central",
                    correoUsuario = "cadete@escuelamilitar.cl",
                    nombreSolicitante = "Cadete 3er Año Ignacio Rojas",
                    tipoSolicitante = "Rama Deportiva / Seleccionado EM",
                    diaSemana = "Jueves",
                    bloqueHorario = "18:00 - 19:30",
                    motivoActividad = "Preparación física de compañía y básquetbol",
                    estado = "PENDIENTE",
                    motivoRechazo = "",
                    tieneCredencial = true,
                    fecha = fechaJueves,
                    codigoPase = "EM-PASE-002-7390",
                    cantidadAsistentes = 15,
                    implementosSolicitados = "Balones, Cronómetro"
                ),
                ReservaModel(
                    id = 3,
                    canchaId = 9,
                    nombreCancha = "Polígono de Tiro Deportivo Cubierto",
                    correoUsuario = "profesor.atletismo@escuelamilitar.cl",
                    nombreSolicitante = "Prof. Carlos Valdivia",
                    tipoSolicitante = "Profesor / Instructor Militar",
                    diaSemana = "Viernes",
                    bloqueHorario = "09:45 - 11:15",
                    motivoActividad = "Práctica selectiva de Pentatlón Militar",
                    estado = "RECHAZADA",
                    motivoRechazo = "Prioridad de instrucción reglamentaria de 4to año",
                    tieneCredencial = false,
                    fecha = fechaViernes,
                    codigoPase = "EM-PASE-003-2154",
                    cantidadAsistentes = 10
                )
            )
        }

    val eventosIniciales: List<EventoModel>
        get() {
            val fechaViernes = Horarios.proximaFechaParaDia("Viernes")
            val fechaMiercoles = Horarios.proximaFechaParaDia("Miércoles")
            return listOf(
                EventoModel(
                    id = 1,
                    titulo = "Torneo Inter-Escuelas Matrices",
                    disciplina = "Pentatlón Militar y Atletismo",
                    recinto = "Pista Atlética Sintética 400m",
                    fecha = "${Horarios.formatearFechaCorta(fechaViernes)} • 08:00 - 09:30",
                    organizador = "Jefatura de Deportes EM",
                    estado = "CONFIRMADO",
                    canchaId = 3,
                    fechaIso = fechaViernes,
                    bloqueHorario = "08:00 - 09:30",
                    cupoMaximoEquipos = 6
                ),
                EventoModel(
                    id = 2,
                    titulo = "Campeonato Interno Inter-Compañías",
                    disciplina = "Fútbol y Rugby",
                    recinto = "Cancha de Fútbol Principal (Estadio Militar)",
                    fecha = "${Horarios.formatearFechaCorta(fechaMiercoles)} • 16:15 - 17:45",
                    organizador = "1ra Compañía de Cadetes",
                    estado = "INSCRIPCIONES ABIERTAS",
                    canchaId = 1,
                    fechaIso = fechaMiercoles,
                    bloqueHorario = "16:15 - 17:45",
                    cupoMaximoEquipos = 8
                )
            )
        }

    val equiposIniciales = listOf(
        EquipoModel(
            id = 1,
            nombreEquipo = "Escuadra Cóndores 1ra Cía",
            compania = "1ra Compañía",
            capitan = "Cadete Ignacio Rojas",
            disciplina = "Fútbol",
            integrantes = 16,
            eventoId = 2
        ),
        EquipoModel(
            id = 2,
            nombreEquipo = "Escuadra Halcones 2da Cía",
            compania = "2da Compañía",
            capitan = "Cadete Benjamín Soto",
            disciplina = "Fútbol",
            integrantes = 15,
            eventoId = 2
        ),
        EquipoModel(
            id = 3,
            nombreEquipo = "Rama Pentatlón EM",
            compania = "Selección Institucional",
            capitan = "Subalférez Martín Soto",
            disciplina = "Pentatlón Militar",
            integrantes = 12,
            eventoId = 1
        )
    )

    val partidosIniciales = listOf(
        PartidoTorneoModel(
            id = 1,
            eventoId = 2,
            ronda = "Fecha 1",
            equipoLocal = "Escuadra Cóndores 1ra Cía",
            equipoVisitante = "Escuadra Halcones 2da Cía",
            marcadorLocal = 3,
            marcadorVisitante = 1,
            estado = "FINALIZADO",
            horario = "Miércoles 16:15"
        ),
        PartidoTorneoModel(
            id = 2,
            eventoId = 2,
            ronda = "Semifinal",
            equipoLocal = "Escuadra Cóndores 1ra Cía",
            equipoVisitante = "3ra Compañía EM",
            marcadorLocal = null,
            marcadorVisitante = null,
            estado = "PROGRAMADO",
            horario = "Viernes 16:15"
        ),
        PartidoTorneoModel(
            id = 3,
            eventoId = 1,
            ronda = "Serie Clasificatoria",
            equipoLocal = "Rama Pentatlón EM",
            equipoVisitante = "Escuela Naval Invitada",
            marcadorLocal = null,
            marcadorVisitante = null,
            estado = "PROGRAMADO",
            horario = "Viernes 08:00"
        )
    )

    val notificacionesIniciales: List<NotificacionModel>
        get() = listOf(
            NotificacionModel(
                id = 1,
                correoDestino = "cadete@escuelamilitar.cl",
                titulo = "Reserva Aprobada • Estadio Militar",
                mensaje = "Tu reserva en Cancha de Fútbol Principal fue autorizada. Ya puedes presentar tu comprobante en guardia.",
                tipo = "RESERVA",
                leida = false,
                fechaHora = Horarios.ahoraFormateado(),
                reservaId = 1
            ),
            NotificacionModel(
                id = 2,
                correoDestino = "TODOS",
                titulo = "Mantención Programada • Piscina Olímpica",
                mensaje = "La Piscina Olímpica Temperada se encuentra temporalmente en tratamiento químico y mantención de calderas.",
                tipo = "MANTENCION",
                leida = false,
                fechaHora = Horarios.ahoraFormateado()
            )
        )
}
