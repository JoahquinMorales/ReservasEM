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
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import cl.duoc.reservasem.MainActivity
import cl.duoc.reservasem.R
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ReservaModel
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object NotificadorReservas {

    const val CHANNEL_ID = "reservas_em_alertas"
    private const val CHANNEL_NAME = "Alertas y Recordatorios de Reservas EM"
    private const val CHANNEL_DESC = "Notificaciones de aprobación, mantención, lista de espera y recordatorios"

    fun crearCanalSiNoExiste(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESC
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun mostrarNotificacion(
        context: Context,
        titulo: String,
        mensaje: String,
        notifId: Int = System.currentTimeMillis().toInt()
    ) {
        crearCanalSiNoExiste(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val permiso = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            if (permiso != PackageManager.PERMISSION_GRANTED) return
        }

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
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText(mensaje))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
        } catch (_: SecurityException) {
            // Permiso denegado por el usuario
        }
    }

    fun programarRecordatorioReserva(context: Context, reserva: ReservaModel) {
        val fecha = Horarios.parsearFechaIso(reserva.fecha)
            ?: Horarios.parsearFechaIso(Horarios.proximaFechaParaDia(reserva.diaSemana))
            ?: return

        val inicioStr = reserva.bloqueHorario.substringBefore("-").trim()
        val partes = inicioStr.split(":")
        val hora = partes.getOrNull(0)?.toIntOrNull() ?: 8
        val minuto = partes.getOrNull(1)?.toIntOrNull() ?: 0

        val inicioReserva = LocalDateTime.of(fecha, LocalTime.of(hora, minuto))
        val momentoRecordatorio = inicioReserva.minusMinutes(30)
        val ahora = LocalDateTime.now()

        val delayMinutos = Duration.between(ahora, momentoRecordatorio).toMinutes().coerceAtLeast(1L)

        val input = Data.Builder()
            .putInt(RecordatorioReservaWorker.KEY_RESERVA_ID, reserva.id)
            .putString(RecordatorioReservaWorker.KEY_CANCHA, reserva.nombreCancha)
            .putString(RecordatorioReservaWorker.KEY_HORARIO, "${reserva.fechaVisible()} • ${reserva.bloqueHorario}")
            .putString(RecordatorioReservaWorker.KEY_CORREO, reserva.correoUsuario)
            .build()

        val request = OneTimeWorkRequestBuilder<RecordatorioReservaWorker>()
            .setInitialDelay(delayMinutos, TimeUnit.MINUTES)
            .setInputData(input)
            .addTag("recordatorio_reserva_${reserva.id}")
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "recordatorio_reserva_${reserva.id}",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelarRecordatorioReserva(context: Context, reservaId: Int) {
        WorkManager.getInstance(context).cancelUniqueWork("recordatorio_reserva_$reservaId")
    }
}
