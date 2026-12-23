package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal fun weatherAtmosphereUsesLightInk(
    atmosphere: FeedWeatherAtmosphere,
    isDarkTheme: Boolean
): Boolean = isDarkTheme ||
    atmosphere == FeedWeatherAtmosphere.RAIN ||
    atmosphere == FeedWeatherAtmosphere.THUNDERSTORM

@Composable
internal fun WeatherFeedAtmosphericBackground(
    weatherCode: Int,
    animSpeed: Float,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val atmosphere = remember(weatherCode) { classifyWeatherAtmosphere(weatherCode) }
    val surface = MaterialTheme.colorScheme.surface
    val isDark = surface.luminance() < 0.5f

    val shouldAnimate = animSpeed > 0.05f && isActive
    val transition = if (shouldAnimate) rememberInfiniteTransition(label = "googleWeatherBackdrop") else null

    val slowDrift = if (transition != null) {
        val durationMs = (28000f / animSpeed).roundToInt().coerceIn(9000, 52000)
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cloudSlowDrift"
        )
        value
    } else {
        0.25f
    }

    val fastDrift = if (transition != null) {
        val durationMs = (16000f / animSpeed).roundToInt().coerceIn(5500, 32000)
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cloudFastDrift"
        )
        value
    } else {
        0.4f
    }

    val fxPhase = if (transition != null) {
        val durationMs = (5400f / animSpeed).roundToInt().coerceIn(1800, 11000)
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "weatherFxPhase"
        )
        value
    } else {
        0.32f
    }

    val baseSkyRes = remember(atmosphere, isDark) {
        when (atmosphere) {
            FeedWeatherAtmosphere.CLEAR -> if (isDark) R.drawable.img_weather_night_sky else R.drawable.img_weather_clear_day
            FeedWeatherAtmosphere.PARTLY_CLOUDY -> if (isDark) R.drawable.img_weather_night_sky else R.drawable.img_weather_clear_day
            FeedWeatherAtmosphere.OVERCAST -> if (isDark) R.drawable.img_weather_storm_clouds else R.drawable.img_weather_clouds_layer
            FeedWeatherAtmosphere.FOG -> if (isDark) R.drawable.img_weather_storm_clouds else R.drawable.img_weather_clouds_layer
            FeedWeatherAtmosphere.RAIN -> R.drawable.img_weather_storm_clouds
            FeedWeatherAtmosphere.THUNDERSTORM -> R.drawable.img_weather_storm_clouds
            FeedWeatherAtmosphere.SNOW -> if (isDark) R.drawable.img_weather_night_sky else R.drawable.img_weather_clouds_layer
        }
    }

    val tau = (2.0 * PI).toFloat()
    val slowWave = sin(slowDrift * tau)
    val fastWave = sin(fastDrift * tau)
    val breathWave = 0.5f + 0.5f * cos(slowDrift * tau)

    val cloudOverlayRes = when (atmosphere) {
        FeedWeatherAtmosphere.PARTLY_CLOUDY -> R.drawable.img_weather_clouds_layer
        FeedWeatherAtmosphere.OVERCAST -> R.drawable.img_weather_clouds_layer
        FeedWeatherAtmosphere.FOG -> R.drawable.img_weather_clouds_layer
        FeedWeatherAtmosphere.RAIN, FeedWeatherAtmosphere.THUNDERSTORM -> R.drawable.img_weather_storm_clouds
        FeedWeatherAtmosphere.SNOW -> R.drawable.img_weather_clouds_layer
        FeedWeatherAtmosphere.CLEAR -> null
    }

    Box(modifier = modifier.background(surface)) {
        // Upper sky photographic canvas occupying the upper ~62% of the feed for realistic cloud depth
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize(fraction = 0.64f)
                .align(Alignment.TopCenter)
        ) {
            // Base photorealistic sky layer with smooth Ken-Burns drift
            Image(
                painter = painterResource(id = baseSkyRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = when {
                    atmosphere == FeedWeatherAtmosphere.FOG && !isDark -> ColorFilter.tint(Color(0x66DCE4EC))
                    atmosphere == FeedWeatherAtmosphere.FOG && isDark -> ColorFilter.tint(Color(0x701B232E))
                    atmosphere == FeedWeatherAtmosphere.OVERCAST && !isDark -> ColorFilter.tint(Color(0x52B9C8D9))
                    atmosphere == FeedWeatherAtmosphere.OVERCAST && isDark -> ColorFilter.tint(Color(0x48101824))
                    atmosphere == FeedWeatherAtmosphere.RAIN && !isDark -> ColorFilter.tint(Color(0x36365378))
                    atmosphere == FeedWeatherAtmosphere.THUNDERSTORM -> ColorFilter.tint(Color(0x52101228))
                    atmosphere == FeedWeatherAtmosphere.SNOW && !isDark -> ColorFilter.tint(Color(0x50DDEBF7))
                    atmosphere == FeedWeatherAtmosphere.SNOW && isDark -> ColorFilter.tint(Color(0x42213850))
                    else -> null
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.18f + breathWave * 0.04f
                        scaleY = 1.18f + breathWave * 0.04f
                        translationX = slowWave * (size.width * 0.055f)
                        translationY = cos(slowDrift * tau) * (size.height * 0.015f)
                    }
            )

            // Secondary parallax drifting cloud layer (mirrored & gently scaled so no hard seam appears)
            if (cloudOverlayRes != null) {
                val overlayAlpha = when (atmosphere) {
                    FeedWeatherAtmosphere.PARTLY_CLOUDY -> if (isDark) 0.24f else 0.56f
                    FeedWeatherAtmosphere.OVERCAST -> if (isDark) 0.36f else 0.52f
                    FeedWeatherAtmosphere.FOG -> if (isDark) 0.28f else 0.44f
                    FeedWeatherAtmosphere.RAIN -> 0.42f
                    FeedWeatherAtmosphere.THUNDERSTORM -> 0.48f
                    FeedWeatherAtmosphere.SNOW -> if (isDark) 0.28f else 0.46f
                    FeedWeatherAtmosphere.CLEAR -> 0f
                }
                val overlayTint = when {
                    atmosphere == FeedWeatherAtmosphere.PARTLY_CLOUDY && isDark -> Color(0x90182436)
                    atmosphere == FeedWeatherAtmosphere.OVERCAST && isDark -> Color(0x981A2230)
                    atmosphere == FeedWeatherAtmosphere.SNOW && isDark -> Color(0x7023384F)
                    atmosphere == FeedWeatherAtmosphere.RAIN -> Color(0x40192A42)
                    atmosphere == FeedWeatherAtmosphere.THUNDERSTORM -> Color(0x55121226)
                    else -> null
                }

                Image(
                    painter = painterResource(id = cloudOverlayRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = overlayTint?.let { ColorFilter.tint(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(overlayAlpha)
                        .graphicsLayer {
                            scaleX = -1.26f // mirror horizontally for non-repetitive parallax silhouette
                            scaleY = 1.24f
                            translationX = -fastWave * (size.width * 0.095f)
                            translationY = sin(fastDrift * tau) * (size.height * 0.022f)
                        }
                )
            }

            // Dynamic atmospheric phenomena: sunbeams, stars, mist ribbons, rain streaks, lightning, snow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                when (atmosphere) {
                    FeedWeatherAtmosphere.CLEAR, FeedWeatherAtmosphere.PARTLY_CLOUDY -> {
                        if (!isDark) {
                            // Subtle rotating crepuscular sunbeams from upper-right sunlight source
                            val sunOrigin = Offset(w * 0.94f, h * 0.05f)
                            val beamBreath = 0.72f + 0.28f * sin(fxPhase * tau)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFFFFF4C8).copy(alpha = 0.42f * beamBreath),
                                        Color(0xFFFFDE8A).copy(alpha = 0.14f * beamBreath),
                                        Color.Transparent
                                    ),
                                    center = sunOrigin,
                                    radius = w * 0.62f
                                ),
                                center = sunOrigin,
                                radius = w * 0.62f
                            )
                            val rays = listOf(-0.22f, -0.05f, 0.14f, 0.34f)
                            rays.forEachIndexed { idx, offsetAngle ->
                                val sway = sin((slowDrift + idx * 0.18f) * tau) * 0.04f
                                val spread = 0.09f + (idx % 2) * 0.03f
                                val angle = 2.38f + offsetAngle + sway
                                val len = maxOf(w, h) * 1.15f
                                val rayPath = Path().apply {
                                    moveTo(sunOrigin.x, sunOrigin.y)
                                    lineTo(
                                        sunOrigin.x + cos(angle - spread) * len,
                                        sunOrigin.y + sin(angle - spread) * len
                                    )
                                    lineTo(
                                        sunOrigin.x + cos(angle + spread) * len,
                                        sunOrigin.y + sin(angle + spread) * len
                                    )
                                    close()
                                }
                                drawPath(
                                    path = rayPath,
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFFFF8DC).copy(alpha = (if (atmosphere == FeedWeatherAtmosphere.CLEAR) 0.14f else 0.09f) * beamBreath),
                                            Color.Transparent
                                        ),
                                        center = sunOrigin,
                                        radius = len * 0.72f
                                    )
                                )
                            }
                        } else {
                            // Subtle twinkling stars over the photographic night sky
                            val starPositions = listOf(
                                Offset(0.12f, 0.11f), Offset(0.24f, 0.22f), Offset(0.37f, 0.08f),
                                Offset(0.49f, 0.19f), Offset(0.62f, 0.10f), Offset(0.74f, 0.24f),
                                Offset(0.84f, 0.14f), Offset(0.18f, 0.35f), Offset(0.55f, 0.34f),
                                Offset(0.69f, 0.39f), Offset(0.31f, 0.29f), Offset(0.91f, 0.27f)
                            )
                            starPositions.forEachIndexed { i, p ->
                                val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin((fxPhase * 2f + i * 0.31f) * tau))
                                val radius = if (i % 3 == 0) 2.6f else 1.7f
                                drawCircle(
                                    color = Color(0xFFEAF3FF).copy(alpha = 0.58f * twinkle),
                                    radius = radius,
                                    center = Offset(w * p.x, h * p.y)
                                )
                            }
                        }
                    }

                    FeedWeatherAtmosphere.OVERCAST -> {
                        // Gentle diffused zenith light drifting through cloud breaks
                        val lightX = w * (0.36f + 0.28f * slowWave)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.06f else 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(lightX, h * 0.18f),
                                radius = w * 0.56f
                            ),
                            center = Offset(lightX, h * 0.18f),
                            radius = w * 0.56f
                        )
                    }

                    FeedWeatherAtmosphere.FOG -> {
                        val fogTint = if (isDark) Color(0xFFB7C6D4) else Color.White
                        for (band in 0 until 4) {
                            val cx = w * (0.20f + band * 0.24f) + sin((slowDrift + band * 0.27f) * tau) * (w * 0.16f)
                            val cy = h * (0.24f + band * 0.15f)
                            val rx = w * (0.55f + (band % 2) * 0.12f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        fogTint.copy(alpha = if (isDark) 0.14f else 0.36f),
                                        fogTint.copy(alpha = if (isDark) 0.05f else 0.14f),
                                        Color.Transparent
                                    ),
                                    center = Offset(cx, cy),
                                    radius = rx
                                ),
                                center = Offset(cx, cy),
                                radius = rx
                            )
                        }
                    }

                    FeedWeatherAtmosphere.RAIN, FeedWeatherAtmosphere.THUNDERSTORM -> {
                        val isStorm = atmosphere == FeedWeatherAtmosphere.THUNDERSTORM
                        val streakBase = Color(0xFFD6E8FF)

                        // Far misty drizzle layer
                        val farCount = if (isStorm) 38 else 28
                        for (i in 0 until farCount) {
                            val progress = (fxPhase * (1.8f + (i % 3) * 0.35f) + i * 0.097f) % 1f
                            val x = w * (((i * 0.131f) + 0.02f) % 1.0f) - progress * w * 0.10f
                            val y = progress * h * 1.06f - h * 0.06f
                            val len = 24f + (i % 4) * 9f
                            val start = Offset(x, y)
                            val end = Offset(x - len * 0.19f, y + len)
                            drawLine(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.Transparent, streakBase.copy(alpha = 0.24f)),
                                    start = start,
                                    end = end
                                ),
                                start = start,
                                end = end,
                                strokeWidth = 1.6f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Mid crisp angled raindrops with tapered tail
                        val midCount = if (isStorm) 28 else 20
                        for (i in 0 until midCount) {
                            val progress = (fxPhase * (2.6f + (i % 3) * 0.45f) + i * 0.173f) % 1f
                            val x = w * (((i * 0.087f) + 0.09f) % 1.0f) - progress * w * 0.13f
                            val y = progress * h * 1.12f - h * 0.10f
                            val len = 42f + (i % 3) * 18f
                            val start = Offset(x, y)
                            val end = Offset(x - len * 0.22f, y + len)
                            drawLine(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        streakBase.copy(alpha = 0.48f)
                                    ),
                                    start = start,
                                    end = end
                                ),
                                start = start,
                                end = end,
                                strokeWidth = 2.6f,
                                cap = StrokeCap.Round
                            )
                        }

                        // Subtle multi-pulse sheet lightning & branching bolt on thunderstorms
                        if (isStorm) {
                            val cycle = (fxPhase * 2f) % 1f
                            val flashAlpha = when {
                                cycle in 0.0f..0.045f -> sin((cycle / 0.045f) * PI.toFloat()) * 0.52f
                                cycle in 0.075f..0.11f -> sin(((cycle - 0.075f) / 0.035f) * PI.toFloat()) * 0.34f
                                else -> 0f
                            }
                            if (flashAlpha > 0.01f) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFFE3DCFF).copy(alpha = flashAlpha),
                                            Color(0xFF9CB4FF).copy(alpha = flashAlpha * 0.45f),
                                            Color.Transparent
                                        ),
                                        center = Offset(w * 0.70f, h * 0.14f),
                                        radius = w * 0.78f
                                    ),
                                    center = Offset(w * 0.70f, h * 0.14f),
                                    radius = w * 0.78f
                                )
                                if (flashAlpha > 0.22f) {
                                    val bolt = Path().apply {
                                        moveTo(w * 0.72f, h * 0.04f)
                                        lineTo(w * 0.68f, h * 0.14f)
                                        lineTo(w * 0.73f, h * 0.19f)
                                        lineTo(w * 0.66f, h * 0.31f)
                                        lineTo(w * 0.69f, h * 0.36f)
                                        lineTo(w * 0.63f, h * 0.47f)
                                    }
                                    drawPath(
                                        path = bolt,
                                        color = Color.White.copy(alpha = (flashAlpha * 1.4f).coerceAtMost(0.75f)),
                                        style = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                            }
                        }
                    }

                    FeedWeatherAtmosphere.SNOW -> {
                        val flakeColor = if (isDark) Color(0xFFE8F4FF) else Color.White
                        // 3-depth parallax snowfall with soft bokeh foreground flakes
                        for (i in 0 until 42) {
                            val depth = i % 3 // 0 far, 1 mid, 2 near bokeh
                            val speedMult = 0.55f + depth * 0.32f
                            val progress = (fxPhase * speedMult + i * 0.113f) % 1f
                            val baseX = w * (((i * 0.097f) + 0.03f) % 1.0f)
                            val swayAmp = 14f + depth * 12f
                            val sway = sin((fxPhase + i * 0.21f) * tau) * swayAmp
                            val y = progress * h * 0.96f
                            val fadeEdge = (1f - (y / (h * 0.98f)).coerceIn(0f, 1f))
                            val radius = when (depth) {
                                0 -> 2.4f
                                1 -> 4.2f
                                else -> 7.4f
                            }
                            val alpha = when (depth) {
                                0 -> 0.45f
                                1 -> 0.68f
                                else -> 0.34f
                            } * fadeEdge
                            drawCircle(
                                color = flakeColor.copy(alpha = alpha),
                                radius = radius,
                                center = Offset(baseX + sway, y)
                            )
                        }
                    }
                }
            }

            // Subtle dark gradient near the very top only when storm clouds are bright or text needs contrast
            if (atmosphere == FeedWeatherAtmosphere.RAIN || atmosphere == FeedWeatherAtmosphere.THUNDERSTORM) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x5209111E),
                                0.28f to Color.Transparent,
                                1.0f to Color.Transparent
                            )
                        )
                )
            }

            // Silky multi-stop fade melting the photographic sky seamlessly into the Material surface
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to surface.copy(alpha = if (isDark) 0.10f else 0.06f),
                            0.42f to surface.copy(alpha = if (isDark) 0.22f else 0.18f),
                            0.74f to surface.copy(alpha = 0.72f),
                            1.0f to surface
                        )
                    )
            )
        }
    }
}
