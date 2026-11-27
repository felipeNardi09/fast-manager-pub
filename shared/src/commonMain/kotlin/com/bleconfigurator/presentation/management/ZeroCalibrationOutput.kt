package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ZeroCalibrationOutput(
    uartString: String,
    onZeroCalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "ZERAR CALIBRAÇÃO", modifier = modifier) {
        Text(
            text = "Mensagem enviada com adjust = 1000:",
            fontSize = 12.sp,
            color = ManagementColors.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        UartPreviewBox(uartString)
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onZeroCalibration,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB71C1C))
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("ZERAR CALIBRAÇÃO", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
