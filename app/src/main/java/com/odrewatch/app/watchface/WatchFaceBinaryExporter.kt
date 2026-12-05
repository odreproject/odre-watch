package com.odrewatch.app.watchface

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import com.odrewatch.app.ble.HexUtils
import com.odrewatch.app.model.CustomClockStyle
import com.odrewatch.app.model.CustomWatchFaceConfig
import com.odrewatch.app.model.HealthTelemetry
import com.odrewatch.app.model.WatchFacePreset
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders preset or custom watch faces into an Android Bitmap (240x280) and converts
 * them into a Jieli-compatible RGB565 binary payload for 0xAE01 transfer.
 */
object WatchFaceBinaryExporter {
    private const val TARGET_WIDTH = 240
    private const val TARGET_HEIGHT = 280

    fun exportPresetToBinary(preset: WatchFacePreset, telemetry: HealthTelemetry): ByteArray {
        val bmp = Bitmap.createBitmap(TARGET_WIDTH, TARGET_HEIGHT, Bitmap.Config.RGB_565)
        val canvas = Canvas(bmp)
        canvas.drawColor(preset.backgroundHex.toInt())

        val primaryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.primaryHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        canvas.drawCircle(TARGET_WIDTH / 2f, TARGET_HEIGHT / 2f, 96f, primaryPaint)

        val cal = Calendar.getInstance()
        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(cal.time)
        val dateText = SimpleDateFormat("EEE dd MMM", Locale.getDefault()).format(cal.time).uppercase()

        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(timeText, TARGET_WIDTH / 2f, TARGET_HEIGHT / 2f + 12f, timePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = preset.secondaryHex.toInt()
            textSize = 18f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(dateText, TARGET_WIDTH / 2f, TARGET_HEIGHT / 2f - 46f, subPaint)
        canvas.drawText("${telemetry.steps} STP", TARGET_WIDTH / 2f, TARGET_HEIGHT / 2f + 56f, subPaint)

        return encodeJieliWatchFaceBinary(bmp, preset.id).also { bmp.recycle() }
    }

    fun exportCustomToBinary(context: Context, config: CustomWatchFaceConfig): ByteArray {
        val bmp = Bitmap.createBitmap(TARGET_WIDTH, TARGET_HEIGHT, Bitmap.Config.RGB_565)
        val canvas = Canvas(bmp)

        val bgBitmap = config.backgroundUri?.let { loadScaledBitmap(context, Uri.parse(it)) }
        if (bgBitmap != null) {
            canvas.drawBitmap(
                bgBitmap,
                null,
                Rect(0, 0, TARGET_WIDTH, TARGET_HEIGHT),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            bgBitmap.recycle()
            canvas.drawColor(Color.argb(72, 0, 0, 0))
        } else {
            canvas.drawColor(Color.rgb(10, 14, 24))
        }

        val cx = (TARGET_WIDTH * config.offsetXFraction).coerceIn(44f, TARGET_WIDTH - 44f)
        val cy = (TARGET_HEIGHT * config.offsetYFraction).coerceIn(44f, TARGET_HEIGHT - 44f)
        val accentInt = config.accentColorArgb.toInt()
        val cal = Calendar.getInstance()
        val dateText = SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(cal.time).uppercase()

        when (config.clockStyle) {
            CustomClockStyle.DIGITAL_BOLD, CustomClockStyle.DIGITAL_NEON -> {
                val timeText = SimpleDateFormat(
                    if (config.showSeconds) "HH:mm:ss" else "HH:mm",
                    Locale.getDefault()
                ).format(cal.time)
                val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (config.clockStyle == CustomClockStyle.DIGITAL_NEON) accentInt else Color.WHITE
                    textSize = 40f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.DEFAULT_BOLD
                }
                canvas.drawText(timeText, cx, cy, timePaint)
                if (config.showDate) {
                    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = accentInt
                        textSize = 16f
                        textAlign = Paint.Align.CENTER
                    }
                    canvas.drawText(dateText, cx, cy + 28f, datePaint)
                }
            }
            CustomClockStyle.ANALOG_CLASSIC, CustomClockStyle.ANALOG_MINIMAL -> {
                val r = 56f
                val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentInt
                    style = Paint.Style.STROKE
                    strokeWidth = 3.5f
                }
                canvas.drawCircle(cx, cy, r, ringPaint)

                val h = cal.get(Calendar.HOUR)
                val m = cal.get(Calendar.MINUTE)
                val hAng = ((h % 12) * 30f + m * 0.5f - 90f) * (PI / 180.0)
                val mAng = (m * 6f - 90f) * (PI / 180.0)
                val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    strokeWidth = 4f
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(cx, cy, cx + (cos(hAng) * r * 0.55f).toFloat(), cy + (sin(hAng) * r * 0.55f).toFloat(), handPaint)
                handPaint.strokeWidth = 2.5f
                canvas.drawLine(cx, cy, cx + (cos(mAng) * r * 0.82f).toFloat(), cy + (sin(mAng) * r * 0.82f).toFloat(), handPaint)
            }
        }

        return encodeJieliWatchFaceBinary(bmp, "custom_wf").also { bmp.recycle() }
    }

    fun loadScaledBitmap(context: Context, uri: Uri): Bitmap? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }?.let { decoded ->
                Bitmap.createScaledBitmap(decoded, TARGET_WIDTH, TARGET_HEIGHT, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeJieliWatchFaceBinary(bitmap: Bitmap, tag: String): ByteArray {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        val rawRgb565 = ByteArray(pixels.size * 2)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (Color.red(c) ushr 3) and 0x1F
            val g = (Color.green(c) ushr 2) and 0x3F
            val b = (Color.blue(c) ushr 3) and 0x1F
            val rgb565 = (r shl 11) or (g shl 5) or b
            rawRgb565[i * 2] = (rgb565 and 0xFF).toByte()
            rawRgb565[i * 2 + 1] = ((rgb565 ushr 8) and 0xFF).toByte()
        }

        // Jieli Watch Face container header: Magic("JLWF") + width + height + payload size + CRC16
        val crc = HexUtils.crc16Ccitt(rawRgb565)
        val out = ByteArrayOutputStream(20 + rawRgb565.size)
        out.write("JLWF".toByteArray())
        out.write(bitmap.width and 0xFF)
        out.write((bitmap.width ushr 8) and 0xFF)
        out.write(bitmap.height and 0xFF)
        out.write((bitmap.height ushr 8) and 0xFF)
        out.write(rawRgb565.size and 0xFF)
        out.write((rawRgb565.size ushr 8) and 0xFF)
        out.write((rawRgb565.size ushr 16) and 0xFF)
        out.write((rawRgb565.size ushr 24) and 0xFF)
        out.write(crc and 0xFF)
        out.write((crc ushr 8) and 0xFF)
        out.write(tag.hashCode() and 0xFF)
        out.write(0x01)
        out.write(rawRgb565)
        return out.toByteArray()
    }
}
