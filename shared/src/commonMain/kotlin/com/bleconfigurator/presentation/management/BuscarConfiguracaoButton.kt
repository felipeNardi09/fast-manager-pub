package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun BuscarConfiguracaoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "8. BUSCAR CONFIGURAÇÃO", modifier = modifier) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = ManagementColors.primary)
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "BUSCAR CONFIGURAÇÃO",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = ManagementColors.background
            )
        }
    }
}
