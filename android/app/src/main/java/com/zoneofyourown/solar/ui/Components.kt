package com.zoneofyourown.solar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SunIcon(modifier: Modifier = Modifier.size(24.dp), color: Color = MaterialTheme.colorScheme.secondary) {
    Canvas(modifier) {
        val radius = size.minDimension / 5
        drawCircle(color, radius)
        repeat(8) { index ->
            val angle = index * PI / 4
            val a = radius * 1.5f; val b = radius * 2.15f
            drawLine(color, center + Offset(cos(angle).toFloat() * a, sin(angle).toFloat() * a),
                center + Offset(cos(angle).toFloat() * b, sin(angle).toFloat() * b), strokeWidth = size.minDimension / 18)
        }
    }
}

@Composable
fun PreferenceIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        for ((y, x) in listOf(size.height * .3f to size.width * .35f, size.height * .7f to size.width * .65f)) {
            drawLine(color, Offset(size.width * .12f, y), Offset(size.width * .88f, y), strokeWidth = 2.dp.toPx())
            drawCircle(color, size.width * .12f, Offset(x, y))
        }
    }
}

@Composable
fun SwitchRow(title: String, subtitle: String? = null, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().testTag(tag).toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (!subtitle.isNullOrBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked, onCheckedChange = null)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun SectionLabel(text: String) = Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun ChoiceRow(title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.Medium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", Modifier.padding(start = 12.dp), fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
