package com.zoewave.probase.gotmind.features.tea.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zoewave.probase.gotmind.features.tea.R
import com.zoewave.probase.gotmind.model.SeasonIconType
import com.zoewave.probase.gotmind.model.SeasonalRitual
import com.zoewave.probase.gotmind.model.TeaContentRepository
import com.zoewave.probase.gotmind.features.tea.ui.TeaUiState
import com.zoewave.probase.gotmind.features.tea.ui.components.TeaHeroCard
import com.zoewave.probase.gotmind.features.tea.ui.components.TeaPillButton
import com.zoewave.probase.gotmind.features.tea.ui.components.TeaTopBar

@Composable
fun SeasonalRitualsScreen(
    uiState: TeaUiState,
    onBackClick: () -> Unit,
    onSelectSeason: (String) -> Unit,
    onBeginSeasonalRitual: (String) -> Unit,
) {
    val selectedSeason = uiState.selectedSeason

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
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                TeaTopBar(
                    title = stringResource(R.string.tea_screen_title_seasonal),
                    onBackClick = onBackClick,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    // Hero Artwork
                    TeaHeroCard(
                        imageRes = R.drawable.img_tea_seasons_still_life,
                        imageContentDescription = stringResource(R.string.tea_cd_seasonal_hero),
                    ) {
                        Text(
                            text = stringResource(R.string.tea_seasonal_eyebrow).uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.tea_seasonal_hero_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.tea_seasonal_hero_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Four Seasons Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        uiState.seasons.forEach { season ->
                            SeasonOptionCard(
                                season = season,
                                isSelected = season.id == selectedSeason.id,
                                onClick = { onSelectSeason(season.id) },
                            )
                        }
                    }

                    // Selected Season Preview & Launch
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            AnimatedContent(
                                targetState = selectedSeason,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(220)) togetherWith
                                        fadeOut(animationSpec = tween(150))
                                },
                                label = "season_preview_transition",
                            ) { season ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = season.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                        Text(
                                            text = "${season.waterTempCelsius}°C · ${season.durationLabel}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                    Text(
                                        text = season.subtitle,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                    Text(
                                        text = season.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                    )
                                    Text(
                                        text = season.vesselNote,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }

                            TeaPillButton(
                                text = stringResource(R.string.tea_action_begin_seasonal),
                                onClick = { onBeginSeasonalRitual(selectedSeason.id) },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                contentColor = MaterialTheme.colorScheme.primary,
                                leadingIcon = Icons.Rounded.PlayArrow,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "begin_seasonal_ritual_button",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SeasonOptionCard(
    season: SeasonalRitual,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val cardColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = tween(durationMillis = 150),
        label = "season_card_bg",
    )

    val iconBgColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        season.id == "autumn" -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainer
    }
    val iconTint = when {
        isSelected -> MaterialTheme.colorScheme.onPrimary
        season.id == "autumn" -> MaterialTheme.colorScheme.onSecondaryContainer
        season.useSecondaryAccent -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.primary
    }

    val durationColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(24.dp))
            .testTag("season_card_${season.id}")
            .semantics { selected = isSelected }
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBgColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = season.iconType.toVector(),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = season.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = season.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = season.durationLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                color = durationColor,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }
}

private fun SeasonIconType.toVector(): ImageVector = when (this) {
    SeasonIconType.SPRING -> Icons.Rounded.LocalFlorist
    SeasonIconType.SUMMER -> Icons.Rounded.WbSunny
    SeasonIconType.AUTUMN -> Icons.Rounded.Eco
    SeasonIconType.WINTER -> Icons.Rounded.AcUnit
}
