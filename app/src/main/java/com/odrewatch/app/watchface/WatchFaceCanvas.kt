package com.odrewatch.app.watchface

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.odrewatch.app.model.CustomClockStyle
import com.odrewatch.app.model.CustomWatchFaceConfig
import com.odrewatch.app.model.HealthTelemetry
import com.odrewatch.app.model.WatchFacePreset
import com.odrewatch.app.model.WatchFaceStyleType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun WatchFacePreviewFrame(
    preset: WatchFacePreset,
    telemetry: HealthTelemetry,
    modifier: Modifier = Modifier,
    animateTime: Boolean = true
) {
    var tickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(animateTime) {
        if (animateTime) {
            while (true) {
                tickMs = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF030508))
            .border(3.dp, Color(0xFF283248), RoundedCornerShape(28.dp))
            .padding(6.dp)
            .clip(RoundedCornerShape(22.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPresetWatchFace(preset, telemetry, tickMs)
        }
    }
}

@Composable
fun CustomWatchFacePreviewFrame(
    config: CustomWatchFaceConfig,
    backgroundBitmap: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    var tickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            tickMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(32.dp))
            .background(Color(0xFF04060A))
            .border(4.dp, Color(0xFF2D3954), RoundedCornerShape(32.dp))
            .padding(7.dp)
            .clip(RoundedCornerShape(25.dp))
    ) {
        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap,
                contentDescription = "Custom Background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.28f))
            )
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (backgroundBitmap == null) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF162038), Color(0xFF050811)),
                        center = center,
                        radius = size.maxDimension * 0.7f
                    )
                )
            }
            drawCustomOverlay(config, tickMs)
        }
    }
}

private fun DrawScope.drawPresetWatchFace(
    preset: WatchFacePreset,
    telemetry: HealthTelemetry,
    timeMs: Long
) {
    val bg = Color(preset.backgroundHex)
    val primary = Color(preset.primaryHex)
    val secondary = Color(preset.secondaryHex)
    drawRect(color = bg)

    val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val hour12 = cal.get(Calendar.HOUR)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)
    val timeText = String.format(Locale.getDefault(), "%02d:%02d", hour24, minute)
    val secText = String.format(Locale.getDefault(), "%02d", second)
    val dateText = SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(cal.time).uppercase()

    val r = min(size.width, size.height) * 0.44f

    when (preset.styleType) {
        WatchFaceStyleType.GALAXY_ULTRA_ORBIT -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primary.copy(alpha = 0.16f), Color.Transparent),
                    center = center,
                    radius = r * 1.15f
                ),
                radius = r * 1.15f
            )
            // Outer ticks
            drawTickRing(center, r, 60, primary.copy(alpha = 0.25f), primary.copy(alpha = 0.75f))
            // Step arc (left) & Battery arc (right)
            val stepSweep = ((telemetry.steps.toFloat() / telemetry.stepsGoal.coerceAtLeast(1)) * 120f).coerceIn(8f, 120f)
            drawArc(
                color = secondary.copy(alpha = 0.2f),
                startAngle = 120f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.86f, center.y - r * 0.86f),
                size = Size(r * 1.72f, r * 1.72f),
                style = Stroke(width = size.minDimension * 0.032f, cap = StrokeCap.Round)
            )
            drawArc(
                color = secondary,
                startAngle = 120f,
                sweepAngle = stepSweep,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.86f, center.y - r * 0.86f),
                size = Size(r * 1.72f, r * 1.72f),
                style = Stroke(width = size.minDimension * 0.032f, cap = StrokeCap.Round)
            )
            val batSweep = ((telemetry.batteryPercent / 100f) * 120f).coerceIn(8f, 120f)
            drawArc(
                color = primary.copy(alpha = 0.2f),
                startAngle = -60f,
                sweepAngle = 120f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.86f, center.y - r * 0.86f),
                size = Size(r * 1.72f, r * 1.72f),
                style = Stroke(width = size.minDimension * 0.032f, cap = StrokeCap.Round)
            )
            drawArc(
                color = primary,
                startAngle = -60f,
                sweepAngle = batSweep,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.86f, center.y - r * 0.86f),
                size = Size(r * 1.72f, r * 1.72f),
                style = Stroke(width = size.minDimension * 0.032f, cap = StrokeCap.Round)
            )
            drawCenteredText(timeText, center.x, center.y - r * 0.04f, size.minDimension * 0.21f, Color.White, bold = true)
            drawCenteredText(dateText, center.x, center.y - r * 0.34f, size.minDimension * 0.07f, primary)
            drawCenteredText("${telemetry.steps} STP  •  ${telemetry.heartRateBpm} BPM", center.x, center.y + r * 0.32f, size.minDimension * 0.062f, secondary)
        }

        WatchFaceStyleType.GALAXY_CHRONOS_PRO,
        WatchFaceStyleType.CLASSIC_BAUHAUS_DIAL,
        WatchFaceStyleType.OBSIDIAN_MINIMAL -> {
            val isMinimal = preset.styleType == WatchFaceStyleType.OBSIDIAN_MINIMAL
            drawCircle(
                color = primary.copy(alpha = if (isMinimal) 0.12f else 0.28f),
                radius = r,
                style = Stroke(width = if (isMinimal) 2f else 4f)
            )
            drawTickRing(
                center = center,
                radius = r * 0.94f,
                count = if (isMinimal) 12 else 60,
                minorColor = secondary.copy(alpha = 0.3f),
                majorColor = primary
            )
            if (!isMinimal) {
                drawCenteredText(dateText, center.x, center.y + r * 0.42f, size.minDimension * 0.065f, secondary)
            } else {
                drawCenteredText(dateText, center.x, center.y + r * 0.38f, size.minDimension * 0.062f, secondary)
            }
            drawAnalogHands(
                center = center,
                radius = r * 0.82f,
                hour12 = hour12,
                minute = minute,
                second = second,
                hourColor = Color.White,
                minuteColor = secondary,
                secondColor = primary
            )
        }

        WatchFaceStyleType.NEON_MATRIX_CYBER,
        WatchFaceStyleType.QUANTUM_RADAR -> {
            // Subtle cyber grid / radar rings
            for (i in 1..3) {
                drawCircle(
                    color = primary.copy(alpha = 0.16f),
                    radius = r * (i / 3f),
                    style = Stroke(width = 2f)
                )
            }
            if (preset.styleType == WatchFaceStyleType.QUANTUM_RADAR) {
                val sweepDeg = (second * 6f) - 90f
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, primary.copy(alpha = 0.45f))),
                    startAngle = sweepDeg - 50f,
                    sweepAngle = 50f,
                    useCenter = true,
                    topLeft = Offset(center.x - r, center.y - r),
                    size = Size(r * 2f, r * 2f)
                )
            }
            drawCenteredText(timeText, center.x, center.y - r * 0.02f, size.minDimension * 0.22f, primary, bold = true)
            drawCenteredText(":$secText", center.x, center.y + r * 0.26f, size.minDimension * 0.09f, secondary, bold = true)
            drawCenteredText(dateText, center.x, center.y - r * 0.40f, size.minDimension * 0.065f, Color.White.copy(alpha = 0.8f))
        }

        WatchFaceStyleType.PULSE_DIGITAL_GRID,
        WatchFaceStyleType.HORIZON_DUAL_TIME -> {
            val hStr = String.format(Locale.getDefault(), "%02d", hour24)
            val mStr = String.format(Locale.getDefault(), "%02d", minute)
            drawRect(
                color = primary.copy(alpha = 0.08f),
                topLeft = Offset(size.width * 0.1f, size.height * 0.14f),
                size = Size(size.width * 0.8f, size.height * 0.72f)
            )
            drawCenteredText(hStr, center.x, center.y - r * 0.16f, size.minDimension * 0.28f, Color.White, bold = true)
            drawCenteredText(mStr, center.x, center.y + r * 0.34f, size.minDimension * 0.28f, primary, bold = true)
            drawCenteredText(dateText, center.x, size.height * 0.18f, size.minDimension * 0.062f, secondary)
            drawCenteredText("BAT ${telemetry.batteryPercent}%", center.x, size.height * 0.86f, size.minDimension * 0.058f, secondary)
        }

        WatchFaceStyleType.AERO_CHRONO_SPORT,
        WatchFaceStyleType.TRAIL_PRO_TELEMETRY -> {
            drawArc(
                color = primary.copy(alpha = 0.22f),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.92f, center.y - r * 0.92f),
                size = Size(r * 1.84f, r * 1.84f),
                style = Stroke(width = size.minDimension * 0.045f, cap = StrokeCap.Round)
            )
            val progressSweep = ((telemetry.steps.toFloat() / telemetry.stepsGoal.coerceAtLeast(1)) * 260f).coerceIn(14f, 260f)
            drawArc(
                color = primary,
                startAngle = 140f,
                sweepAngle = progressSweep,
                useCenter = false,
                topLeft = Offset(center.x - r * 0.92f, center.y - r * 0.92f),
                size = Size(r * 1.84f, r * 1.84f),
                style = Stroke(width = size.minDimension * 0.045f, cap = StrokeCap.Round)
            )
            drawCenteredText(timeText, center.x, center.y - r * 0.05f, size.minDimension * 0.21f, Color.White, bold = true)
            drawCenteredText(dateText, center.x, center.y - r * 0.38f, size.minDimension * 0.06f, secondary)
            drawCenteredText("${telemetry.caloriesKcal} KCAL  •  ${telemetry.heartRateBpm} BPM", center.x, center.y + r * 0.32f, size.minDimension * 0.058f, primary)
        }
    }
}

private fun DrawScope.drawCustomOverlay(
    config: CustomWatchFaceConfig,
    timeMs: Long
) {
    val accent = Color(config.accentColorArgb)
    val cal = Calendar.getInstance().apply { timeInMillis = timeMs }
    val anchor = Offset(
        x = (size.width * config.offsetXFraction).coerceIn(size.width * 0.18f, size.width * 0.82f),
        y = (size.height * config.offsetYFraction).coerceIn(size.height * 0.18f, size.height * 0.82f)
    )
    val timeText = SimpleDateFormat(
        if (config.showSeconds) "HH:mm:ss" else "HH:mm",
        Locale.getDefault()
    ).format(cal.time)
    val dateText = SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(cal.time).uppercase()

    when (config.clockStyle) {
        CustomClockStyle.DIGITAL_BOLD -> {
            drawCenteredText(timeText, anchor.x, anchor.y, size.minDimension * 0.17f, Color.White, bold = true, shadow = true)
            if (config.showDate) {
                drawCenteredText(dateText, anchor.x, anchor.y + size.minDimension * 0.11f, size.minDimension * 0.062f, accent, bold = true, shadow = true)
            }
        }
        CustomClockStyle.DIGITAL_NEON -> {
            drawCenteredText(timeText, anchor.x, anchor.y, size.minDimension * 0.165f, accent, bold = true, shadow = true)
            if (config.showDate) {
                drawCenteredText(dateText, anchor.x, anchor.y + size.minDimension * 0.11f, size.minDimension * 0.06f, Color.White, shadow = true)
            }
        }
        CustomClockStyle.ANALOG_CLASSIC,
        CustomClockStyle.ANALOG_MINIMAL -> {
            val dialR = size.minDimension * 0.27f
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = dialR,
                center = anchor
            )
            drawCircle(
                color = accent,
                radius = dialR,
                center = anchor,
                style = Stroke(width = if (config.clockStyle == CustomClockStyle.ANALOG_CLASSIC) 4f else 2f)
            )
            drawAnalogHands(
                center = anchor,
                radius = dialR * 0.86f,
                hour12 = cal.get(Calendar.HOUR),
                minute = cal.get(Calendar.MINUTE),
                second = cal.get(Calendar.SECOND),
                hourColor = Color.White,
                minuteColor = Color.White.copy(alpha = 0.9f),
                secondColor = accent
            )
            if (config.showDate) {
                drawCenteredText(dateText, anchor.x, anchor.y + dialR + size.minDimension * 0.08f, size.minDimension * 0.055f, accent, shadow = true)
            }
        }
    }
}

private fun DrawScope.drawTickRing(
    center: Offset,
    radius: Float,
    count: Int,
    minorColor: Color,
    majorColor: Color
) {
    for (i in 0 until count) {
        val angleRad = ((i * (360f / count)) - 90f) * (PI / 180.0)
        val isMajor = if (count == 12) true else i % 5 == 0
        val inner = radius * if (isMajor) 0.86f else 0.92f
        val start = Offset(
            center.x + (cos(angleRad) * inner).toFloat(),
            center.y + (sin(angleRad) * inner).toFloat()
        )
        val end = Offset(
            center.x + (cos(angleRad) * radius).toFloat(),
            center.y + (sin(angleRad) * radius).toFloat()
        )
        drawLine(
            color = if (isMajor) majorColor else minorColor,
            start = start,
            end = end,
            strokeWidth = if (isMajor) 3.5f else 1.5f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawAnalogHands(
    center: Offset,
    radius: Float,
    hour12: Int,
    minute: Int,
    second: Int,
    hourColor: Color,
    minuteColor: Color,
    secondColor: Color
) {
    val hourAngle = ((hour12 % 12) * 30f + minute * 0.5f - 90f) * (PI / 180.0)
    val minAngle = (minute * 6f - 90f) * (PI / 180.0)
    val secAngle = (second * 6f - 90f) * (PI / 180.0)

    drawLine(
        color = hourColor,
        start = center,
        end = Offset(
            center.x + (cos(hourAngle) * radius * 0.56f).toFloat(),
            center.y + (sin(hourAngle) * radius * 0.56f).toFloat()
        ),
        strokeWidth = 6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = minuteColor,
        start = center,
        end = Offset(
            center.x + (cos(minAngle) * radius * 0.82f).toFloat(),
            center.y + (sin(minAngle) * radius * 0.82f).toFloat()
        ),
        strokeWidth = 4f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = secondColor,
        start = center,
        end = Offset(
            center.x + (cos(secAngle) * radius * 0.92f).toFloat(),
            center.y + (sin(secAngle) * radius * 0.92f).toFloat()
        ),
        strokeWidth = 2f,
        cap = StrokeCap.Round
    )
    drawCircle(color = secondColor, radius = 5f, center = center)
}

private fun DrawScope.drawCenteredText(
    text: String,
    x: Float,
    y: Float,
    textSizePx: Float,
    color: Color,
    bold: Boolean = false,
    shadow: Boolean = false
) {
    drawContext.canvas.nativeCanvas.apply {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color.toArgb()
            this.textSize = textSizePx
            textAlign = Paint.Align.CENTER
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            if (shadow) {
                setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
            }
        }
        val baseline = y - ((paint.descent() + paint.ascent()) / 2f)
        drawText(text, x, baseline, paint)
    }
}
