package com.zoewave.probase.gotmind.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.gotmind.mobile.R

private data class GotMindHomeColors(
    val canvasBg: Color,
    val brandCircleBg: Color,
    val brandCircleIcon: Color,
    val gamesCardBg: Color,
    val gamesCardBorder: Color,
    val gamesIconBg: Color,
    val gamesIconTint: Color,
    val gamesSubtitleText: Color,
    val learnCardBg: Color,
    val learnCardBorder: Color,
    val learnIconBg: Color,
    val learnIconTint: Color,
    val learnSubtitleText: Color,
    val zenCardBg: Color,
    val zenCardBorder: Color,
    val zenIconBg: Color,
    val zenIconTint: Color,
    val zenSubtitleText: Color,
    val infoCardBg: Color,
    val primaryInk: Color,
    val secondaryText: Color
)

@Composable
private fun getHomeColors(): GotMindHomeColors {
    val isDark = isSystemInDarkTheme()
    return if (isDark) {
        GotMindHomeColors(
            canvasBg = MaterialTheme.colorScheme.background,
            brandCircleBg = Color(0xFF15803D),
            brandCircleIcon = Color(0xFFE8F5E9),
            gamesCardBg = Color(0xFF2A1B0E),
            gamesCardBorder = Color(0xFF4A2A0C),
            gamesIconBg = Color(0xFF6E3B00),
            gamesIconTint = Color(0xFFFFE082),
            gamesSubtitleText = Color(0xFFFFB74D),
            learnCardBg = Color(0xFF064E3B),
            learnCardBorder = Color(0xFF047857),
            learnIconBg = Color(0xFF022C22),
            learnIconTint = Color(0xFF6EE7B7),
            learnSubtitleText = Color(0xFFA7F3D0),
            zenCardBg = Color(0xFF1E1B4B),
            zenCardBorder = Color(0xFF312E81),
            zenIconBg = Color(0xFF4338CA),
            zenIconTint = Color(0xFFE0E7FF),
            zenSubtitleText = Color(0xFFA5B4FC),
            infoCardBg = MaterialTheme.colorScheme.surfaceContainer,
            primaryInk = MaterialTheme.colorScheme.onSurface,
            secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        GotMindHomeColors(
            canvasBg = Color(0xFFF8FAF7),
            brandCircleBg = Color(0xFF16A34A),
            brandCircleIcon = Color.White,
            gamesCardBg = Color(0xFFFFF8F2),
            gamesCardBorder = Color(0xFFFFE0B2),
            gamesIconBg = Color(0xFFFFB74D),
            gamesIconTint = Color(0xFF4E2600),
            gamesSubtitleText = Color(0xFFE65100),
            learnCardBg = Color(0xFFECFDF5),
            learnCardBorder = Color(0xFFA7F3D0),
            learnIconBg = Color(0xFFD1FAE5),
            learnIconTint = Color(0xFF047857),
            learnSubtitleText = Color(0xFF059669),
            zenCardBg = Color(0xFFEEF2FF),
            zenCardBorder = Color(0xFFC7D2FE),
            zenIconBg = Color(0xFF6366F1),
            zenIconTint = Color.White,
            zenSubtitleText = Color(0xFF4338CA),
            infoCardBg = Color(0xFFF0F4F1),
            primaryInk = Color(0xFF111827),
            secondaryText = Color(0xFF4B5563)
        )
    }
}

@Composable
fun GotMindFrontPageScreen(
    onGamesClick: () -> Unit,
    onLearnClick: () -> Unit,
    onZenClick: () -> Unit,
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = getHomeColors()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = colors.canvasBg
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Top Brand Header
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.brandCircleBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Eco,
                        contentDescription = null,
                        tint = colors.brandCircleIcon,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        color = colors.primaryInk
                    ),
                    modifier = Modifier.testTag("front_page_title")
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.front_page_tagline),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 2. Three Stacked Action Cards
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1 — GAMES
                    FrontPageActionCard(
                        title = stringResource(R.string.front_page_games_title),
                        subtitle = stringResource(R.string.front_page_games_subtitle),
                        icon = Icons.Outlined.Psychology,
                        cardBg = colors.gamesCardBg,
                        cardBorder = colors.gamesCardBorder,
                        iconBg = colors.gamesIconBg,
                        iconTint = colors.gamesIconTint,
                        subtitleColor = colors.gamesSubtitleText,
                        primaryInk = colors.primaryInk,
                        testTag = "front_page_games_card",
                        onClick = onGamesClick
                    )

                    // Card 2 — LEARN
                    FrontPageActionCard(
                        title = stringResource(R.string.front_page_learn_title),
                        subtitle = stringResource(R.string.front_page_learn_subtitle),
                        icon = Icons.Outlined.MenuBook,
                        cardBg = colors.learnCardBg,
                        cardBorder = colors.learnCardBorder,
                        iconBg = colors.learnIconBg,
                        iconTint = colors.learnIconTint,
                        subtitleColor = colors.learnSubtitleText,
                        primaryInk = colors.primaryInk,
                        testTag = "front_page_learn_card",
                        onClick = onLearnClick
                    )

                    // Card 3 — ZEN
                    FrontPageActionCard(
                        title = stringResource(R.string.front_page_zen_title),
                        subtitle = stringResource(R.string.front_page_zen_subtitle),
                        icon = Icons.Outlined.LocalFlorist,
                        cardBg = colors.zenCardBg,
                        cardBorder = colors.zenCardBorder,
                        iconBg = colors.zenIconBg,
                        iconTint = colors.zenIconTint,
                        subtitleColor = colors.zenSubtitleText,
                        primaryInk = colors.primaryInk,
                        testTag = "front_page_zen_card",
                        onClick = onZenClick
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 3. "Three Ways to Grow" Overview Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.infoCardBg)
                        .padding(22.dp)
                ) {
                    Text(
                        text = stringResource(R.string.front_page_overview_eyebrow),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp,
                            color = colors.brandCircleBg
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = stringResource(R.string.front_page_overview_heading),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            color = colors.primaryInk
                        )
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Item 1: Games
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Extension,
                            contentDescription = null,
                            tint = colors.gamesSubtitleText,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.front_page_item_games_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = colors.primaryInk
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.front_page_item_games_desc),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = colors.secondaryText
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Item 2: Learn
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lightbulb,
                            contentDescription = null,
                            tint = colors.learnSubtitleText,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.front_page_item_learn_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = colors.primaryInk
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.front_page_item_learn_desc),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = colors.secondaryText
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Item 3: Zen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = colors.zenSubtitleText,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.front_page_item_zen_title),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = colors.primaryInk
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(R.string.front_page_item_zen_desc),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    color = colors.secondaryText
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 4. Bottom Footer
                Text(
                    text = stringResource(R.string.front_page_footer_line1),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = colors.primaryInk,
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = stringResource(R.string.front_page_footer_line2),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        color = colors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 5. Small Bottom Settings Button
                Surface(
                    onClick = onSettingsClick,
                    shape = CircleShape,
                    color = colors.infoCardBg,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("front_page_settings_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.nav_settings),
                            tint = colors.secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.nav_settings),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrontPageActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    cardBg: Color,
    cardBorder: Color,
    iconBg: Color,
    iconTint: Color,
    subtitleColor: Color,
    primaryInk: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        letterSpacing = 1.2.sp,
                        color = primaryInk
                    )
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        color = subtitleColor
                    )
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = primaryInk.copy(alpha = 0.5f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Preview(name = "Front Page Light", showBackground = true)
@Composable
fun GotMindFrontPageLightPreview() {
    MaterialTheme {
        GotMindFrontPageScreen(
            onGamesClick = {},
            onLearnClick = {},
            onZenClick = {}
        )
    }
}

@Preview(name = "Front Page Dark")
@Composable
fun GotMindFrontPageDarkPreview() {
    MaterialTheme(colorScheme = androidx.compose.material3.darkColorScheme()) {
        GotMindFrontPageScreen(
            onGamesClick = {},
            onLearnClick = {},
            onZenClick = {}
        )
    }
}
