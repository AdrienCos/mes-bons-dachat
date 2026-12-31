package io.cosson.bonsdachat

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp

val ticketCorner = 20.dp

/** The dashed line across a ticket. Its notches are painted in the page colour, with a dashed [outline] if any. */
@Composable
fun TicketLine(color: Color, outline: Color? = null) {
    val page = MaterialTheme.colorScheme.background
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(24.dp),
    ) {
        val radius = size.height / 2
        val margin = 20.dp.toPx()
        val dashes = dashedStroke()
        drawLine(
            color = color,
            start = Offset(margin, center.y),
            end = Offset(size.width - margin, center.y),
            strokeWidth = dashes.width,
            pathEffect = dashes.pathEffect,
        )
        for ((x, startAngle) in listOf(0f to -90f, size.width to 90f)) {
            drawCircle(page, radius, Offset(x, center.y))
            outline?.let {
                drawArc(
                    color = it,
                    startAngle = startAngle,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(x - radius, 0f),
                    size = Size(size.height, size.height),
                    style = dashes,
                )
            }
        }
    }
}

@Composable
fun EmptyTicket(title: String) {
    val outline = MaterialTheme.colorScheme.outline
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .drawBehind {
                drawRoundRect(outline, cornerRadius = CornerRadius(ticketCorner.toPx()), style = dashedStroke())
            },
    ) {
        Text(
            text = title,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp),
            style = MaterialTheme.typography.displaySmall.copy(lineBreak = LineBreak.Heading),
        )
        TicketLine(MaterialTheme.colorScheme.outlineVariant, outline)
        Row(
            modifier = Modifier.padding(start = 20.dp, top = 4.dp, end = 20.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_share), contentDescription = null)
            Text(stringResource(R.string.home_share_pdf), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

private fun DrawScope.dashedStroke() =
    Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
