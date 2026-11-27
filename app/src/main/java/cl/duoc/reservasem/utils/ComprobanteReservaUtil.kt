package cl.duoc.reservasem.utils

import android.content.Context
import android.content.Intent
import android.widget.Toast
import cl.duoc.reservasem.model.ReservaModel

object ComprobanteReservaUtil {

    fun compartirComprobanteTexto(context: Context, reserva: ReservaModel) {
        try {
            val folio = reserva.codigoPaseEfectivo()
            val estadoTxt = when (reserva.estado) {
                "APROBADA" -> "AUTORIZADA"
                "RECHAZADA" -> "RECHAZADA"
                else -> "EN REVISIÓN"
            }
            val texto = buildString {
                appendLine("🎖️ ESCUELA MILITAR • COMPROBANTE DE RESERVA")
                appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
                appendLine("• Folio Oficial: $folio")
                appendLine("• Estado: $estadoTxt")
                appendLine("• Recinto: ${reserva.nombreCancha}")
                appendLine("• Fecha: ${reserva.fechaVisible()}")
                appendLine("• Horario: ${reserva.bloqueHorario}")
                appendLine("• Responsable: ${reserva.nombreSolicitante}")
                appendLine("• Correo: ${reserva.correoUsuario}")
                appendLine("• Asistentes: ${reserva.cantidadAsistentes} personas")
                if (reserva.implementosSolicitados.isNotBlank()) {
                    appendLine("• Implementos: ${reserva.implementosSolicitados}")
                }
                appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
                appendLine("Presentar este comprobante en Control de Guardia.")
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Comprobante Reserva • ${reserva.nombreCancha}")
                putExtra(Intent.EXTRA_TEXT, texto)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartir Comprobante"))
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo compartir el comprobante", Toast.LENGTH_SHORT).show()
        }
    }
}
