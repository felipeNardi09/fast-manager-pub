package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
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
fun ConfigOutput(
    uartString: String,
    onSendConfig: () -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "SAÍDA EXEMPLO", modifier = modifier) {
        Text(
            text = "Mensagem que será enviada na UART:",
            fontSize = 12.sp,
            color = ManagementColors.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        UartPreviewBox(uartString)
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onSendConfig,
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
        ) {
            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("ENVIAR CONFIG", fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
