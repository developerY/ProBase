package com.zoewave.probase.gotmind.features.tea.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.zoewave.probase.gotmind.features.tea.R
import com.zoewave.probase.gotmind.model.TeaContentRepository
import com.zoewave.probase.gotmind.model.UtensilItem
import com.zoewave.probase.gotmind.features.tea.ui.TeaUiState
import com.zoewave.probase.gotmind.features.tea.ui.components.TeaHeroCard
import com.zoewave.probase.gotmind.features.tea.ui.components.TeaPillButton
import com.zoewave.probase.gotmind.features.tea.ui.components.TeaTopBar

@Composable
fun TeaUtensilsGuideScreen(
    uiState: TeaUiState,
    onBackClick: () -> Unit,
    onSetServings: (Int) -> Unit,
    onToggleUtensil: (String) -> Unit,
    onBeginRitual: () -> Unit,
) {
    val servings = uiState.utensilServings
    val matchaGrams = 2 * servings
    val waterMl = 70 * servings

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
                    title = stringResource(R.string.tea_screen_title_utensils),
                    onBackClick = onBackClick,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    // Hero Flat-lay
                    TeaHeroCard(
                        imageRes = R.drawable.img_tea_utensils_flatlay,
                        imageContentDescription = stringResource(R.string.tea_cd_utensils_hero),
                    ) {
                        Text(
                            text = stringResource(R.string.tea_utensils_hero_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.tea_utensils_hero_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Ratios Summary + subtle 1/2 bowl selector
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RatioStatCard(
                                value = "${matchaGrams}g",
                                label = stringResource(R.string.tea_ratio_matcha_label),
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            RatioStatCard(
                                value = "${waterMl}ml",
                                label = stringResource(R.string.tea_ratio_water_label),
                                valueColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            RatioStatCard(
                                value = stringResource(R.string.tea_ratio_heat_value),
                                label = stringResource(R.string.tea_ratio_heat_label),
                                valueColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ServingChip(
                                label = stringResource(R.string.tea_action_serving_one),
                                isSelected = servings == 1,
                                testTag = "serving_chip_1",
                                onClick = { onSetServings(1) },
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            ServingChip(
                                label = stringResource(R.string.tea_action_serving_two),
                                isSelected = servings == 2,
                                testTag = "serving_chip_2",
                                onClick = { onSetServings(2) },
                            )
                        }
                    }

                    // Utensils List
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.tea_section_essential_vessels),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        TeaContentRepository.utensils.forEach { utensil ->
                            val badgeText = if (utensil.id == "chashaku" && servings == 2) {
                                "4 scoops"
                            } else {
                                utensil.badge
                            }
                            UtensilCard(
                                utensil = utensil,
                                badgeText = badgeText,
                                isExpanded = uiState.expandedUtensilId == utensil.id,
                                onClick = { onToggleUtensil(utensil.id) },
                            )
                        }
                    }

                    // Action CTA
                    TeaPillButton(
                        text = stringResource(R.string.tea_action_begin_twelve_min),
                        onClick = onBeginRitual,
                        leadingIcon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "utensils_begin_ritual_button",
                    )
                }
            }
        }
    }
}

@Composable
private fun RatioStatCard(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                color = valueColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ServingChip(
    label: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.surfaceVariant
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = tween(150),
        label = "serving_chip_bg",
    )
    Surface(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .testTag(testTag)
            .semantics { selected = isSelected }
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = CircleShape,
        color = bgColor,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

@Composable
private fun UtensilCard(
    utensil: UtensilItem,
    badgeText: String,
    isExpanded: Boolean,
    onClick: () -> Unit,
) {
    val badgeColor = when (utensil.id) {
        "chashaku" -> MaterialTheme.colorScheme.secondary
        "natsume" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .testTag("utensil_card_${utensil.id}")
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = utensil.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace),
                        color = badgeColor,
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = utensil.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AnimatedVisibility(visible = isExpanded) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.tea_utensil_care_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = utensil.careNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
