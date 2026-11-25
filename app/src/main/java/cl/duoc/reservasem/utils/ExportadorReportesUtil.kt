package cl.duoc.reservasem.utils

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import cl.duoc.reservasem.model.EstadisticaCategoriaModel
import cl.duoc.reservasem.model.EstadisticaDiaModel
import cl.duoc.reservasem.model.EstadisticaSectorModel
import cl.duoc.reservasem.model.Horarios
import cl.duoc.reservasem.model.ReservaModel
import cl.duoc.reservasem.model.ResumenOperativoModel
import java.io.File
import java.io.FileOutputStream

object ExportadorReportesUtil {

    fun exportarReportePdf(
        context: Context,
        resumen: ResumenOperativoModel,
        porCategoria: List<EstadisticaCategoriaModel>,
        porDia: List<EstadisticaDiaModel>,
        porSector: List<EstadisticaSectorModel>,
        reservas: List<ReservaModel>
    ) {
        try {
            val pdf = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = pdf.startPage(pageInfo)
            val canvas = page.canvas

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF283B25.toInt() }
            canvas.drawRect(0f, 0f, 595f, 82f, headerPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFC5A059.toInt()
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF283B25.toInt()
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF222222.toInt()
                textSize = 10.5f
            }
            val linePaint = Paint().apply {
                color = 0xFFC5A059.toInt()
                strokeWidth = 1.5f
            }

            canvas.drawText("ESCUELA MILITAR • INFORME DE RESERVAS DEPORTIVAS", 32f, 36f, titlePaint)
            canvas.drawText("Generado: ${Horarios.ahoraFormateado()} • Jefatura de Deportes EM", 32f, 60f, subPaint)

            var y = 112f
            canvas.drawText("1. BALANCE OPERATIVO GENERAL", 32f, y, sectionPaint)
            y += 6f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 18f
            canvas.drawText("• Recintos operativos: ${resumen.canchasOperativas} de ${resumen.totalCanchas} (${resumen.canchasEnMantencion} en mantención)", 40f, y, bodyPaint)
            y += 16f
            canvas.drawText("• Reservas totales: ${resumen.totalReservas} (Aprobadas: ${resumen.reservasAprobadas} | Pendientes: ${resumen.reservasPendientes} | Rechazadas: ${resumen.reservasRechazadas})", 40f, y, bodyPaint)
            y += 16f
            canvas.drawText("• Control de asistencia: ${resumen.reservasConCheckIn} Check-In confirmados | ${resumen.reservasNoShow} No-Show | ${resumen.personasEnListaEspera} en lista de espera", 40f, y, bodyPaint)

            y += 28f
            canvas.drawText("2. DEMANDA POR DÍA HÁBIL", 32f, y, sectionPaint)
            y += 6f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 18f
            porDia.forEach { d ->
                canvas.drawText("• ${d.dia}: ${d.cantidad} reserva(s)", 40f, y, bodyPaint)
                y += 15f
            }

            y += 14f
            canvas.drawText("3. DISTRIBUCIÓN POR SECTOR INSTITUCIONAL", 32f, y, sectionPaint)
            y += 6f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 18f
            porSector.forEach { s ->
                canvas.drawText("• ${s.sector}: ${s.cantidad} reserva(s)", 40f, y, bodyPaint)
                y += 15f
            }

            y += 14f
            canvas.drawText("4. DEMANDA POR CATEGORÍA DE RECINTO", 32f, y, sectionPaint)
            y += 6f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 18f
            porCategoria.take(8).forEach { c ->
                canvas.drawText("• ${c.categoria}: ${c.cantidadSolicitudes} solicitud(es)", 40f, y, bodyPaint)
                y += 15f
            }

            y += 14f
            canvas.drawText("5. ÚLTIMAS RESERVAS REGISTRADAS", 32f, y, sectionPaint)
            y += 6f
            canvas.drawLine(32f, y, 563f, y, linePaint)
            y += 18f
            reservas.take(12).forEach { r ->
                if (y < 805f) {
                    val linea = "${r.fechaVisible()} ${r.bloqueHorario} | ${r.nombreCancha.take(26)} | ${r.nombreSolicitante.take(18)} | ${r.estado}"
                    canvas.drawText(linea, 36f, y, bodyPaint)
                    y += 14f
                }
            }

            pdf.finishPage(page)

            val archivo = File(context.cacheDir, "reporte_reservas_em.pdf")
            FileOutputStream(archivo).use { out -> pdf.writeTo(out) }
            pdf.close()

            compartirArchivo(context, archivo, "application/pdf", "Exportar Informe PDF")
        } catch (e: Exception) {
            Toast.makeText(context, "Error al generar PDF: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun exportarReporteCsv(
        context: Context,
        reservas: List<ReservaModel>
    ) {
        try {
            val sb = StringBuilder()
            sb.append("\uFEFF") // BOM UTF-8 para Excel
            sb.appendLine("Folio,Fecha,Dia,Bloque,Recinto,Solicitante,Correo,Sector,Asistentes,Implementos,Estado,Asistencia,CheckIn")
            reservas.forEach { r ->
                val campos = listOf(
                    r.codigoPaseEfectivo(),
                    r.fecha.ifBlank { r.diaSemana },
                    r.diaSemana,
                    r.bloqueHorario,
                    r.nombreCancha,
                    r.nombreSolicitante,
                    r.correoUsuario,
                    r.tipoSolicitante,
                    r.cantidadAsistentes.toString(),
                    r.implementosSolicitados,
                    r.estado,
                    r.estadoAsistencia,
                    r.horaCheckIn
                ).joinToString(",") { escaparCsv(it) }
                sb.appendLine(campos)
            }

            val archivo = File(context.cacheDir, "reporte_reservas_em.csv")
            archivo.writeText(sb.toString(), Charsets.UTF_8)
            compartirArchivo(context, archivo, "text/csv", "Exportar Planilla CSV")
        } catch (e: Exception) {
            Toast.makeText(context, "Error al generar CSV: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun escaparCsv(valor: String): String {
        val limpio = valor.replace("\"", "\"\"").replace("\n", " ")
        return "\"$limpio\""
    }

    private fun compartirArchivo(context: Context, archivo: File, mimeType: String, titulo: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", archivo)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Informe Reservas Escuela Militar")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, titulo))
    }
}
