package com.what2eat.feature.fandraw

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────
// 全屏暖金 & 柿橘四角星芒粒子引擎（Canvas 60/120fps，空闲零开销）
// ─────────────────────────────────────────────────────────────

private class StarParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    var rotationDeg: Float,
    val vRotationDeg: Float,
    var alpha: Float,
    val decay: Float,
    val color: Color
)

private val starburstPalette = listOf(
    Color(0xFFE8632B),
    Color(0xFFF59E56),
    Color(0xFFF4C587),
    Color(0xFFFFE3C2),
    Color(0xFFD94E1F)
)

@Composable
internal fun StarburstVfxOverlay(
    burstId: Int,
    modifier: Modifier = Modifier
) {
    val particles = remember { mutableListOf<StarParticle>() }
    var frameTick by remember { mutableIntStateOf(0) }
    val starPath = remember { Path() }

    LaunchedEffect(burstId) {
        if (burstId <= 0) return@LaunchedEffect

        // 以归一化坐标 (0..1000) 建模，绘制时按真实画布宽高映射，适配任意分辨率屏幕
        val count = 38
        repeat(count) { i ->
            val angle = (2.0 * PI * i / count) + (Random.nextDouble(-0.22, 0.22))
            val speed = Random.nextFloat() * 11f + 5.5f
            particles += StarParticle(
                x = 500f + Random.nextFloat() * 70f - 35f,
                y = 415f + Random.nextFloat() * 50f - 25f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat() - 3.2f,
                radius = Random.nextFloat() * 9.5f + 6.5f,
                rotationDeg = Random.nextFloat() * 180f,
                vRotationDeg = Random.nextFloat() * 10f - 5f,
                alpha = 1f,
                decay = Random.nextFloat() * 0.015f + 0.014f,
                color = starburstPalette[i % starburstPalette.size]
            )
        }

        var lastNanos = 0L
        while (particles.isNotEmpty()) {
            withFrameNanos { nowNanos ->
                val dtScale = if (lastNanos == 0L) {
                    1f
                } else {
                    ((nowNanos - lastNanos) / 16_666_667f).coerceIn(0.4f, 2.4f)
                }
                lastNanos = nowNanos

                val iterator = particles.iterator()
                while (iterator.hasNext()) {
                    val p = iterator.next()
                    p.x += p.vx * dtScale
                    p.y += p.vy * dtScale
                    p.vy += 0.25f * dtScale
                    p.vx *= 0.975f
                    p.rotationDeg += p.vRotationDeg * dtScale
                    p.alpha -= p.decay * dtScale
                    if (p.alpha <= 0.02f) {
                        iterator.remove()
                    }
                }
                frameTick++
            }
        }
    }

    if (particles.isNotEmpty() || frameTick < 0) {
        Canvas(modifier = modifier) {
            // 读取 frameTick 触发每帧重绘
            if (frameTick < 0) return@Canvas
            val scaleX = size.width / 1000f
            val scaleY = size.height / 1000f
            val unitScale = minOf(size.width, size.height) / 390f

            for (p in particles) {
                val px = p.x * scaleX
                val py = p.y * scaleY
                val r = p.radius * unitScale
                val innerR = r * 0.32f

                starPath.reset()
                for (k in 0 until 4) {
                    val outerRad = k * (PI / 2.0)
                    val ox = (cos(outerRad) * r).toFloat()
                    val oy = (sin(outerRad) * r).toFloat()
                    if (k == 0) starPath.moveTo(ox, oy) else starPath.lineTo(ox, oy)

                    val innerRad = outerRad + (PI / 4.0)
                    starPath.lineTo(
                        (cos(innerRad) * innerR).toFloat(),
                        (sin(innerRad) * innerR).toFloat()
                    )
                }
                starPath.close()

                translate(left = px, top = py) {
                    rotate(degrees = p.rotationDeg, pivot = Offset.Zero) {
                        drawPath(
                            path = starPath,
                            color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f))
                        )
                    }
                }
            }
        }
    }
}
