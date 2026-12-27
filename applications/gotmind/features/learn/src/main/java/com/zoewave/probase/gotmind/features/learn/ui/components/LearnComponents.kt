package com.zoewave.probase.gotmind.features.learn.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.zoewave.probase.gotmind.features.learn.R
import com.zoewave.probase.gotmind.model.learn.GotMindPillar

enum class LearnTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DISCOVER(
        route = "discover",
        labelRes = R.string.learn_nav_discover,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_discover"
    ),
    EXPLORE(
        route = "explore",
        labelRes = R.string.learn_nav_explore,
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_explore"
    ),
    PATHS(
        route = "paths",
        labelRes = R.string.learn_nav_paths,
        selectedIcon = Icons.Filled.Route,
        unselectedIcon = Icons.Outlined.Route,
        testTag = "nav_paths"
    ),
    SAVED(
        route = "saved",
        labelRes = R.string.learn_nav_saved,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_saved"
    ),
    PROFILE(
        route = "profile",
        labelRes = R.string.learn_nav_profile,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTag = "nav_profile"
    )
}

@Composable
fun GotMindHeader(
    activePillar: GotMindPillar,
    onSelectPillar: (GotMindPillar) -> Unit,
    onLogoClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClick = onLogoClick
                )
                .padding(end = 6.dp)
                .testTag("header_brand_logo"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoStories,
                    contentDescription = stringResource(R.string.learn_cd_app_logo),
                    tint = colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = stringResource(R.string.learn_brand_name),
                style = MaterialTheme.typography.titleLarge,
                color = colorScheme.onSurface
            )
        }

        // Games / Learn / Zen segmented pill switcher
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(colorScheme.surfaceContainer)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PillarSegment(
                label = stringResource(R.string.learn_tab_games),
                selected = activePillar == GotMindPillar.GAMES,
                onClick = { onSelectPillar(GotMindPillar.GAMES) },
                testTag = "pillar_games"
            )
            PillarSegment(
                label = stringResource(R.string.learn_tab_learn),
                selected = activePillar == GotMindPillar.LEARN,
                onClick = { onSelectPillar(GotMindPillar.LEARN) },
                testTag = "pillar_learn"
            )
            PillarSegment(
                label = stringResource(R.string.learn_tab_zen),
                selected = activePillar == GotMindPillar.ZEN,
                onClick = { onSelectPillar(GotMindPillar.ZEN) },
                testTag = "pillar_zen"
            )
        }
    }
}

@Composable
private fun PillarSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp),
                role = Role.Tab,
                onClick = onClick
            )
            .semantics { this.selected = selected }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (selected) {
                        Modifier.shadow(
                            elevation = 2.dp,
                            shape = CircleShape,
                            clip = false
                        )
                    } else Modifier
                )
                .clip(CircleShape)
                .background(
                    if (selected) colorScheme.surfaceContainerLowest
                    else colorScheme.surfaceContainer
                )
                .padding(
                    horizontal = if (selected) 14.dp else 10.dp,
                    vertical = 6.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LearnBottomBar(
    currentRoute: String?,
    onSelectTab: (LearnTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colorScheme.surfaceContainerLowest,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LearnTab.entries.forEach { tab ->
                    val isSelected = currentRoute == tab.route
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true),
                                role = Role.Tab,
                                onClick = { onSelectTab(tab) }
                            )
                            .semantics { selected = isSelected }
                            .padding(vertical = 8.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = stringResource(tab.labelRes),
                            tint = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** Artwork shipped in the APK, so launch lessons have images offline or if the CDN is down. */
private fun bundledArtwork(imageUrl: String): Int? = when {
    "img_learn_cosmos_path" in imageUrl -> R.drawable.img_learn_cosmos_path
    "img_learn_japanese_chado" in imageUrl -> R.drawable.img_learn_japanese_chado
    "img_learn_ocean_tides" in imageUrl -> R.drawable.img_learn_ocean_tides
    else -> null
}

@Composable
fun LearnCdnArtwork(
    imageUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    fallbackIcon: ImageVector = Icons.Outlined.MenuBook
) {
    val context = LocalContext.current
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF6EE7B7),
                    Color(0xFF3B82F6)
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.32f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = Color(0xFF064E3B),
                modifier = Modifier.size(30.dp)
            )
        }
        if (imageUrl.isNotBlank()) {
            val request = remember(imageUrl, context) {
                ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build()
            }
            val bundled = bundledArtwork(imageUrl)?.let { painterResource(it) }
            AsyncImage(
                model = request,
                placeholder = bundled,
                error = bundled,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}
