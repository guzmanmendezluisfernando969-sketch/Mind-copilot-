package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.assistant.model.AssistantState
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraBlue
import com.example.ui.theme.AuraCoral
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraMagenta
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.ElevatedGlassSurface
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.PureMist
import com.example.ui.theme.SoftSlate
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SidePowerButtonDock(
    state: AssistantState,
    audioLevel: Float,
    externalPressPulse: Float,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var isPhysicallyPressed by remember { mutableStateOf(false) }

    val pressedVisual = isPhysicallyPressed || externalPressPulse > 0.25f

    // Physical depression into right bezel on press
    val pressOffsetX by animateDpAsState(
        targetValue = if (pressedVisual) 5.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "power_btn_offset_x"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (pressedVisual) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "power_btn_scale"
    )

    val capsuleHeight by animateDpAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> 88.dp
            AssistantState.LISTENING -> 124.dp
            AssistantState.PROCESSING -> 112.dp
            AssistantState.SPEAKING -> 108.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "power_btn_height"
    )

    val capsuleWidth by animateDpAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> 16.dp
            AssistantState.LISTENING -> 24.dp
            AssistantState.PROCESSING -> 22.dp
            AssistantState.SPEAKING -> 22.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "power_btn_width"
    )

    val primaryGlowColor by animateColorAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> SoftSlate.copy(alpha = 0.55f)
            AssistantState.LISTENING -> AuraCyan
            AssistantState.PROCESSING -> AuraViolet
            AssistantState.SPEAKING -> AuraCoral
        },
        animationSpec = tween(durationMillis = 320),
        label = "power_primary_color"
    )

    val secondaryGlowColor by animateColorAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> AuraBlue.copy(alpha = 0.35f)
            AssistantState.LISTENING -> AuraMagenta
            AssistantState.PROCESSING -> AuraCyan
            AssistantState.SPEAKING -> AuraAmber
        },
        animationSpec = tween(durationMillis = 320),
        label = "power_secondary_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "power_button_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "power_phase"
    )
    val orbitRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "power_orbit"
    )

    val statusText = when (state) {
        AssistantState.IDLE -> "Botón lateral"
        AssistantState.LISTENING -> "Escuchando"
        AssistantState.PROCESSING -> "Procesando"
        AssistantState.SPEAKING -> "Respondiendo"
    }

    val buttonCd = stringResource(R.string.power_button_cd)

    // Ensure >= 48.dp touch target width & height while keeping visual anchored flush to right bezel
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
        modifier = modifier
            .testTag("side_power_button")
            .semantics(mergeDescendants = true) {
                contentDescription = "$buttonCd. $statusText"
                role = Role.Button
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPhysicallyPressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val released = tryAwaitRelease()
                        isPhysicallyPressed = false
                        if (released) {
                            onActivate()
                        }
                    }
                )
            }
            .widthIn(min = 56.dp)
            .padding(vertical = 8.dp)
    ) {
        // Floating state pill beside the side power button
        AnimatedContent(
            targetState = state,
            transitionSpec = {
                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
            },
            label = "power_state_pill"
        ) { currentState ->
            val showExpandedPill = currentState != AssistantState.IDLE || pressedVisual
            if (showExpandedPill) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(end = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ElevatedGlassSurface.copy(alpha = 0.88f))
                        .border(
                            width = 1.dp,
                            brush = Brush.horizontalGradient(
                                listOf(primaryGlowColor.copy(alpha = 0.7f), secondaryGlowColor.copy(alpha = 0.7f))
                            ),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    when (currentState) {
                        AssistantState.LISTENING -> {
                            MiniPowerWaveform(
                                audioLevel = audioLevel,
                                phase = phase,
                                color = AuraCyan
                            )
                        }
                        AssistantState.PROCESSING -> {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AuraViolet,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        AssistantState.SPEAKING -> {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = AuraCoral,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        AssistantState.IDLE -> {
                            Icon(
                                imageVector = Icons.Rounded.PowerSettingsNew,
                                contentDescription = null,
                                tint = AuraCyan,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (pressedVisual && currentState == AssistantState.IDLE) "Activando…" else statusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PureMist
                    )
                }
            } else {
                // Subtle compact bezel guide in idle mode
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .clip(CircleShape)
                        .background(GlassCardSurface.copy(alpha = 0.72f))
                        .border(1.dp, SoftSlate.copy(alpha = 0.25f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        tint = SoftSlate,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // Physical side power key + aura bloom anchored to right screen edge
        Box(
            contentAlignment = Alignment.CenterEnd,
            modifier = Modifier
                .offset(x = pressOffsetX)
                .scale(pressScale)
                .width(36.dp)
                .height(capsuleHeight + 36.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .width(36.dp)
                    .height(capsuleHeight + 36.dp)
            ) {
                val w = size.width
                val h = size.height
                val capW = capsuleWidth.toPx()
                val capH = capsuleHeight.toPx()
                val topY = (h - capH) * 0.5f
                val leftX = w - capW

                // Leftward aura halo emanating from the power button
                val haloAlpha = when {
                    pressedVisual -> 0.85f
                    state == AssistantState.IDLE -> 0.20f + 0.08f * sin(phase)
                    else -> 0.65f + 0.20f * audioLevel
                }
                val haloCenter = Offset(w - capW * 0.4f, h * 0.5f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlowColor.copy(alpha = haloAlpha),
                            secondaryGlowColor.copy(alpha = haloAlpha * 0.45f),
                            Color.Transparent
                        ),
                        center = haloCenter,
                        radius = capH * 0.72f
                    ),
                    radius = capH * 0.72f,
                    center = haloCenter
                )

                // Hardware anodized key body (flush right, rounded left)
                val keyCorner = CornerRadius(capW * 0.5f, capW * 0.5f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2B3554),
                            Color(0xFF171D32),
                            Color(0xFF262F4D)
                        ),
                        startY = topY,
                        endY = topY + capH
                    ),
                    topLeft = Offset(leftX, topY),
                    size = androidx.compose.ui.geometry.Size(capW + 6.dp.toPx(), capH),
                    cornerRadius = keyCorner
                )

                // Animated luminous rim around the hardware key
                if (state == AssistantState.PROCESSING) {
                    withTransform({
                        rotate(degrees = orbitRotation, pivot = Offset(leftX + capW * 0.5f, h * 0.5f))
                    }) {
                        drawRoundRect(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    AuraCyan,
                                    AuraViolet,
                                    AuraMagenta,
                                    Color.Transparent,
                                    AuraCyan
                                ),
                                center = Offset(leftX + capW * 0.5f, h * 0.5f)
                            ),
                            topLeft = Offset(leftX, topY),
                            size = androidx.compose.ui.geometry.Size(capW + 4.dp.toPx(), capH),
                            cornerRadius = keyCorner,
                            style = Stroke(width = 2.8.dp.toPx())
                        )
                    }
                } else {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(primaryGlowColor, secondaryGlowColor, primaryGlowColor)
                        ),
                        topLeft = Offset(leftX, topY),
                        size = androidx.compose.ui.geometry.Size(capW + 4.dp.toPx(), capH),
                        cornerRadius = keyCorner,
                        alpha = if (state == AssistantState.IDLE && !pressedVisual) 0.45f else 0.95f,
                        style = Stroke(width = if (pressedVisual) 3.dp.toPx() else 2.dp.toPx())
                    )
                }

                // Inner vertical light core inside the power button
                val coreHeight = when (state) {
                    AssistantState.IDLE -> capH * 0.36f
                    AssistantState.LISTENING -> capH * (0.48f + 0.30f * audioLevel)
                    AssistantState.PROCESSING -> capH * 0.60f
                    AssistantState.SPEAKING -> capH * (0.50f + 0.18f * (0.5f + 0.5f * sin(phase * 3f)))
                }
                val coreX = leftX + capW * 0.42f
                val coreCenterY = h * 0.5f
                val coreShift = if (state == AssistantState.PROCESSING) sin(phase * 2f) * capH * 0.14f else 0f

                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            if (pressedVisual) Color.White else primaryGlowColor,
                            secondaryGlowColor,
                            Color.Transparent
                        )
                    ),
                    start = Offset(coreX, coreCenterY - coreHeight * 0.5f + coreShift),
                    end = Offset(coreX, coreCenterY + coreHeight * 0.5f + coreShift),
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun MiniPowerWaveform(
    audioLevel: Float,
    phase: Float,
    color: Color
) {
    val barCount = 4
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.height(14.dp)
    ) {
        for (i in 0 until barCount) {
            val wave = 0.35f + 0.65f * kotlin.math.abs(sin(phase * 2.2f + i * 0.9f))
            val heightFraction = (0.35f + (0.65f * wave * (0.45f + 0.55f * audioLevel))).coerceIn(0.25f, 1f)
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(14.dp * heightFraction)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
