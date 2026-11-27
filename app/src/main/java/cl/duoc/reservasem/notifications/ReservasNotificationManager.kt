package cl.duoc.reservasem.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import cl.duoc.reservasem.MainActivity
import cl.duoc.reservasem.R
import cl.duoc.reservasem.model.ReservaModel
import kotlin.math.abs

/**
 * Gestor de notificaciones locales del sistema Android para eventos de sincronización:
 * - Cadete / Estudiante: transición PENDIENTE -> APROBADA o RECHAZADA.
 * - Administrador: llegada de nuevas solicitudes desde otros dispositivos.
 */
object ReservasNotificationManager {

    const val CHANNEL_ID = "reservas_em_sync_estado"
    private const val CHANNEL_NAME = "Actualizaciones de Reservas EM"
    private const val CHANNEL_DESC = "Avisos cuando una reserva es aprobada, rechazada o llega una nueva solicitud"

    fun crearCanalSiNoExiste(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun tienePermisoNotificaciones(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun notificarCambioEstadoCadete(
        context: Context,
        transicion: TransicionEstadoReserva
    ) {
        val reserva = transicion.reserva
        val folio = reserva.folioUnico()
        val esAprobada = transicion.estadoNuevo == "APROBADA"

        val titulo = if (esAprobada) {
            "Reserva Aprobada • ${reserva.nombreCancha}"
        } else {
            "Reserva Rechazada • ${reserva.nombreCancha}"
        }

        val detalle = buildString {
            append("Folio $folio • ${reserva.fechaVisible()} (${reserva.bloqueHorario}). ")
            if (esAprobada) {
                append("Estado: APROBADA. Ya puedes presentar tu comprobante.")
            } else {
                append("Estado: RECHAZADA.")
                if (reserva.motivoRechazo.isNotBlank()) {
                    append(" Motivo: ${reserva.motivoRechazo}")
                }
            }
        }

        val notifId = 50_000 + abs("$folio-${transicion.estadoNuevo}".hashCode() % 40_000)
        mostrar(context = context, titulo = titulo, texto = detalle, notifId = notifId)
    }

    fun notificarNuevasReservasAdmin(
        context: Context,
        nuevasReservas: List<ReservaModel>
    ) {
        if (nuevasReservas.isEmpty()) return

        if (nuevasReservas.size == 1) {
            val r = nuevasReservas.first()
            val folio = r.folioUnico()
            val titulo = "Nueva Solicitud • ${r.nombreCancha}"
            val texto = "${r.nombreSolicitante} solicitó ${r.fechaVisible()} (${r.bloqueHorario}) • Folio $folio [${r.estado}]"
            val notifId = 90_000 + abs(folio.hashCode() % 40_000)
            mostrar(context = context, titulo = titulo, texto = texto, notifId = notifId)
        } else {
            val titulo = "${nuevasReservas.size} nuevas solicitudes de reserva"
            val resumen = nuevasReservas.take(3).joinToString(" • ") {
                "${it.nombreCancha} (${it.folioUnico()})"
            }
            val sufijo = if (nuevasReservas.size > 3) " y ${nuevasReservas.size - 3} más." else "."
            val notifId = 95_000 + abs(nuevasReservas.joinToString { it.folioUnico() }.hashCode() % 30_000)
            mostrar(context = context, titulo = titulo, texto = "$resumen$sufijo", notifId = notifId)
        }
    }

    private fun mostrar(
        context: Context,
        titulo: String,
        texto: String,
        notifId: Int
    ) {
        crearCanalSiNoExiste(context)
        if (!tienePermisoNotificaciones(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Permiso denegado por el usuario en tiempo de ejecución: no bloquear la app
        }
    }
}
