package cl.duoc.reservasem.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Texto que se reduce automáticamente (hasta [minFontSize]) para que quepa completo
 * en el ancho disponible, sin cortarse con "…". Si aun con el tamaño mínimo no cabe,
 * se permite saltar de línea hasta [maxLines].
 */
@Composable
fun TextoAjustable(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
    minFontSize: TextUnit = 9.sp
) {
    val baseSize = if (style.fontSize != TextUnit.Unspecified) style.fontSize else 14.sp
    var escala by remember(text, baseSize) { mutableStateOf(1f) }
    var listo by remember(text, baseSize) { mutableStateOf(false) }
    val minEscala = (minFontSize.value / baseSize.value).coerceIn(0.3f, 1f)

    Text(
        text = text,
        modifier = modifier.drawWithContent { if (listo) drawContent() },
        style = style.copy(
            fontSize = baseSize * escala,
            lineHeight = if (style.lineHeight != TextUnit.Unspecified) style.lineHeight * escala else style.lineHeight
        ),
        color = color,
        fontWeight = fontWeight,
        textAlign = textAlign,
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = TextOverflow.Clip,
        onTextLayout = { resultado ->
            if ((resultado.didOverflowWidth || resultado.didOverflowHeight) && escala > minEscala + 0.001f) {
                escala = (escala * 0.9f).coerceAtLeast(minEscala)
            } else {
                listo = true
            }
        }
    )
}
