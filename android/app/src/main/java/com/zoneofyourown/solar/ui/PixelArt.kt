package com.zoneofyourown.solar.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.*
import com.zoneofyourown.solar.core.*
import java.time.Instant
import kotlin.math.*

/** Original grid-drawn artwork. Whole physical pixels keep edges sharp at any density. */
internal object PixelPanelShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val s = min(with(density) { 3.dp.toPx() }.roundToInt().toFloat(), size.minDimension / 6)
        val w = size.width; val h = size.height
        return Outline.Generic(Path().apply {
            moveTo(2*s, 0f); lineTo(w-2*s, 0f); lineTo(w-2*s, s); lineTo(w-s, s)
            lineTo(w-s, 2*s); lineTo(w, 2*s); lineTo(w, h-2*s); lineTo(w-s, h-2*s)
            lineTo(w-s, h-s); lineTo(w-2*s, h-s); lineTo(w-2*s, h); lineTo(2*s, h)
            lineTo(2*s, h-s); lineTo(s, h-s); lineTo(s, h-2*s); lineTo(0f, h-2*s)
            lineTo(0f, 2*s); lineTo(s, 2*s); lineTo(s, s); lineTo(2*s, s); close()
        })
    }
}

private val digits = mapOf(
    '0' to listOf("01110", "11011", "11011", "11011", "11011", "11011", "01110"),
    '1' to listOf("00110", "01110", "00110", "00110", "00110", "00110", "01111"),
    '2' to listOf("01110", "11011", "00011", "00110", "01100", "11000", "11111"),
    '3' to listOf("11110", "00011", "00011", "01110", "00011", "00011", "11110"),
    '4' to listOf("11011", "11011", "11011", "11111", "00011", "00011", "00011"),
    '5' to listOf("11111", "11000", "11000", "11110", "00011", "00011", "11110"),
    '6' to listOf("01110", "11000", "11000", "11110", "11011", "11011", "01110"),
    '7' to listOf("11111", "00011", "00110", "00110", "01100", "01100", "01100"),
    '8' to listOf("01110", "11011", "11011", "01110", "11011", "11011", "01110"),
    '9' to listOf("01110", "11011", "11011", "01111", "00011", "00011", "01110"),
    ':' to listOf("00", "11", "11", "00", "11", "11", "00"),
)

@Composable
internal fun PixelClock(value: String, maximumSp: Float, modifier: Modifier, color: Color) {
    val density = LocalDensity.current
    val columns = value.sumOf { if (it == ':') 3 else 6 } - 1
    BoxWithConstraints(modifier.fillMaxWidth().semantics(mergeDescendants = true) { text = AnnotatedString(value) }) {
        val cell = floor(min(with(density) { maxWidth.toPx() } / columns, with(density) { maximumSp.sp.toPx() } / 7)).coerceAtLeast(1f)
        Canvas(Modifier.fillMaxWidth().height(with(density) { (cell * 9).toDp() })) {
            var x = 0
            value.forEach { char ->
                digits[char]?.forEachIndexed { y, row ->
                    row.forEachIndexed { dx, bit ->
                        if (bit == '1') drawRect(color, Offset((x + dx) * cell, (y + 1) * cell), Size(cell, cell))
                    }
                }
                x += if (char == ':') 3 else 6
            }
        }
    }
}

private class PixelGrid(val scope: DrawScope, small: Boolean) {
    val unit = floor(with(scope) { (if (small) 2.dp else 4.dp).toPx() }).coerceAtLeast(1f)
    val columns = ceil(scope.size.width / unit).toInt()
    val rows = ceil(scope.size.height / unit).toInt()
    fun block(x: Int, y: Int, w: Int, h: Int, color: Color) = with(scope) {
        drawRect(color, Offset(x*unit, y*unit), Size(w*unit, h*unit))
    }
    fun sprite(x: Int, y: Int, cells: List<String>, palette: Map<Char, Color>) {
        cells.forEachIndexed { dy, row -> row.forEachIndexed { dx, key -> palette[key]?.let { block(x+dx,y+dy,1,1,it) } } }
    }
}

private data class PixelPalette(val sky: List<Color>, val ridge: Color, val ridgeLight: Color, val ground: Color, val grass: Color, val cloud: Color)
private fun pixelPalette(elevation: Double): PixelPalette = when {
    elevation < -6 -> PixelPalette(listOf(0xFF17152F,0xFF252348,0xFF39335E,0xFF514268).map(::Color), Color(0xFF514A76),Color(0xFF6F608D),Color(0xFF25223E),Color(0xFF686689),Color(0xFF8C82AC))
    elevation < 10 -> PixelPalette(listOf(0xFF493B73,0xFF75548E,0xFFB177A0,0xFFE7A68D).map(::Color), Color(0xFF71658C),Color(0xFFAA8BA9),Color(0xFF3C3655),Color(0xFF9A879E),Color(0xFFF3CAB7))
    else -> PixelPalette(listOf(0xFF504B93,0xFF6B65A9,0xFF9684C1,0xFFC4A4D6).map(::Color), Color(0xFF7566A1),Color(0xFFAC9AC9),Color(0xFF39355B),Color(0xFF8FB6A0),Color(0xFFF7E9DC))
}

private fun PixelGrid.scenery(elevation: Double) {
    val p = pixelPalette(elevation)
    p.sky.forEachIndexed { band, color ->
        val top = band * rows / 4
        block(0,top,columns,ceil(rows/4f).toInt(),color)
        if (band > 0) for (x in 0 until columns step 2) block(x,top-1,1,1,color)
    }
    if (elevation < -2) {
        for ((index, point) in listOf(.10f to .27f,.24f to .4f,.41f to .22f,.64f to .31f,.84f to .43f,.92f to .24f,.55f to .52f).withIndex()) {
            val x=(columns*point.first).roundToInt(); val y=(rows*point.second).roundToInt()
            val light=if(index%2==0) Color(0xFFFFE3AC) else Color(0xFFC3BBF3)
            block(x,y,1,1,light)
            if(index%3==0) { block(x-1,y,3,1,light); block(x,y-1,1,3,light) }
        }
    } else {
        val cloud=listOf("....11111...", "..11111111..", ".1111111111.", "222222222222")
        for ((x,y) in listOf(.12f to .29f,.71f to .38f)) sprite((columns*x).toInt(),(rows*y).toInt(),cloud,mapOf('1' to p.cloud, '2' to p.ridgeLight))
    }
    val ridge=(rows*.82f).toInt()
    val heights=listOf(2,3,3,5,5,4,3,2,2,3,4,5,4,4,2,3)
    for(x in 0 until columns step 3) {
        val top=ridge-heights[(x/3)%heights.size]
        block(x,top,3,rows-top,p.ridge)
        block(x,top,3,1,p.ridgeLight)
    }
    val floor=(rows*.88f).toInt()
    block(0,floor,columns,rows-floor,p.ground)
    block(0,floor,columns,1,p.grass)
    for (x in 1 until columns step 5) {
        block(x,floor+1,2,1,p.ridge)
        if(x%3==0) block(x+2,floor+3,1,1,p.ridgeLight)
    }
    val tree=listOf("...1...", "..111..", ".11111.", "..111..", ".11111.", "1111111", "...2...", "...2...")
    for(x in listOf(2,columns-9)) sprite(x,floor-7,tree,mapOf('1' to p.ground,'2' to p.ridgeLight))
}

private fun PixelGrid.sun(x: Int, y: Int) {
    val sprite=listOf("..11111..", ".1222221.", "123332221", "123322221", "122222221", "122222221", "122222221", ".1222221.", "..11111..")
    sprite(x-4,y-4,sprite,mapOf('1' to Color(0xFFE8A55F),'2' to Color(0xFFFFD77B),'3' to Color(0xFFFFF0C2)))
    val ray=Color(0xFFFFD77B)
    block(x-1,y-7,2,2,ray);block(x-1,y+6,2,2,ray)
    block(x-7,y-1,2,2,ray);block(x+6,y-1,2,2,ray)
}

internal fun DrawScope.pixelThumbnail() {
    PixelGrid(this,true).apply { scenery(25.0); sun((columns*.62f).roundToInt(),(rows*.33f).roundToInt()) }
}

internal fun DrawScope.pixelSunScene(day: SunDay, instant: Instant, coordinates: Coordinates) {
    val position=SunCalculator.position(instant,coordinates)
    val grid=PixelGrid(this,false)
    with(grid) {
        scenery(position.elevation)
        val horizon=(rows*.71f).roundToInt()
        fun point(at: Instant, elevation: Double): Pair<Int,Int> =
            (5+day.fraction(at)*(columns-11)).roundToInt() to (horizon-elevation/90*rows*.52).roundToInt().coerceIn(8,rows-6)
        val path=day.samples.filter { it.elevation >= -8 }.map { point(it.instant,it.elevation) }.distinct()
        path.forEachIndexed { i, (x,y) -> if(i%2==0) block(x,y,1,1,Color(0xFFDBCEEE)) }
        for(x in 5 until columns-5 step 2) block(x,horizon,1,1,Color(0xFFAA9FBF))
        for(event in listOfNotNull(day.sunrise,day.noon,day.sunset)) {
            val (x,y)=point(event,SunCalculator.position(event,coordinates).elevation)
            block(x,y,1,2,Color(0xFFFFE3AC))
        }
        val (x,y)=point(instant,position.elevation)
        if(position.aboveHorizon) sun(x,y) else {
            // Square position marker, not a moon: the Sun is below the horizon.
            val markerY = min(horizon + 3, rows - 7)
            block(x-1,markerY-1,3,3,Color(0xFFC3BBF3));block(x,markerY,1,1,Color(0xFF29243F))
        }
        block(0,rows-5,columns,5,Color(0xFF242039))
    }
}
