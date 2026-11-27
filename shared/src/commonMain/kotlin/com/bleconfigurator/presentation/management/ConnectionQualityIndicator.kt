package com.bleconfigurator.presentation.management

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class QualityLevel(
    val bars: Int,
    val label: String,
    val color: Color
)

private fun qualityFor(rssi: Int?): QualityLevel {
    val errorColor = Color(0xFFEF5350)
    val excellent = Color(0xFF66BB6A)
    val primary = ManagementColors.primary
    val warn = Color(0xFFE6A700)
    return when {
        rssi == null -> QualityLevel(0, "Sem sinal", ManagementColors.onSurfaceVariant)
        rssi >= -60 -> QualityLevel(4, "Excelente", excellent)
        rssi >= -70 -> QualityLevel(3, "Bom", primary)
        rssi >= -80 -> QualityLevel(2, "Razoável", warn)
        rssi >= -90 -> QualityLevel(1, "Fraco", errorColor)
        else -> QualityLevel(1, "Muito fraco", errorColor)
    }
}

@Composable
fun ConnectionQualityIndicator(
    rssi: Int?,
    modifier: Modifier = Modifier
) {
    val quality = qualityFor(rssi)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ManagementColors.cardBackground,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SignalBars(level = quality.bars, color = quality.color)
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Sinal: ${quality.label}",
                modifier = Modifier.weight(1f),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ManagementColors.onSurface
            )
            if (rssi != null) {
                Text(
                    text = "$rssi dBm",
                    fontSize = 12.sp,
                    color = ManagementColors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SignalBars(level: Int, color: Color) {
    val inactive = ManagementColors.outline
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.height(18.dp)
    ) {
        val heights = listOf(6.dp, 10.dp, 14.dp, 18.dp)
        heights.forEachIndexed { index, h ->
            val active = index < level
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(h)
                    .background(
                        color = if (active) color else inactive,
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}
