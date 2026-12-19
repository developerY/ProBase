package com.zoewave.probase.gotmind.features.tea.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.zoewave.probase.gotmind.features.tea.R
import com.zoewave.probase.gotmind.model.RitualStage
import com.zoewave.probase.gotmind.features.tea.ui.TeaUiState
import com.zoewave.probase.gotmind.features.tea.ui.components.TeaPillButton
import com.zoewave.probase.gotmind.features.tea.ui.components.TeaTopBar

@Composable
fun TeaRitualSessionScreen(
    uiState: TeaUiState,
    onBackClick: () -> Unit,
    onReturnHome: () -> Unit,
    onToggleChime: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMicroStep: (Int, Int) -> Unit,
    onPrevStep: () -> Unit,
    onNextStep: () -> Unit,
    onRepeatRitual: () -> Unit,
) {
    val headerProgress = if (uiState.isSessionComplete) {
        stringResource(R.string.tea_step_progress_complete)
    } else {
        stringResource(R.string.tea_step_progress_format, uiState.sessionStepIndex + 1, uiState.stages.size)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                TeaTopBar(
                    title = headerProgress,
                    subtitle = uiState.sessionTitle,
                    onBackClick = onBackClick,
                    trailingIcon = if (uiState.chimeEnabled) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Rounded.NotificationsOff
                    },
                    trailingContentDescription = stringResource(
                        if (uiState.chimeEnabled) R.string.tea_cd_chime_on else R.string.tea_cd_chime_off,
                    ),
                    trailingActive = uiState.chimeEnabled,
                    trailingTestTag = "chime_toggle_button",
                    onTrailingClick = onToggleChime,
                )

                // Scrollable center body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(top = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    // 4-Segment Progress Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        uiState.stages.indices.forEach { idx ->
                            val filled = idx <= uiState.sessionStepIndex
                            val barColor by animateColorAsState(
                                targetValue = if (filled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                animationSpec = tween(220),
                                label = "progress_segment_$idx",
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(barColor),
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = uiState.isSessionComplete,
                        transitionSpec = {
                            fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                        },
                        label = "session_state_transition",
                    ) { isComplete ->
                        if (isComplete) {
                            RitualCompleteCard(
                                sessionTitle = uiState.sessionTitle,
                                totalMinutes = uiState.sessionTotalMinutes,
                                completedCount = uiState.completedRitualsCount,
                                onReturnHome = onReturnHome,
                                onRepeatRitual = onRepeatRitual,
                            )
                        } else {
                            ActiveSessionStageContent(
                                stage = uiState.currentSessionStage,
                                seasonWaterTemp = uiState.activeSessionSeason?.waterTempCelsius,
                                formattedTime = uiState.formattedRemainingTime,
                                isTimerRunning = uiState.isTimerRunning,
                                remainingSeconds = uiState.remainingSeconds,
                                totalSeconds = uiState.totalStageSeconds,
                                checkedMicroSteps = uiState.checkedMicroSteps,
                                onToggleTimer = onToggleTimer,
                                onResetTimer = onResetTimer,
                                onToggleMicroStep = onToggleMicroStep,
                            )
                        }
                    }
                }

                // Bottom Step Controls (hidden when complete)
                if (!uiState.isSessionComplete) {
                    val isLast = uiState.sessionStepIndex == uiState.stages.lastIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 8.dp, bottom = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        TeaPillButton(
                            text = stringResource(R.string.tea_action_previous),
                            onClick = onPrevStep,
                            enabled = uiState.sessionStepIndex > 0,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            leadingIcon = Icons.AutoMirrored.Rounded.ArrowBack,
                            modifier = Modifier.weight(1f),
                            testTag = "session_prev_button",
                        )
                        TeaPillButton(
                            text = stringResource(
                                if (isLast) R.string.tea_action_finish_ritual else R.string.tea_action_next_step,
                            ),
                            onClick = onNextStep,
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            trailingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                            modifier = Modifier.weight(1f),
                            testTag = "session_next_button",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveSessionStageContent(
    stage: RitualStage,
    seasonWaterTemp: Int?,
    formattedTime: String,
    isTimerRunning: Boolean,
    remainingSeconds: Int,
    totalSeconds: Int,
    checkedMicroSteps: Set<String>,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onToggleMicroStep: (Int, Int) -> Unit,
) {
    val targetProgress = if (totalSeconds > 0) {
        (totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()
    } else {
        0f
    }
    val smoothProgress by animateFloatAsState(
        targetValue = targetProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350),
        label = "timer_progress",
    )

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
        },
        label = "active_stage_transition",
    ) { currentStage ->
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = currentStage.principleLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }

                    // Interactive Timer Pill + Reset icon
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(CircleShape)
                                .testTag("session_timer_toggle")
                                .clickable(role = Role.Button, onClick = onToggleTimer),
                            shape = CircleShape,
                            color = if (isTimerRunning) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            contentColor = if (isTimerRunning) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isTimerRunning) R.string.tea_cd_timer_pause else R.string.tea_cd_timer_resume,
                                    ),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = formattedTime,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                                )
                            }
                        }

                        if (remainingSeconds < totalSeconds) {
                            IconButton(
                                onClick = onResetTimer,
                                modifier = Modifier.testTag("session_timer_reset"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.tea_cd_timer_reset),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                if (isTimerRunning || remainingSeconds < totalSeconds) {
                    LinearProgressIndicator(
                        progress = { smoothProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        strokeCap = StrokeCap.Round,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = currentStage.sessionTitle,
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                val displayLead = if (seasonWaterTemp != null && currentStage.index == 1) {
                    currentStage.sessionLead.replace("80°C", "${seasonWaterTemp}°C")
                } else {
                    currentStage.sessionLead
                }
                Text(
                    text = displayLead,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Detailed Micro-Actions Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.tea_section_follow_step_by_step).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(
                                if (isTimerRunning) R.string.tea_action_tap_to_pause else R.string.tea_action_tap_to_start,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    currentStage.microSteps.forEachIndexed { idx, rawStepText ->
                        val stepText = if (seasonWaterTemp != null && currentStage.index == 2) {
                            rawStepText.replace("80°C", "${seasonWaterTemp}°C")
                        } else {
                            rawStepText
                        }
                        val isChecked = "${currentStage.index}:$idx" in checkedMicroSteps
                        MicroStepRow(
                            number = idx + 1,
                            text = stepText,
                            isChecked = isChecked,
                            onClick = { onToggleMicroStep(currentStage.index, idx) },
                        )
                    }
                }
            }

            // Breathing & Posture Cue
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = stringResource(R.string.tea_cd_breath_cue),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Text(
                        text = currentStage.breathCue,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun MicroStepRow(
    number: Int,
    text: String,
    isChecked: Boolean,
    onClick: () -> Unit,
) {
    val circleColor by animateColorAsState(
        targetValue = if (isChecked) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(150),
        label = "micro_step_circle",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center,
        ) {
            if (isChecked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            } else {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
            ),
            color = if (isChecked) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun RitualCompleteCard(
    sessionTitle: String,
    totalMinutes: Int,
    completedCount: Int,
    onReturnHome: () -> Unit,
    onRepeatRitual: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = stringResource(R.string.tea_cd_completed_icon),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp),
                )
            }

            Text(
                text = stringResource(R.string.tea_ritual_complete_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(
                    R.string.tea_ritual_complete_total_format,
                    "$sessionTitle · $totalMinutes min",
                    completedCount,
                ),
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )

            Text(
                text = stringResource(R.string.tea_ritual_complete_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TeaPillButton(
                    text = stringResource(R.string.tea_action_return_home),
                    onClick = onReturnHome,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "complete_return_home_button",
                )
                TeaPillButton(
                    text = stringResource(R.string.tea_action_repeat_ritual),
                    onClick = onRepeatRitual,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "complete_repeat_button",
                )
            }
        }
    }
}
