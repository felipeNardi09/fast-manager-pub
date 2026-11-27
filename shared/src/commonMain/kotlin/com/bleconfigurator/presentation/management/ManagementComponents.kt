package com.bleconfigurator.presentation.management

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ManagementColors.cardBackground,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = ManagementColors.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            content()
        }
    }
}

@Composable
internal fun ConfigRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailingContent: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ManagementColors.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = ManagementColors.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        trailingContent()
    }
}

@Composable
internal fun NumberInput(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    minValue: Int = 0,
    maxValue: Int = Int.MAX_VALUE,
    decimalPlaces: Int = 0
) {
    val divisor = remember(decimalPlaces) {
        var d = 1
        repeat(decimalPlaces) { d *= 10 }
        d
    }

    fun format(v: Int): String {
        if (decimalPlaces == 0) return v.toString()
        val intPart = v / divisor
        val fracPart = (v % divisor).toString().padStart(decimalPlaces, '0')
        return "$intPart.$fracPart"
    }

    fun parse(text: String): Int? {
        if (text.isBlank()) return null
        return if (decimalPlaces == 0) {
            text.toIntOrNull()
        } else {
            text.replace(',', '.').toDoubleOrNull()?.let { (it * divisor).toInt() }
        }
    }

    var localText by remember { mutableStateOf(format(value)) }

    LaunchedEffect(value) {
        if (parse(localText) != value) {
            localText = format(value)
        }
    }

    BasicTextField(
        value = localText,
        onValueChange = { newText ->
            val filtered = if (decimalPlaces == 0) {
                newText.filter { it.isDigit() }
            } else {
                val normalized = newText.replace(',', '.').filter { it.isDigit() || it == '.' }
                val firstDot = normalized.indexOf('.')
                if (firstDot < 0) {
                    normalized
                } else {
                    normalized.substring(0, firstDot + 1) +
                        normalized.substring(firstDot + 1).replace(".", "")
                }
            }
            localText = filtered
            val parsed = parse(filtered)
            if (parsed != null) {
                val coerced = parsed.coerceIn(minValue, maxValue)
                if (coerced != value) onValueChange(coerced)
            }
        },
        singleLine = true,
        textStyle = TextStyle(
            color = ManagementColors.onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(ManagementColors.primary),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimalPlaces == 0) KeyboardType.Number else KeyboardType.Decimal
        ),
        modifier = modifier,
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(36.dp)
                    .border(1.dp, ManagementColors.outline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                innerTextField()
            }
        }
    )
}

/** Caixa monoespaçada com a mensagem UART que um botão vai enviar. */
@Composable
internal fun UartPreviewBox(uartString: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ManagementColors.innerBackground, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = uartString,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            color = Color(0xFF66BB6A),
            modifier = Modifier.weight(1f)
        )
    }
}
