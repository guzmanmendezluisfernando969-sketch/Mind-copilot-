package com.example.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.assistant.model.AssistantState
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraBlue
import com.example.ui.theme.AuraCoral
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraMagenta
import com.example.ui.theme.AuraViolet
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val APPLE_INTELLIGENCE_AGSL = """
    uniform float2 uResolution;
    uniform float uTime;
    uniform float uIntensity;
    uniform float uAudioLevel;
    uniform float uStateMode;
    uniform float uSurgeOriginY;
    uniform float uSurgeProgress;
    uniform float uCornerRadius;

    float sdRoundedBox(float2 p, float2 b, float r) {
        float2 q = abs(p) - b + float2(r);
        return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
    }

    float3 spectrumColor(float phase) {
        float3 cCyan = float3(0.22, 0.74, 0.97);
        float3 cBlue = float3(0.23, 0.51, 0.96);
        float3 cViolet = float3(0.66, 0.33, 0.97);
        float3 cMagenta = float3(0.93, 0.28, 0.60);
        float3 cCoral = float3(0.98, 0.44, 0.52);
        float3 cAmber = float3(0.96, 0.62, 0.04);

        float t = fract(phase) * 6.0;
        if (t < 1.0) return mix(cCyan, cBlue, smoothstep(0.0, 1.0, t));
        if (t < 2.0) return mix(cBlue, cViolet, smoothstep(0.0, 1.0, t - 1.0));
        if (t < 3.0) return mix(cViolet, cMagenta, smoothstep(0.0, 1.0, t - 2.0));
        if (t < 4.0) return mix(cMagenta, cCoral, smoothstep(0.0, 1.0, t - 3.0));
        if (t < 5.0) return mix(cCoral, cAmber, smoothstep(0.0, 1.0, t - 4.0));
        return mix(cAmber, cCyan, smoothstep(0.0, 1.0, t - 5.0));
    }

    half4 main(float2 fragCoord) {
        float2 halfRes = uResolution * 0.5;
        float2 centered = fragCoord - halfRes;
        float d = sdRoundedBox(centered, halfRes, uCornerRadius);
        float distFromEdge = max(-d, 0.0);

        // Seamless cyclic angle around screen center
        float angle = atan(centered.y, centered.x);
        float normAngle = angle / 6.2831853 + 0.5;

        // Speed scales by state (faster when processing, fluid when listening)
        float flowSpeed = mix(0.18, 0.45, step(0.5, uStateMode));
        flowSpeed = mix(flowSpeed, 0.95, step(1.5, uStateMode) * (1.0 - step(2.5, uStateMode)));

        float wave1 = sin(angle * 3.0 + uTime * 2.4 * flowSpeed);
        float wave2 = cos(angle * 5.0 - uTime * 3.1 * flowSpeed);
        float wave3 = sin(angle * 2.0 - uTime * 1.7 * flowSpeed + 1.2);
        float organicRipple = (wave1 * 0.45 + wave2 * 0.35 + wave3 * 0.20);

        float minDim = min(uResolution.x, uResolution.y);
        float baseBand = minDim * mix(0.028, 0.068, uIntensity);
        float audioBoost = minDim * 0.048 * uAudioLevel;
        float bandWidth = max(6.0, baseBand + audioBoost + organicRipple * minDim * 0.014 * uIntensity);

        // Inner soft glow falloff + crisp bright rim
        float softGlow = exp(-distFromEdge / (bandWidth * 0.52));
        float crispRim = exp(-distFromEdge / max(4.5, bandWidth * 0.14));

        // Chromatic swirl phase
        float colorPhase = normAngle + uTime * (0.14 + 0.22 * flowSpeed) + organicRipple * 0.09;
        float3 glowColor = spectrumColor(colorPhase);
        float3 highlightColor = spectrumColor(colorPhase + 0.18);

        // Processing state adds a traveling bright comet arc around the border
        float cometArc = 0.0;
        if (uStateMode > 1.5 && uStateMode < 2.5) {
            float cometAngle = fract(normAngle - uTime * 0.55);
            cometArc = smoothstep(0.72, 1.0, cometAngle) * 0.85;
        }

        // Power button surge wave radiating from the right edge (uResolution.x, uSurgeOriginY * uResolution.y)
        float2 surgeOrigin = float2(uResolution.x, uSurgeOriginY * uResolution.y);
        float surgeDist = length(fragCoord - surgeOrigin);
        float maxRadius = max(uResolution.x, uResolution.y) * 1.15;
        float ringRadius = uSurgeProgress * maxRadius;
        float surgeBand = exp(-abs(surgeDist - ringRadius) / (minDim * 0.075)) * (1.0 - uSurgeProgress);
        float edgeMask = exp(-distFromEdge / (minDim * 0.16));
        float powerHotspot = exp(-surgeDist / (minDim * 0.22)) * uIntensity * 0.65;

        float totalAlpha = (softGlow * 0.68 + crispRim * 0.55 + cometArc * softGlow) * uIntensity;
        totalAlpha += surgeBand * edgeMask * 0.95 + powerHotspot * edgeMask;
        totalAlpha = clamp(totalAlpha, 0.0, 0.96);

        float3 finalRgb = mix(glowColor, highlightColor, crispRim * 0.5 + cometArc * 0.5);
        finalRgb = mix(finalRgb, float3(0.95, 0.98, 1.0), crispRim * 0.35 * uIntensity + surgeBand * 0.5);

        return half4(finalRgb * totalAlpha, totalAlpha);
    }
"""

@Composable
fun AppleIntelligenceEdgeGlow(
    state: AssistantState,
    audioLevel: Float,
    powerButtonOriginFractionY: Float = 0.44f,
    surgeProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    val targetIntensity = when (state) {
        AssistantState.IDLE -> 0.12f
        AssistantState.LISTENING -> 1.0f
        AssistantState.PROCESSING -> 1.0f
        AssistantState.SPEAKING -> 0.88f
    }

    val intensity by animateFloatAsState(
        targetValue = targetIntensity,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "edge_glow_intensity"
    )

    val smoothedAudio by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing),
        label = "edge_glow_audio"
    )

    val stateModeFloat by animateFloatAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> 0f
            AssistantState.LISTENING -> 1f
            AssistantState.PROCESSING -> 2f
            AssistantState.SPEAKING -> 3f
        },
        animationSpec = tween(durationMillis = 300),
        label = "edge_glow_mode"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "apple_intelligence_border")
    val continuousTime by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 62.83185f, // 20 * PI for seamless looping
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "edge_glow_time"
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AgslEdgeGlowCanvas(
            time = continuousTime,
            intensity = intensity,
            audioLevel = smoothedAudio,
            stateMode = stateModeFloat,
            surgeOriginY = powerButtonOriginFractionY,
            surgeProgress = surgeProgress,
            modifier = modifier
        )
    } else {
        FallbackEdgeGlowCanvas(
            time = continuousTime,
            intensity = intensity,
            audioLevel = smoothedAudio,
            state = state,
            surgeOriginY = powerButtonOriginFractionY,
            surgeProgress = surgeProgress,
            modifier = modifier
        )
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslEdgeGlowCanvas(
    time: Float,
    intensity: Float,
    audioLevel: Float,
    stateMode: Float,
    surgeOriginY: Float,
    surgeProgress: Float,
    modifier: Modifier = Modifier
) {
    val shader = remember { RuntimeShader(APPLE_INTELLIGENCE_AGSL) }
    val brush = remember(shader) { ShaderBrush(shader) }
    val cornerPx = with(LocalDensity.current) { 36.dp.toPx() }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        shader.setFloatUniform("uResolution", size.width, size.height)
        shader.setFloatUniform("uTime", time)
        shader.setFloatUniform("uIntensity", intensity)
        shader.setFloatUniform("uAudioLevel", audioLevel)
        shader.setFloatUniform("uStateMode", stateMode)
        shader.setFloatUniform("uSurgeOriginY", surgeOriginY)
        shader.setFloatUniform("uSurgeProgress", surgeProgress)
        shader.setFloatUniform("uCornerRadius", cornerPx)

        drawRect(
            brush = brush,
            size = size,
            blendMode = BlendMode.Screen
        )
    }
}

@Composable
private fun FallbackEdgeGlowCanvas(
    time: Float,
    intensity: Float,
    audioLevel: Float,
    state: AssistantState,
    surgeOriginY: Float,
    surgeProgress: Float,
    modifier: Modifier = Modifier
) {
    val spectrum = remember {
        listOf(
            AuraCyan,
            AuraBlue,
            AuraViolet,
            AuraMagenta,
            AuraCoral,
            AuraAmber,
            AuraCyan
        )
    }

    val rotationSpeed = when (state) {
        AssistantState.IDLE -> 12f
        AssistantState.LISTENING -> 42f
        AssistantState.PROCESSING -> 95f
        AssistantState.SPEAKING -> 55f
    }

    val cornerPx = with(LocalDensity.current) { 36.dp.toPx() }
    val breath = 0.85f + 0.15f * sin(time * 2.5f)
    val effectiveIntensity = (intensity * breath).coerceIn(0f, 1f)

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val center = Offset(w * 0.5f, h * 0.5f)
        val angleDeg = ((time / (2f * PI.toFloat())) * 360f * (rotationSpeed / 30f)) % 360f
        val extraStroke = (audioLevel * 18.dp.toPx())

        withTransform({
            rotate(degrees = angleDeg, pivot = center)
        }) {
            val sweepBrush = Brush.sweepGradient(colors = spectrum, center = center)
            // Outer atmospheric aura
            drawRoundRect(
                brush = sweepBrush,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                alpha = 0.24f * effectiveIntensity,
                style = Stroke(width = 34.dp.toPx() + extraStroke)
            )
            // Mid saturated ribbon
            drawRoundRect(
                brush = sweepBrush,
                topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                alpha = 0.48f * effectiveIntensity,
                style = Stroke(width = 14.dp.toPx() + extraStroke * 0.5f)
            )
            // Inner crisp edge highlight
            drawRoundRect(
                brush = sweepBrush,
                topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                alpha = 0.88f * effectiveIntensity,
                style = Stroke(width = 4.dp.toPx())
            )
        }

        // Side power button radial bloom
        val origin = Offset(w, h * surgeOriginY)
        val bloomRadius = (120.dp.toPx() + audioLevel * 70.dp.toPx()) * (0.4f + 0.6f * effectiveIntensity)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AuraMagenta.copy(alpha = 0.45f * effectiveIntensity),
                    AuraCyan.copy(alpha = 0.22f * effectiveIntensity),
                    Color.Transparent
                ),
                center = origin,
                radius = bloomRadius
            ),
            radius = bloomRadius,
            center = origin
        )

        if (surgeProgress in 0.01f..0.99f) {
            val ringRadius = maxOf(w, h) * surgeProgress
            drawCircle(
                color = AuraCyan.copy(alpha = (1f - surgeProgress) * 0.65f),
                radius = ringRadius,
                center = origin,
                style = Stroke(width = 10.dp.toPx() * (1f - surgeProgress * 0.5f))
            )
        }
    }
}
