package cl.duoc.reservasem.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cl.duoc.reservasem.DeportesApplication
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.NotificacionModel
import kotlinx.coroutines.flow.first

class RecordatorioReservaWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DeportesApplication ?: return Result.success()
        val sesion = app.preferenciasRepository.sesionFlow.first()
        if (!sesion.notificacionesActivas) return Result.success()

        val reservaId = inputData.getInt(KEY_RESERVA_ID, 0)
        val cancha = inputData.getString(KEY_CANCHA) ?: "Recinto Deportivo"
        val horario = inputData.getString(KEY_HORARIO) ?: ""
        val correo = inputData.getString(KEY_CORREO) ?: ""

        val titulo = "Recordatorio: tu reserva comienza pronto"
        val mensaje = "$cancha ($horario). Ten a mano tu comprobante de reserva para ingresar por guardia."

        NotificadorReservas.mostrarNotificacion(
            context = applicationContext,
            titulo = titulo,
            mensaje = mensaje,
            notifId = 5000 + reservaId
        )

        app.deportesRepository.registrarNotificacion(
            NotificacionModel(
                correoDestino = correo.ifBlank { "TODOS" },
                titulo = titulo,
                mensaje = mensaje,
                tipo = "RECORDATORIO",
                fechaHora = Horarios.ahoraFormateado(),
                reservaId = reservaId
            )
        )
        return Result.success()
    }

    companion object {
        const val KEY_RESERVA_ID = "reserva_id"
        const val KEY_CANCHA = "cancha"
        const val KEY_HORARIO = "horario"
        const val KEY_CORREO = "correo"
    }
}
