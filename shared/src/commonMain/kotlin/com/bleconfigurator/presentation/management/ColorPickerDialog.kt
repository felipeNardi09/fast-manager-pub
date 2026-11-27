package com.bleconfigurator.presentation.management

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ColorPickerDialog(
    initialColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit
) {
    var red by remember { mutableStateOf((initialColor.red * 255f).toInt().coerceIn(0, 255)) }
    var green by remember { mutableStateOf((initialColor.green * 255f).toInt().coerceIn(0, 255)) }
    var blue by remember { mutableStateOf((initialColor.blue * 255f).toInt().coerceIn(0, 255)) }

    val current = Color(red = red / 255f, green = green / 255f, blue = blue / 255f)

    AlertDialog(
        containerColor = ManagementColors.cardBackground,
        titleContentColor = ManagementColors.onSurface,
        textContentColor = ManagementColors.onSurface,
        onDismissRequest = onDismiss,
        title = { Text("Escolher cor") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .weight(1f)
                            .background(current, RoundedCornerShape(8.dp))
                            .border(1.dp, ManagementColors.outline, RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = current.toHexString(),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = ManagementColors.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                ChannelSlider(
                    label = "R",
                    value = red,
                    accent = Color(0xFFE53935),
                    onValueChange = { red = it }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ChannelSlider(
                    label = "G",
                    value = green,
                    accent = Color(0xFF43A047),
                    onValueChange = { green = it }
                )
                Spacer(modifier = Modifier.height(8.dp))
                ChannelSlider(
                    label = "B",
                    value = blue,
                    accent = Color(0xFF1E88E5),
                    onValueChange = { blue = it }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(current) }) {
                Text("OK", color = ManagementColors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = ManagementColors.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun ChannelSlider(
    label: String,
    value: Int,
    accent: Color,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.width(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = accent.copy(alpha = 0.3f)
            ),
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value.toString().padStart(3),
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = ManagementColors.onSurface,
            modifier = Modifier.width(32.dp)
        )
    }
}

private fun Color.toHexString(): String {
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return "#" + r.toHex2() + g.toHex2() + b.toHex2()
}

private fun Int.toHex2(): String {
    val s = toString(16).uppercase()
    return if (s.length == 1) "0$s" else s
}
