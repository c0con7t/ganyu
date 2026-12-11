package com.ganyu.widget

import android.graphics.*
import java.util.Calendar
import kotlin.math.*

object GanyuSceneRenderer {

    private data class TimeKeyframe(
        val hour: Float,
        val skyTop: Int,
        val skyBottom: Int,
        val mountainFar: Int,
        val mountainMid: Int,
        val cliffColor: Int,
        val silhouetteTint: Int,
        val starAlpha: Float,
        val lanternAlpha: Float
    )

    private val keyframes = listOf(
        TimeKeyframe(0f,  0xFF070B19.toInt(), 0xFF14213D.toInt(), 0xFF0E172A.toInt(), 0xFF090F1D.toInt(), 0xFF050811.toInt(), 0xFF0A1124.toInt(), 1.0f, 1.0f),
        TimeKeyframe(5f,  0xFF1A2238.toInt(), 0xFF4A3F6B.toInt(), 0xFF282644.toInt(), 0xFF1B1930.toInt(), 0xFF0E0D1A.toInt(), 0xFF16182B.toInt(), 0.4f, 0.7f),
        TimeKeyframe(6.5f,0xFF3D5A80.toInt(), 0xFFF4A261.toInt(), 0xFF6D597A.toInt(), 0xFF355070.toInt(), 0xFF1D2D44.toInt(), 0xFF23314A.toInt(), 0.0f, 0.1f),
        TimeKeyframe(9f,  0xFF3A86FF.toInt(), 0xFF90E0EF.toInt(), 0xFF5FA8D3.toInt(), 0xFF2C6E91.toInt(), 0xFF1B4965.toInt(), 0xFF1E3A5F.toInt(), 0.0f, 0.0f),
        TimeKeyframe(13f, 0xFF1D70B8.toInt(), 0xFFADE8F4.toInt(), 0xFF4895EF.toInt(), 0xFF277DA1.toInt(), 0xFF184E77.toInt(), 0xFF1A365D.toInt(), 0.0f, 0.0f),
        TimeKeyframe(17.5f,0xFF2B2D42.toInt(), 0xFFF77F00.toInt(), 0xFF8D3B72.toInt(), 0xFF4A2545.toInt(), 0xFF231123.toInt(), 0xFF241326.toInt(), 0.1f, 0.4f),
        TimeKeyframe(19.5f,0xFF141E30.toInt(), 0xFF9D4EDD.toInt(), 0xFF3C096C.toInt(), 0xFF240046.toInt(), 0xFF10002B.toInt(), 0xFF13072E.toInt(), 0.7f, 0.9f),
        TimeKeyframe(24f, 0xFF070B19.toInt(), 0xFF14213D.toInt(), 0xFF0E172A.toInt(), 0xFF090F1D.toInt(), 0xFF050811.toInt(), 0xFF0A1124.toInt(), 1.0f, 1.0f)
    )

    fun render(width: Int = 960, height: Int = 480): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        val cal = Calendar.getInstance()
        val currentHour = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60f
        val state = interpolateState(currentHour)

        val w = width.toFloat()
        val h = height.toFloat()

        // 1. Небо (плавный линейный градиент)
        paint.shader = LinearGradient(0f, 0f, 0f, h, state.skyTop, state.skyBottom, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // 2. Звёзды ночью и в сумерках
        if (state.starAlpha > 0.01f) {
            paint.color = Color.WHITE
            val starCoords = listOf(
                0.12f to 0.15f, 0.25f to 0.08f, 0.38f to 0.22f, 0.52f to 0.11f,
                0.68f to 0.18f, 0.81f to 0.09f, 0.91f to 0.24f, 0.18f to 0.31f,
                0.44f to 0.33f, 0.75f to 0.30f, 0.07f to 0.25f, 0.61f to 0.26f
            )
            starCoords.forEachIndexed { idx, (sx, sy) ->
                val twinkle = 0.6f + 0.4f * sin(currentHour * 3f + idx)
                paint.alpha = (255 * state.starAlpha * twinkle).toInt().coerceIn(0, 255)
                canvas.drawCircle(w * sx, h * sy, if (idx % 3 == 0) 2.8f else 1.8f, paint)
            }
            paint.alpha = 255
        }

        // 3. Солнце или Луна (движение по дуге в зависимости от часа)
        drawCelestialBody(canvas, paint, w, h, currentHour)

        // 4. Дальние пики Ли Юэ (Заоблачный предел)
        paint.color = state.mountainFar
        val farPath = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.68f)
            lineTo(w * 0.10f, h * 0.42f)
            lineTo(w * 0.16f, h * 0.56f)
            lineTo(w * 0.26f, h * 0.34f)
            lineTo(w * 0.33f, h * 0.58f)
            lineTo(w * 0.47f, h * 0.46f)
            lineTo(w * 0.58f, h * 0.64f)
            lineTo(w * 0.72f, h * 0.49f)
            lineTo(w * 0.85f, h * 0.62f)
            lineTo(w, h * 0.52f)
            lineTo(w, h)
            close()
        }
        canvas.drawPath(farPath, paint)

        // 5. Средние горы и парящий камень
        paint.color = state.mountainMid
        val midPath = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.78f)
            lineTo(w * 0.18f, h * 0.58f)
            lineTo(w * 0.31f, h * 0.74f)
            lineTo(w * 0.45f, h * 0.65f)
            lineTo(w * 0.62f, h * 0.82f)
            lineTo(w, h * 0.75f)
            lineTo(w, h)
            close()
        }
        canvas.drawPath(midPath, paint)

        // Огни гавани Ли Юэ внизу долины ночью
        if (state.lanternAlpha > 0.01f) {
            paint.color = 0xFFFFB703.toInt()
            paint.alpha = (220 * state.lanternAlpha).toInt()
            val lights = listOf(0.22f to 0.78f, 0.25f to 0.80f, 0.28f to 0.79f, 0.36f to 0.82f, 0.41f to 0.81f)
            for ((lx, ly) in lights) {
                canvas.drawCircle(w * lx, h * ly, 3.2f, paint)
            }
            paint.alpha = 255
        }

        // 6. Передний план: скала справа
        paint.color = state.cliffColor
        val cliffPath = Path().apply {
            moveTo(w * 0.56f, h)
            lineTo(w * 0.61f, h * 0.64f)
            lineTo(w * 0.76f, h * 0.62f)
            lineTo(w * 0.84f, h * 0.57f)
            lineTo(w, h * 0.55f)
            lineTo(w, h)
            close()
        }
        canvas.drawPath(cliffPath, paint)

        // 7. Векторный силуэт Гань Юй на краю скалы
        drawGanyuSilhouette(canvas, paint, w * 0.66f, h * 0.62f, state)

        // 8. Мягкое скругление углов или рамка не нужны — HyperOS сама скругляет виджеты
        return bitmap
    }

    private fun drawCelestialBody(canvas: Canvas, paint: Paint, w: Float, h: Float, hour: Float) {
        val isDay = hour in 6f..18.5f
        val progress = if (isDay) {
            (hour - 6f) / 12.5f
        } else {
            val nightHour = if (hour > 18.5f) hour - 18.5f else hour + 5.5f
            nightHour / 11.5f
        }

        val cx = w * (0.15f + 0.70f * progress)
        val cy = h * (0.65f - 0.48f * sin(progress * PI.toFloat()))

        // Свечение (ореол)
        val glowColor = if (isDay) 0x55FFF3B0.toInt() else 0x44A2D2FF.toInt()
        paint.shader = RadialGradient(cx, cy, 75f, glowColor, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, 75f, paint)
        paint.shader = null

        // Диск солнца / луны
        paint.color = if (isDay) 0xFFFFF8D6.toInt() else 0xFFE2F1FF.toInt()
        canvas.drawCircle(cx, cy, if (isDay) 24f else 20f, paint)
    }

    private fun drawGanyuSilhouette(canvas: Canvas, paint: Paint, x: Float, y: Float, state: TimeKeyframe) {
        // Плащ / развевающиеся волосы сзади
        paint.color = 0xFF3A5A98.toInt()
        val hairBack = Path().apply {
            moveTo(x + 6f, y - 56f)
            cubicTo(x + 28f, y - 48f, x + 36f, y - 20f, x + 44f, y - 4f)
            lineTo(x + 18f, y - 2f)
            close()
        }
        canvas.drawPath(hairBack, paint)

        // Тело и платье (сидящая поза, ноги свешены со скалы влево)
        paint.color = state.silhouetteTint
        val body = Path().apply {
            moveTo(x - 4f, y - 42f)   // плечи
            lineTo(x + 12f, y - 40f)  // спина
            lineTo(x + 16f, y - 6f)   // бедро на скале
            lineTo(x - 10f, y - 4f)   // колени у края
            lineTo(x - 18f, y + 26f)  // голень
            lineTo(x - 12f, y + 28f)  // стопа
            lineTo(x - 2f, y + 2f)    // внутренний сгиб
            lineTo(x - 6f, y - 24f)   // грудь/талия
            close()
        }
        canvas.drawPath(body, paint)

        // Голова и чёлка
        paint.color = 0xFF4A72B8.toInt()
        canvas.drawCircle(x + 3f, y - 52f, 11f, paint)

        // Рожки цилиня (тёмно-красные/бордовые с золотым отливом)
        paint.color = 0xFF8C1D40.toInt()
        paint.strokeWidth = 3.5f
        paint.style = Paint.Style.STROKE
        val leftHorn = Path().apply {
            moveTo(x - 2f, y - 60f)
            quadTo(x - 8f, y - 72f, x - 2f, y - 78f)
        }
        val rightHorn = Path().apply {
            moveTo(x + 8f, y - 60f)
            quadTo(x + 15f, y - 71f, x + 11f, y - 78f)
        }
        canvas.drawPath(leftHorn, paint)
        canvas.drawPath(rightHorn, paint)
        paint.style = Paint.Style.FILL

        // Крио-цветок / слабый голубой отблеск рядом на камне
        paint.shader = RadialGradient(x - 22f, y - 2f, 18f, 0x8872EFDD.toInt(), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        canvas.drawCircle(x - 22f, y - 2f, 18f, paint)
        paint.shader = null
    }

    private fun interpolateState(hour: Float): TimeKeyframe {
        val h = hour.coerceIn(0f, 24f)
        for (i in 0 until keyframes.size - 1) {
            val k1 = keyframes[i]
            val k2 = keyframes[i + 1]
            if (h >= k1.hour && h <= k2.hour) {
                val t = (h - k1.hour) / (k2.hour - k1.hour)
                return TimeKeyframe(
                    hour = h,
                    skyTop = blendColor(k1.skyTop, k2.skyTop, t),
                    skyBottom = blendColor(k1.skyBottom, k2.skyBottom, t),
                    mountainFar = blendColor(k1.mountainFar, k2.mountainFar, t),
                    mountainMid = blendColor(k1.mountainMid, k2.mountainMid, t),
                    cliffColor = blendColor(k1.cliffColor, k2.cliffColor, t),
                    silhouetteTint = blendColor(k1.silhouetteTint, k2.silhouetteTint, t),
                    starAlpha = k1.starAlpha + (k2.starAlpha - k1.starAlpha) * t,
                    lanternAlpha = k1.lanternAlpha + (k2.lanternAlpha - k1.lanternAlpha) * t
                )
            }
        }
        return keyframes.first()
    }

    private fun blendColor(c1: Int, c2: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
Используйте код с осторожностью.
val a = (Color.alpha(c1) + (Color.alpha(c2) - Color.alpha(c1)) * r).toInt()
val red = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * r).toInt()
val green = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * r).toInt()
val blue = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * r).toInt()
return Color.argb(a, red, green, blue)
}
}
