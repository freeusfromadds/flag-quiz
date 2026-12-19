package io.github.freeusfromadds.flagquiz.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.ui.unit.dp
import io.github.freeusfromadds.flagquiz.core.ColourShare
import kotlin.math.roundToInt

/**
 * A pie chart of a flag's colours, with a legend of percentages.
 * Takes the same space as a flag so the layout doesn't jump.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColourPie(colours: List<ColourShare>, modifier: Modifier = Modifier) {
    val outline = MaterialTheme.colorScheme.outline
    Column(modifier.aspectRatio(FLAG_BOX_RATIO), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxHeight().aspectRatio(1f), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxHeight().aspectRatio(1f)) {
                val inset = 2.dp.toPx()
                val arcSize = Size(size.minDimension - 2 * inset, size.minDimension - 2 * inset)
                val topLeft = Offset((size.width - arcSize.width) / 2, (size.height - arcSize.height) / 2)
                var start = -90f
                for (c in colours) {
                    val sweep = c.share * 360f
                    drawArc(Color(c.argb), start, sweep, useCenter = true, topLeft = topLeft, size = arcSize)
                    // Thin lines between slices, so white slices stay visible.
                    drawArc(
                        outline, start, sweep, useCenter = true, topLeft = topLeft, size = arcSize,
                        style = Stroke(width = 1.dp.toPx()),
                    )
                    start += sweep
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            for (c in colours) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(c.argb))
                            .border(1.dp, outline, RoundedCornerShape(3.dp)),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(percent(c.share), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private fun percent(share: Float): String {
    val p = (share * 100).roundToInt()
    return if (p < 1) "<1%" else "$p%"
}
