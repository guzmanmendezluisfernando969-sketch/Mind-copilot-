package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SettingsVoice
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.assistant.AssistantUiState
import com.example.assistant.model.AssistantAction
import com.example.assistant.model.AssistantActionType
import com.example.assistant.model.AssistantState
import com.example.assistant.model.ChatMessage
import com.example.ui.components.AppleIntelligenceEdgeGlow
import com.example.ui.components.SidePowerButtonDock
import com.example.ui.theme.AuraAmber
import com.example.ui.theme.AuraBlue
import com.example.ui.theme.AuraCoral
import com.example.ui.theme.AuraCyan
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraMagenta
import com.example.ui.theme.AuraMint
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraViolet
import com.example.ui.theme.ElevatedGlassSurface
import com.example.ui.theme.GlassCardSurface
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.PureMist
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.VoidBlack
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraAssistantScreen(
    uiState: AssistantUiState,
    onPowerButtonActivate: () -> Unit,
    onMicActivate: () -> Unit,
    onSubmitText: (String) -> Unit,
    onToggleVoiceReply: () -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onOpenDigitalAssistantSetup: () -> Unit,
    onOpenSystemVoiceSettings: () -> Unit,
    onExecuteAction: (AssistantAction) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showAssistantSheet by remember { mutableStateOf(false) }

    val surgeAnim = remember { Animatable(0f) }
    val externalPulseAnim = remember { Animatable(0f) }
    var rootHeightPx by remember { mutableFloatStateOf(1f) }
    var powerCenterFractionY by remember { mutableFloatStateOf(0.44f) }

    LaunchedEffect(uiState.powerSurgeCounter) {
        if (uiState.powerSurgeCounter > 0) {
            surgeAnim.snapTo(0.01f)
            externalPulseAnim.snapTo(1f)
            surgeAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
            surgeAnim.snapTo(0f)
            externalPulseAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 260)
            )
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .onGloballyPositioned { coords ->
                if (coords.size.height > 0) {
                    rootHeightPx = coords.size.height.toFloat()
                }
            }
    ) {
        // Atmospheric ambient backdrop
        AmbientBackdrop(state = uiState.assistantState)

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                AssistantTopBar(
                    state = uiState.assistantState,
                    isVoiceReplyEnabled = uiState.isVoiceReplyEnabled,
                    isDefaultAssistant = uiState.isDefaultAssistant,
                    hasMessages = uiState.messages.isNotEmpty(),
                    onToggleVoiceReply = onToggleVoiceReply,
                    onOpenAssistantSettings = { showAssistantSheet = true },
                    onClearChat = onClearChat
                )
            }
        ) { innerPadding ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .imePadding()
            ) {
                // Digital Assistant Setup Banner when not yet default assistant
                AnimatedVisibility(
                    visible = !uiState.isDefaultAssistant,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    DigitalAssistantBanner(
                        onConfigureClick = onOpenDigitalAssistantSetup,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                // Mic permission prompt banner when needed
                AnimatedVisibility(
                    visible = !uiState.hasMicPermission,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    MicPermissionBanner(
                        onGrantClick = onRequestMicPermission,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                // Main stage: Hero Orb or Conversation stream
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 620.dp)
                        .fillMaxWidth()
                ) {
                    if (uiState.messages.isEmpty()) {
                        EmptyAssistantStage(
                            state = uiState.assistantState,
                            audioLevel = uiState.audioLevel,
                            onSuggestionClick = onSubmitText,
                            onOrbClick = onPowerButtonActivate,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                                .padding(end = 36.dp)
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 52.dp,
                                top = 12.dp,
                                bottom = 20.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(
                                items = uiState.messages,
                                key = { it.id }
                            ) { message ->
                                MessageBubble(
                                    message = message,
                                    onExecuteAction = onExecuteAction
                                )
                            }
                        }
                    }
                }

                // Live transcript / processing indicator
                AnimatedVisibility(
                    visible = uiState.assistantState == AssistantState.LISTENING ||
                        uiState.assistantState == AssistantState.PROCESSING ||
                        uiState.assistantState == AssistantState.SPEAKING,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    LiveStateStrip(
                        state = uiState.assistantState,
                        liveTranscript = uiState.liveTranscript,
                        audioLevel = uiState.audioLevel,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                // Transparent Error Surface
                AnimatedVisibility(
                    visible = uiState.errorMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    uiState.errorMessage?.let { errorMsg ->
                        ErrorNoticeCard(
                            message = errorMsg,
                            onDismiss = onDismissError,
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }

                // Bottom Voice & Text Dock
                BottomCommandDock(
                    inputText = inputText,
                    onInputChange = { inputText = it },
                    assistantState = uiState.assistantState,
                    onSendText = {
                        val trimmed = inputText.trim()
                        if (trimmed.isNotEmpty()) {
                            onSubmitText(trimmed)
                            inputText = ""
                        }
                    },
                    onMicClick = {
                        if (!uiState.hasMicPermission) {
                            onRequestMicPermission()
                        } else {
                            onMicActivate()
                        }
                    },
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        // Full-screen Apple Intelligence fluid border glow overlay
        AppleIntelligenceEdgeGlow(
            state = uiState.assistantState,
            audioLevel = uiState.audioLevel,
            powerButtonOriginFractionY = powerCenterFractionY,
            surgeProgress = surgeAnim.value,
            modifier = Modifier.fillMaxSize()
        )

        // Interactive right-edge Side Power Button Dock
        SidePowerButtonDock(
            state = uiState.assistantState,
            audioLevel = uiState.audioLevel,
            externalPressPulse = externalPulseAnim.value,
            onActivate = {
                if (!uiState.hasMicPermission && uiState.assistantState == AssistantState.IDLE) {
                    onRequestMicPermission()
                } else {
                    onPowerButtonActivate()
                }
            },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .onGloballyPositioned { coords ->
                    val centerY = coords.positionInRoot().y + coords.size.height * 0.5f
                    if (rootHeightPx > 1f) {
                        powerCenterFractionY = (centerY / rootHeightPx).coerceIn(0.15f, 0.85f)
                    }
                }
        )
    }

    if (showAssistantSheet) {
        DigitalAssistantBottomSheet(
            isDefaultAssistant = uiState.isDefaultAssistant,
            onDismiss = { showAssistantSheet = false },
            onSetDefaultAssistant = {
                showAssistantSheet = false
                onOpenDigitalAssistantSetup()
            },
            onOpenVoiceSettings = {
                showAssistantSheet = false
                onOpenSystemVoiceSettings()
            }
        )
    }
}

@Composable
private fun AmbientBackdrop(state: AssistantState) {
    val glowAlpha by animateFloatAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> 0.14f
            AssistantState.LISTENING -> 0.30f
            AssistantState.PROCESSING -> 0.34f
            AssistantState.SPEAKING -> 0.28f
        },
        animationSpec = tween(500),
        label = "ambient_alpha"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = VoidBlack)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AuraViolet.copy(alpha = glowAlpha),
                    AuraBlue.copy(alpha = glowAlpha * 0.45f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.35f),
                radius = size.minDimension * 0.75f
            ),
            radius = size.minDimension * 0.75f,
            center = Offset(size.width * 0.5f, size.height * 0.35f)
        )
    }
}

@Composable
private fun AssistantTopBar(
    state: AssistantState,
    isVoiceReplyEnabled: Boolean,
    isDefaultAssistant: Boolean,
    hasMessages: Boolean,
    onToggleVoiceReply: () -> Unit,
    onOpenAssistantSettings: () -> Unit,
    onClearChat: () -> Unit
) {
    val statusColor by animateColorAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> SoftSlate
            AssistantState.LISTENING -> AuraCyan
            AssistantState.PROCESSING -> AuraViolet
            AssistantState.SPEAKING -> AuraCoral
        },
        label = "topbar_status_color"
    )
    val statusLabel = when (state) {
        AssistantState.IDLE -> stringResource(R.string.state_idle)
        AssistantState.LISTENING -> stringResource(R.string.state_listening)
        AssistantState.PROCESSING -> stringResource(R.string.state_processing)
        AssistantState.SPEAKING -> stringResource(R.string.state_speaking)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(AuraCyan, AuraViolet, AuraMagenta))
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = PureMist,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = PureMist
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isDefaultAssistant && state == AssistantState.IDLE) {
                            "Asistente digital • $statusLabel"
                        } else {
                            statusLabel
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleVoiceReply,
                modifier = Modifier.testTag("tts_toggle_button")
            ) {
                Icon(
                    imageVector = if (isVoiceReplyEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = stringResource(
                        if (isVoiceReplyEnabled) R.string.tts_toggle_on_cd else R.string.tts_toggle_off_cd
                    ),
                    tint = if (isVoiceReplyEnabled) AuraCyan else SoftSlate,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onOpenAssistantSettings,
                modifier = Modifier.testTag("assistant_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.SettingsVoice,
                    contentDescription = stringResource(R.string.assistant_settings_cd),
                    tint = if (isDefaultAssistant) AuraMint else PureMist,
                    modifier = Modifier.size(22.dp)
                )
            }

            if (hasMessages) {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = stringResource(R.string.clear_chat_cd),
                        tint = SoftSlate,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitalAssistantBanner(
    onConfigureClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassCardSurface.copy(alpha = 0.85f),
        modifier = modifier.border(1.dp, AuraOutline, RoundedCornerShape(18.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SettingsVoice,
                    contentDescription = null,
                    tint = AuraCyan,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.assistant_role_inactive),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureMist,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onConfigureClick,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("configure_assistant_button")
            ) {
                Text(
                    text = stringResource(R.string.assistant_role_action),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun MicPermissionBanner(
    onGrantClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedGlassSurface.copy(alpha = 0.9f),
        modifier = modifier.border(1.dp, AuraAmber.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = AuraAmber,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.mic_permission_needed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureMist
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onGrantClick,
                colors = ButtonDefaults.buttonColors(containerColor = AuraCyan, contentColor = VoidBlack),
                modifier = Modifier.testTag("grant_mic_permission_button")
            ) {
                Text(
                    text = stringResource(R.string.mic_permission_grant),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyAssistantStage(
    state: AssistantState,
    audioLevel: Float,
    onSuggestionClick: (String) -> Unit,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val suggestions = remember {
        listOf(
            "Pon una alarma a las 7:00",
            "Temporizador de 5 minutos",
            "¿Qué ideas tienes para cenar hoy?",
            "Abre ajustes de Wi-Fi"
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        InteractiveAuraOrb(
            state = state,
            audioLevel = audioLevel,
            onClick = onOrbClick,
            modifier = Modifier.size(168.dp)
        )

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = stringResource(R.string.empty_hero_title),
            style = MaterialTheme.typography.headlineMedium,
            color = PureMist,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.empty_hero_body),
            style = MaterialTheme.typography.bodyMedium,
            color = SoftSlate,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            suggestions.forEach { prompt ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = GlassCardSurface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, AuraOutline, RoundedCornerShape(50))
                        .clickable { onSuggestionClick(prompt) }
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        color = PureMist,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveAuraOrb(
    state: AssistantState,
    audioLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb_anim")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_pulse"
    )

    val scale by animateFloatAsState(
        targetValue = when (state) {
            AssistantState.IDLE -> 1f
            AssistantState.LISTENING -> 1.08f + audioLevel * 0.16f
            AssistantState.PROCESSING -> 1.04f
            AssistantState.SPEAKING -> 1.06f + 0.05f * sin(pulse * 3f)
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "orb_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("aura_center_orb")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * 0.34f * scale
            val center = Offset(size.width * 0.5f, size.height * 0.5f)

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuraCyan.copy(alpha = if (state == AssistantState.IDLE) 0.25f else 0.48f),
                        AuraViolet.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.55f
                ),
                radius = radius * 1.55f,
                center = center
            )

            // Rotating iridescent rings
            withTransform({
                rotate(degrees = rotation, pivot = center)
            }) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            AuraCyan,
                            AuraBlue,
                            AuraViolet,
                            AuraMagenta,
                            AuraCoral,
                            AuraCyan
                        ),
                        center = center
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
            }

            withTransform({
                rotate(degrees = -rotation * 1.3f, pivot = center)
            }) {
                val waveOffset = sin(pulse) * 4.dp.toPx()
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            AuraMagenta.copy(alpha = 0.7f),
                            AuraAmber.copy(alpha = 0.6f),
                            AuraCyan.copy(alpha = 0.8f),
                            AuraMagenta.copy(alpha = 0.7f)
                        ),
                        center = center
                    ),
                    radius = radius * 0.84f + waveOffset,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            // Glass core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PureMist.copy(alpha = 0.22f),
                        AuraViolet.copy(alpha = 0.35f),
                        MidnightSurface.copy(alpha = 0.92f)
                    ),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                    radius = radius * 0.9f
                ),
                radius = radius * 0.76f,
                center = center
            )
        }

        Icon(
            imageVector = when (state) {
                AssistantState.LISTENING -> Icons.Rounded.Mic
                AssistantState.PROCESSING -> Icons.Rounded.AutoAwesome
                AssistantState.SPEAKING -> Icons.AutoMirrored.Rounded.VolumeUp
                AssistantState.IDLE -> Icons.Rounded.Mic
            },
            contentDescription = stringResource(R.string.mic_button_cd),
            tint = PureMist,
            modifier = Modifier.size(32.dp)
        )
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    onExecuteAction: (AssistantAction) -> Unit
) {
    Column(
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        val bubbleShape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (message.isUser) 20.dp else 6.dp,
            bottomEnd = if (message.isUser) 6.dp else 20.dp
        )
        val containerBrush = if (message.isUser) {
            Brush.linearGradient(
                listOf(
                    AuraBlue.copy(alpha = 0.38f),
                    AuraViolet.copy(alpha = 0.38f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    GlassCardSurface.copy(alpha = 0.92f),
                    ElevatedGlassSurface.copy(alpha = 0.88f)
                )
            )
        }

        Box(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .clip(bubbleShape)
                .background(containerBrush)
                .border(
                    width = 1.dp,
                    color = if (message.isUser) AuraCyan.copy(alpha = 0.35f) else AuraOutline,
                    shape = bubbleShape
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column {
                if (!message.isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = AuraCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Aura Voz",
                            style = MaterialTheme.typography.labelSmall,
                            color = AuraCyan
                        )
                    }
                }
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = PureMist
                )

                message.action?.let { action ->
                    Spacer(modifier = Modifier.height(10.dp))
                    ActionExecutionChip(
                        action = action,
                        onClick = { onExecuteAction(action) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionExecutionChip(
    action: AssistantAction,
    onClick: () -> Unit
) {
    val icon = when (action.type) {
        AssistantActionType.SET_ALARM -> Icons.Rounded.Alarm
        AssistantActionType.SET_TIMER -> Icons.Rounded.Timer
        AssistantActionType.WEB_SEARCH -> Icons.Rounded.Search
        AssistantActionType.OPEN_URL -> Icons.Rounded.OpenInNew
        AssistantActionType.DIAL_PHONE -> Icons.Rounded.Call
        AssistantActionType.SEND_MESSAGE -> Icons.Rounded.Sms
        AssistantActionType.CALENDAR_EVENT -> Icons.Rounded.CalendarToday
        AssistantActionType.DEVICE_SETTINGS -> Icons.Rounded.Settings
        AssistantActionType.CONVERSATION -> Icons.Rounded.AutoAwesome
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VoidBlack.copy(alpha = 0.55f),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, AuraCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AuraCyan,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = action.label,
                style = MaterialTheme.typography.labelLarge,
                color = PureMist,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (action.executed) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Ejecutado",
                    tint = AuraMint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LiveStateStrip(
    state: AssistantState,
    liveTranscript: String,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val label = when {
        state == AssistantState.LISTENING && liveTranscript.isNotBlank() -> liveTranscript
        state == AssistantState.LISTENING -> "Escuchando tu voz…"
        state == AssistantState.PROCESSING -> "Procesando orden con inteligencia natural…"
        state == AssistantState.SPEAKING -> "Respondiendo en voz alta…"
        else -> ""
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedGlassSurface.copy(alpha = 0.9f),
        modifier = modifier.border(
            width = 1.dp,
            brush = Brush.horizontalGradient(listOf(AuraCyan, AuraViolet, AuraMagenta)),
            shape = RoundedCornerShape(18.dp)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            AudioSpectrumBars(
                active = state != AssistantState.IDLE,
                audioLevel = audioLevel,
                isProcessing = state == AssistantState.PROCESSING
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = PureMist,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AudioSpectrumBars(
    active: Boolean,
    audioLevel: Float,
    isProcessing: Boolean
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spectrum_bars")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spectrum_phase"
    )
    val colors = listOf(AuraCyan, AuraBlue, AuraViolet, AuraMagenta, AuraCoral)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier.height(20.dp)
    ) {
        colors.forEachIndexed { idx, color ->
            val wave = kotlin.math.abs(sin(phase * 1.8f + idx * 0.85f))
            val amp = when {
                !active -> 0.25f
                isProcessing -> 0.35f + 0.65f * wave
                else -> (0.28f + 0.72f * wave * (0.4f + 0.6f * audioLevel)).coerceIn(0.25f, 1f)
            }
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(20.dp * amp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun ErrorNoticeCard(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedGlassSurface.copy(alpha = 0.94f),
        modifier = modifier.border(1.dp, AuraError.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = AuraError,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = PureMist,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar aviso",
                    tint = SoftSlate,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomCommandDock(
    inputText: String,
    onInputChange: (String) -> Unit,
    assistantState: AssistantState,
    onSendText: () -> Unit,
    onMicClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = assistantState == AssistantState.LISTENING

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = GlassCardSurface.copy(alpha = 0.92f),
        modifier = modifier.border(
            width = 1.dp,
            brush = if (isListening) {
                Brush.horizontalGradient(listOf(AuraCyan, AuraMagenta))
            } else {
                Brush.horizontalGradient(listOf(AuraOutline, AuraOutline))
            },
            shape = RoundedCornerShape(28.dp)
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            TextField(
                value = inputText,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.input_placeholder),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftSlate
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendText() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = PureMist,
                    unfocusedTextColor = PureMist,
                    cursorColor = AuraCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("command_text_input")
            )

            if (inputText.isNotBlank()) {
                IconButton(
                    onClick = onSendText,
                    modifier = Modifier.testTag("send_command_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.send_button_cd),
                        tint = AuraCyan,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Primary Mic Activation Button (>= 48.dp touch target)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (isListening) listOf(AuraCoral, AuraMagenta)
                            else listOf(AuraCyan, AuraViolet)
                        )
                    )
                    .clickable(onClick = onMicClick)
                    .testTag("mic_activate_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = stringResource(R.string.mic_button_cd),
                    tint = PureMist,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DigitalAssistantBottomSheet(
    isDefaultAssistant: Boolean,
    onDismiss: () -> Unit,
    onSetDefaultAssistant: () -> Unit,
    onOpenVoiceSettings: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightSurface,
        contentColor = PureMist
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.SettingsVoice,
                    contentDescription = null,
                    tint = if (isDefaultAssistant) AuraMint else AuraCyan,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Asistente digital de Android",
                    style = MaterialTheme.typography.titleLarge,
                    color = PureMist
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isDefaultAssistant) {
                    "Aura Voz ya está configurado como tu asistente digital predeterminado. Puedes invocarlo manteniendo pulsado el botón lateral de encendido del dispositivo o deslizando desde una esquina."
                } else {
                    "Registra Aura Voz como tu aplicación de asistente digital predeterminada para abrirlo directamente al mantener pulsado el botón lateral de encendido."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = SoftSlate
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (!isDefaultAssistant) {
                Button(
                    onClick = onSetDefaultAssistant,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AuraCyan,
                        contentColor = VoidBlack
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheet_set_default_assistant_btn")
                ) {
                    Text(
                        text = "Establecer como asistente predeterminado",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            TextButton(
                onClick = onOpenVoiceSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sheet_system_voice_settings_btn")
            ) {
                Text(
                    text = "Abrir ajustes del sistema de entrada de voz",
                    style = MaterialTheme.typography.labelLarge,
                    color = AuraCyan
                )
            }
        }
    }
}
