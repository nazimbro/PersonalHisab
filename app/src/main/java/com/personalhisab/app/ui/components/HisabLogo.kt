package com.personalhisab.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.personalhisab.app.ui.theme.HisabTheme

/** Original logo: ledger + rising graph + taka-inspired hook. Same geometry as the launcher icon. */
@Composable
fun HisabLogo(size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val gradient = HisabTheme.colors.accentGradient
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 54f // logo grid is 54 units
        fun p(x: Float, y: Float) = Offset((x - 24f) * u, (y - 28f) * u)
        drawRoundRect(gradient, topLeft = Offset.Zero, size = Size(54 * u, 54 * u), cornerRadius = CornerRadius(8 * u))
        val ink = Color(0xFF101827)
        val line = Path().apply {
            moveTo(p(42f, 68f).x, p(42f, 68f).y); lineTo(p(52f, 56f).x, p(52f, 56f).y)
            lineTo(p(58f, 62f).x, p(58f, 62f).y); lineTo(p(70f, 44f).x, p(70f, 44f).y)
        }
        val st = Stroke(4.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawPath(line, ink, style = st)
        val head = Path().apply {
            moveTo(p(64f, 43f).x, p(64f, 43f).y); lineTo(p(71f, 43f).x, p(71f, 43f).y); lineTo(p(71f, 50f).x, p(71f, 50f).y)
        }
        drawPath(head, ink, style = st)
        val taka = Path().apply {
            moveTo(p(42f, 38f).x, p(42f, 38f).y); lineTo(p(56f, 38f).x, p(56f, 38f).y)
            moveTo(p(49f, 38f).x, p(49f, 38f).y)
            quadraticBezierTo(p(49f, 34f).x, p(49f, 34f).y, p(53f, 34f).x, p(53f, 34f).y)
        }
        drawPath(taka, ink, style = Stroke(3.5f * u, cap = StrokeCap.Round))
    }
}
