package com.zoewave.probase.seacatz.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.zoewave.probase.seacatz.mobile.ui.components.ActivityStatusBadge
import com.zoewave.probase.seacatz.mobile.ui.components.OfficialWarningBanner
import com.zoewave.probase.seacatz.mobile.ui.components.ProvenancePill
import com.zoewave.probase.seacatz.mobile.ui.state.SeaCatzUiState
import com.zoewave.probase.seacatz.mobile.ui.theme.LocalSeaCatzColors
import com.zoewave.probase.seacatz.mobile.ui.theme.MonoSmallStyle
import com.seacatz.core.domain.model.ContributionRating

@Composable
fun BrainScreen(
    state: SeaCatzUiState,
    onNavigateSafety: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extended = LocalSeaCatzColors.current
    val report = state.brainReport
    val tzId = state.activeLocation?.timezoneId ?: "UTC"

    if (report == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.surface)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Evaluating SeaCatz Brain…", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Warning Gate Banner (never overridden by favorable score)
        report.activeWarnings.firstOrNull()?.let { warning ->
            item(key = "brain-warning-gate") {
                OfficialWarningBanner(
                    warning = warning,
                    timezoneId = tzId,
                    ctaLabel = "Safety",
                    subtitleOverride = "Active advisory · Separate from suitability",
                    onActionClick = onNavigateSafety,
                )
            }
        }

        // Brain Assessment Hero Card
        item(key = "brain-hero-card") {
            val alpha = if (state.snapshot?.isSampleData == true) 0.5f else 1.0f
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest.copy(alpha = alpha),
                border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = alpha)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).alpha(alpha),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = report.activity.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant,
                            )
                            Text(
                                text = report.headline,
                                style = MaterialTheme.typography.headlineLarge,
                                color = cs.onSurface,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        ActivityStatusBadge(state = report.assessmentState)
                    }

                    Text(
                        text = report.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )

                    // Mandatory Sand Safety Notice Box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extended.sand,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp),
                            )
                            Text(
                                text = report.safetyNotice,
                                style = MaterialTheme.typography.bodySmall,
                                color = extended.onSand,
                            )
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = cs.outlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = report.bestWindowLabel?.let { "Best window: $it" } ?: "Best window: None configured",
                            style = MonoSmallStyle,
                            color = cs.onSurfaceVariant,
                        )
                        Text(
                            text = "${report.freshSystemsCount}/${report.totalSystemsCount} fresh",
                            style = MonoSmallStyle,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Positive Drivers Card
        item(key = "positive-drivers") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.ThumbUp, contentDescription = null, tint = extended.favorable, modifier = Modifier.size(18.dp))
                        Text("Positive drivers", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    }
                    if (report.positiveDrivers.isEmpty()) {
                        Text(
                            text = "• No configured positive drivers met for current readings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    } else {
                        report.positiveDrivers.forEach { driver ->
                            Text("• $driver", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Limiting & Missing Drivers Card
        item(key = "limiting-drivers") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = extended.mixed, modifier = Modifier.size(18.dp))
                        Text("Limiting & missing", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                    }
                    if (report.limitingAndMissingDrivers.isEmpty()) {
                        Text(
                            text = "• No limiting metrics identified within configured thresholds.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    } else {
                        report.limitingAndMissingDrivers.forEach { driver ->
                            Text("• $driver", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Per-System Contribution Breakdown (All 7 Intelligence Systems)
        item(key = "per-system-header") {
            Text("Per-system contribution", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
        }

        items(report.perSystemContributions, key = { it.system.name }) { item ->
            val (bg, fg) = when (item.rating) {
                ContributionRating.PREFERRED,
                ContributionRating.MANAGEABLE,
                ContributionRating.CLEAR -> extended.favorableContainer to extended.onFavorableContainer
                ContributionRating.PARTIAL,
                ContributionRating.WATCH -> extended.mixedContainer to extended.onMixedContainer
                ContributionRating.LIMITING -> cs.errorContainer to cs.onErrorContainer
                ContributionRating.MISSING,
                ContributionRating.UNCONFIGURED -> cs.surfaceVariant to cs.onSurfaceVariant
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.surfaceContainerLowest,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(item.system.displayName, style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text(item.detailLine, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(8.dp))
                    ProvenancePill(label = item.ratingLabel, backgroundColor = bg, contentColor = fg)
                }
            }
        }

        // "Why am I seeing this?" Provenance Box
        item(key = "why-seeing-this") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(1.dp, cs.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("Why am I seeing this?", style = MaterialTheme.typography.labelLarge, color = cs.onSurface)
                    Text(
                        text = report.provenanceSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
