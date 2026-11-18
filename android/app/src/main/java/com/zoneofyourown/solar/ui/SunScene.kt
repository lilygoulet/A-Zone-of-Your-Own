package com.zoneofyourown.solar.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoneofyourown.solar.core.*
import java.time.Instant
import java.util.Locale
import kotlin.math.*

private data class SkyColors(val top: Color, val bottom: Color, val hill: Color, val foreground: Color)
private fun skyColors(theme: VisualTheme, elevation: Double): SkyColors {
    val day = when (theme) {
        VisualTheme.CLASSIC -> SkyColors(Color(0xFF467D9B), Color(0xFFB6DADE), Color(0xFF5F8B8B), Color(0xFF335B69))
        VisualTheme.STORYBOOK -> SkyColors(Color(0xFF7FA9B1), Color(0xFFF2DFC0), Color(0xFF859C78), Color(0xFF4E735C))
        VisualTheme.PIXEL -> SkyColors(Color(0xFF686AB3), Color(0xFFD7B8E8), Color(0xFF8176B4), Color(0xFF514478))
    }
    val night = SkyColors(Color(0xFF101C35), Color(0xFF394960), Color(0xFF2E4050), Color(0xFF192F3D))
    val dusk = SkyColors(Color(0xFF646A93), Color(0xFFF2BB99), day.hill, day.foreground)
    fun blend(a: SkyColors, b: SkyColors, t: Float) = SkyColors(lerp(a.top,b.top,t),lerp(a.bottom,b.bottom,t),lerp(a.hill,b.hill,t),lerp(a.foreground,b.foreground,t))
    return if (elevation < 0) blend(night, dusk, ((elevation + 12) / 12).toFloat().coerceIn(0f,1f))
        else blend(dusk, day, (elevation / 12).toFloat().coerceIn(0f,1f))
}

@Composable
fun SunScene(day: SunDay, instant: Instant, coordinates: Coordinates, reducedMotion: Boolean,
             modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val theme = LocalVisualTheme.current
    val sun = SunCalculator.position(instant, coordinates)
    val colors = skyColors(theme, sun.elevation)
    val top by animateColorAsState(colors.top, tween(if (reducedMotion) 0 else 350), label = "Sky")
    val bottom by animateColorAsState(colors.bottom, tween(if (reducedMotion) 0 else 350), label = "Horizon")
    val description = if (sun.aboveHorizon) "Sun elevation ${sun.elevation.roundToInt()} degrees. ${direction(sun.azimuth)}."
        else "Sun below the horizon."
    Box(modifier.fillMaxWidth().height(if (theme == VisualTheme.PIXEL) 208.dp else 190.dp)
        .clip(if (theme == VisualTheme.PIXEL) PixelPanelShape else MaterialTheme.shapes.large)
        .then(if (theme == VisualTheme.PIXEL) Modifier.border(2.dp, Color(0xFF40345F), PixelPanelShape) else Modifier)
        .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = "Explore the day", onClick = onClick) else Modifier)
        .semantics { contentDescription = "Estimated Sun path. $description" }.testTag("sun-scene")) {
        if (theme == VisualTheme.STORYBOOK) StoryLandscape(instant, coordinates, reducedMotion, Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            if (theme == VisualTheme.STORYBOOK) return@Canvas
            if (theme == VisualTheme.PIXEL) {
                pixelSunScene(day, instant, coordinates)
                return@Canvas
            }
            drawRect(Brush.verticalGradient(listOf(top, bottom)))
            if (sun.elevation < -2) {
                val alpha = ((-sun.elevation - 2) / 12).toFloat().coerceIn(0f,.75f)
                for ((x,y) in listOf(.09f to .22f,.23f to .13f,.41f to .3f,.62f to .12f,.81f to .27f,.91f to .14f,.72f to .38f)) {
                    drawCircle(Color.White.copy(alpha), 1.2.dp.toPx(), Offset(x*size.width,y*size.height))
                }
            }
            val horizon = size.height * .74f
            val inset = 22.dp.toPx()
            fun point(fraction: Float, elevation: Double) = Offset(inset + fraction*(size.width-2*inset),
                (horizon - elevation.toFloat()/90f*size.height*.56f).coerceIn(size.height*.12f, size.height*.91f))
            val path = Path()
            day.samples.forEachIndexed { i, sample ->
                val p = point(day.fraction(sample.instant),sample.elevation)
                if (i == 0) path.moveTo(p.x,p.y) else path.lineTo(p.x,p.y)
            }
            drawPath(path, Color.White.copy(alpha=.58f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(),5.dp.toPx()))))
            drawLine(Color.White.copy(alpha=.35f), Offset(inset,horizon), Offset(size.width-inset,horizon),1.dp.toPx())
            for (event in listOfNotNull(day.sunrise, day.sunset)) drawCircle(Color.White.copy(alpha=.9f), 2.5.dp.toPx(), point(day.fraction(event),SunCalculator.RISE_ELEVATION))
            day.noon?.let { noon ->
                val p = point(day.fraction(noon),SunCalculator.position(noon,coordinates).elevation)
                drawCircle(Color.White.copy(alpha=.7f),2.dp.toPx(),p)
            }
            landscape(theme, colors.hill, colors.foreground)
            if (sun.aboveHorizon) sunDrawing(theme,point(day.fraction(instant),sun.elevation),16.dp.toPx())
            else {
                val p = point(day.fraction(instant), -12.0)
                drawCircle(Color.White.copy(alpha=.7f), 3.dp.toPx(),p)
            }
        }
        Row(Modifier.fillMaxWidth().align(Alignment.TopStart).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            SceneLabel(when { sun.elevation >= 0 -> "${sun.elevation.roundToInt()}° above horizon"; sun.aboveHorizon -> "Sun at horizon"; else -> "Sun below horizon" })
            if (onClick != null) SceneLabel("Explore day ↗")
        }
        Row(Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(horizontal=14.dp,vertical=8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (theme == VisualTheme.STORYBOOK) "" else clockText(day.start,day.zone,false), style=MaterialTheme.typography.labelSmall,color=Color.White)
            Text(if (theme == VisualTheme.STORYBOOK) "Illustrated sky" else "Sun path", style=MaterialTheme.typography.labelSmall,color=Color.White)
            Text(if (theme == VisualTheme.STORYBOOK) "" else "24:00", style=MaterialTheme.typography.labelSmall,color=Color.White)
        }
    }
}

@Composable private fun SceneLabel(text: String) {
    Text(text, color=Color.White, style=MaterialTheme.typography.labelSmall,
        modifier=Modifier.clip(MaterialTheme.shapes.small).background(Color(0xFF152B3B).copy(alpha=.8f)).padding(horizontal=8.dp,vertical=5.dp))
}

private fun DrawScope.landscape(theme: VisualTheme, back: Color, front: Color) {
    val w=size.width; val h=size.height
    run {
        drawPath(Path().apply { moveTo(0f,h); lineTo(0f,h*.88f); cubicTo(w*.2f,h*.73f,w*.3f,h*.96f,w*.5f,h*.86f); cubicTo(w*.74f,h*.72f,w*.86f,h*.84f,w,h*.81f); lineTo(w,h);close() },back)
        drawPath(Path().apply { moveTo(0f,h); lineTo(0f,h*.93f); cubicTo(w*.25f,h*.84f,w*.62f,h*1.02f,w,h*.89f); lineTo(w,h);close() },front)
        if(theme==VisualTheme.STORYBOOK) {
            for (x in listOf(.08f,.85f,.9f)) {
                drawLine(front,Offset(w*x,h*.82f),Offset(w*x,h*.94f),2.dp.toPx())
                drawOval(front,Offset(w*x-5.dp.toPx(),h*.78f),Size(10.dp.toPx(),19.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.sunDrawing(theme: VisualTheme, center: Offset, radius: Float) {
    val yellow=Color(0xFFFFE6A0)
    run {
        drawCircle(yellow.copy(alpha=.14f),radius*1.75f,center)
        drawCircle(yellow.copy(alpha=.16f),radius*1.35f,center)
        drawCircle(yellow,radius,center)
        if(theme==VisualTheme.STORYBOOK) {
            val ink=Color(0xFF775133)
            for(dx in listOf(-.3f,.3f)) drawCircle(ink,radius*.07f,center+Offset(radius*dx,-radius*.05f))
            drawArc(ink,0f,180f,false,center+Offset(-radius*.24f,radius*.04f),Size(radius*.48f,radius*.3f),style=androidx.compose.ui.graphics.drawscope.Stroke(radius*.05f))
            for(dx in listOf(-.5f,.5f)) drawCircle(Color(0xFFEEB08B),radius*.12f,center+Offset(radius*dx,radius*.17f))
        }
    }
}

fun direction(degrees: Double): String = listOf("N","NE","E","SE","S","SW","W","NW")[(degrees/45).roundToInt()%8]
fun daylightText(day: SunDay): String = "${day.daylight.toMinutes()/60}h ${day.daylight.toMinutes()%60}m"

@Composable
fun SunEvents(day: SunDay) {
    when(day.state) {
        DaylightState.ALL_DAY -> Text("Sun stays above the horizon on this date.", style=MaterialTheme.typography.bodyMedium)
        DaylightState.ALL_NIGHT -> Text("Sun stays below the horizon on this date.", style=MaterialTheme.typography.bodyMedium)
        else -> Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            for((label,event) in listOf("Sunrise" to day.sunrise,"Solar noon" to day.noon,"Sunset" to day.sunset)) {
                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                    Text(label,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(event?.let { clockText(it,day.zone,false) } ?: "—",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun ThemeChoices(selected: VisualTheme, onSelect: (VisualTheme)->Unit) {
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
        SectionLabel("Visual theme")
        Row(Modifier.fillMaxWidth().selectableGroup(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            for(theme in VisualTheme.entries) {
                val chosen=theme==selected
                val colors=skyColors(theme,25.0)
                val shape = if (theme == VisualTheme.PIXEL) PixelPanelShape else MaterialTheme.shapes.medium
                Column(Modifier.weight(1f).clip(shape)
                    .border(if(chosen) 2.dp else 1.dp,if(chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,shape)
                    .selectable(chosen,role=Role.RadioButton,onClick={onSelect(theme)}).testTag("theme-${theme.name}")) {
                    Canvas(Modifier.fillMaxWidth().height(60.dp)) {
                        if (theme == VisualTheme.PIXEL) { pixelThumbnail(); return@Canvas }
                        drawRect(Brush.verticalGradient(listOf(colors.top,colors.bottom)))
                        landscape(theme,colors.hill,colors.foreground)
                        sunDrawing(theme,Offset(size.width*.65f,size.height*.4f),10.dp.toPx())
                    }
                    Text(theme.label,Modifier.padding(horizontal=8.dp,vertical=10.dp),style=MaterialTheme.typography.labelMedium,
                        color=if(chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}
