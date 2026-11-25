package cl.duoc.reservasem.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.widget.Toast
import androidx.core.content.FileProvider
import cl.duoc.reservasem.model.ReservaModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

object QrGeneradorUtil {

    fun generarQrBitmap(contenido: String, tamano: Int = 512): Bitmap? {
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = MultiFormatWriter().encode(
                contenido,
                BarcodeFormat.QR_CODE,
                tamano,
                tamano,
                hints
            )
            val bitmap = Bitmap.createBitmap(tamano, tamano, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(tamano * tamano)
            for (y in 0 until tamano) {
                val offset = y * tamano
                for (x in 0 until tamano) {
                    pixels[offset + x] = if (matrix[x, y]) 0xFF141B13.toInt() else Color.WHITE
                }
            }
            bitmap.setPixels(pixels, 0, tamano, 0, 0, tamano, tamano)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun generarCodigoBarrasBitmap(contenido: String, ancho: Int = 640, alto: Int = 140): Bitmap? {
        return try {
            val limpio = contenido.replace(Regex("[^A-Za-z0-9\\-]"), "").ifBlank { "EM-PASE-000" }
            val matrix = MultiFormatWriter().encode(
                limpio,
                BarcodeFormat.CODE_128,
                ancho,
                alto
            )
            val bitmap = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
            val pixels = IntArray(ancho * alto)
            for (y in 0 until alto) {
                val offset = y * ancho
                for (x in 0 until ancho) {
                    pixels[offset + x] = if (matrix[x, y]) 0xFF141B13.toInt() else Color.WHITE
                }
            }
            bitmap.setPixels(pixels, 0, ancho, 0, 0, ancho, alto)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    fun compartirPaseQrComoImagen(context: Context, reserva: ReservaModel) {
        try {
            val codigo = reserva.codigoPaseEfectivo()
            val qrBitmap = generarQrBitmap(codigo, 420)
            val barBitmap = generarCodigoBarrasBitmap(codigo, 680, 120)

            val ancho = 900
            val alto = 1180
            val tarjeta = Bitmap.createBitmap(ancho, alto, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(tarjeta)
            canvas.drawColor(Color.WHITE)

            val paintHeader = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF283B25.toInt()
            }
            canvas.drawRect(0f, 0f, ancho.toFloat(), 170f, paintHeader)

            val paintGold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFC5A059.toInt()
                style = Paint.Style.STROKE
                strokeWidth = 6f
            }
            canvas.drawRoundRect(RectF(24f, 24f, ancho - 24f, alto - 24f), 24f, 24f, paintGold)

            val paintTitulo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFC5A059.toInt()
                textSize = 40f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("ESCUELA MILITAR • PASE DE INGRESO", ancho / 2f, 82f, paintTitulo)

            val paintSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("RECINTOS DEPORTIVOS • ${reserva.estado}", ancho / 2f, 130f, paintSub)

            if (qrBitmap != null) {
                canvas.drawBitmap(qrBitmap, (ancho - qrBitmap.width) / 2f, 200f, null)
            }

            val paintBodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF1A2218.toInt()
                textSize = 32f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val paintBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF333333.toInt()
                textSize = 26f
                textAlign = Paint.Align.CENTER
            }

            canvas.drawText(reserva.nombreCancha, ancho / 2f, 675f, paintBodyBold)
            canvas.drawText("Fecha: ${reserva.fechaVisible()}  •  ${reserva.bloqueHorario}", ancho / 2f, 725f, paintBody)
            canvas.drawText("Responsable: ${reserva.nombreSolicitante}", ancho / 2f, 770f, paintBody)
            canvas.drawText("Asistentes: ${reserva.cantidadAsistentes} personas", ancho / 2f, 815f, paintBody)
            if (reserva.implementosSolicitados.isNotBlank()) {
                canvas.drawText("Implementos: ${reserva.implementosSolicitados}", ancho / 2f, 860f, paintBody)
            }

            if (barBitmap != null) {
                canvas.drawBitmap(barBitmap, (ancho - barBitmap.width) / 2f, 920f, null)
            }

            val paintFolio = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF141B13.toInt()
                textSize = 30f
                typeface = Typeface.MONOSPACE
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("FOLIO: $codigo", ancho / 2f, 1090f, paintFolio)

            val archivo = File(context.cacheDir, "pase_qr_${reserva.id}.png")
            FileOutputStream(archivo).use { out ->
                tarjeta.compress(Bitmap.CompressFormat.PNG, 100, out)
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                archivo
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Pase QR Escuela Militar • ${reserva.nombreCancha} (${reserva.fechaVisible()} ${reserva.bloqueHorario}) • Folio: $codigo"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Compartir Pase QR"))
        } catch (e: Exception) {
            Toast.makeText(context, "No se pudo compartir el pase: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
