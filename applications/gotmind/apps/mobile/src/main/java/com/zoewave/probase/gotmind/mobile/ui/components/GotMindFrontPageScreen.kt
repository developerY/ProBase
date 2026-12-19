package com.zoewave.probase.gotmind.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
            brandCircleBg = Color(0xFF235A43),
            brandCircleIcon = Color(0xFFE8F3EC),
            gamesCardBg = MaterialTheme.colorScheme.surfaceContainerHigh,
            gamesCardBorder = Color(0xFF383838),
            gamesIconBg = Color(0xFF5C3420),
            gamesIconTint = Color(0xFFFFB997),
            gamesSubtitleText = Color(0xFFF4A982),
            zenCardBg = Color(0xFF1C2E26),
            zenCardBorder = Color(0xFF2D473B),
            zenIconBg = Color(0xFF235A43),
            zenIconTint = Color(0xFFE8F3EC),
            zenSubtitleText = Color(0xFF9FD0B7),
            infoCardBg = MaterialTheme.colorScheme.surfaceContainer,
            primaryInk = MaterialTheme.colorScheme.onSurface,
            secondaryText = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        GotMindHomeColors(
            canvasBg = Color(0xFFF8F8F6),
            brandCircleBg = Color(0xFF184231),
            brandCircleIcon = Color.White,
            gamesCardBg = Color.White,
            gamesCardBorder = Color(0xFFECECE8),
            gamesIconBg = Color(0xFFF7A278),
            gamesIconTint = Color(0xFF5C2E14),
            gamesSubtitleText = Color(0xFF9E552F),
            zenCardBg = Color(0xFFDCE4DF),
            zenCardBorder = Color(0xFFCBD6CF),
            zenIconBg = Color(0xFF184231),
            zenIconTint = Color.White,
            zenSubtitleText = Color(0xFF1B4332),
            infoCardBg = Color(0xFFF0F0EE),
            primaryInk = Color(0xFF1B1E1B),
            secondaryText = Color(0xFF525852)
        )
    }
}

@Composable
fun GotMindFrontPageScreen(
    onGamesClick: () -> Unit,
    onZenClick: () -> Unit,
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

                Spacer(modifier = Modifier.height(28.dp))

                // 2. Two-Column Pillar Action Cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Left Card — GAMES
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.gamesCardBg)
                            .border(1.dp, colors.gamesCardBorder, RoundedCornerShape(22.dp))
                            .clickable(role = Role.Button, onClick = onGamesClick)
                            .padding(vertical = 22.dp, horizontal = 14.dp)
                            .testTag("front_page_games_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.gamesIconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Psychology,
                                contentDescription = null,
                                tint = colors.gamesIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = stringResource(R.string.front_page_games_title),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                letterSpacing = 1.2.sp,
                                color = colors.primaryInk
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.front_page_games_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = colors.gamesSubtitleText,
                                textAlign = TextAlign.Center
                            )
                        )
                    }

                    // Right Card — ZEN
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.zenCardBg)
                            .border(1.dp, colors.zenCardBorder, RoundedCornerShape(22.dp))
                            .clickable(role = Role.Button, onClick = onZenClick)
                            .padding(vertical = 22.dp, horizontal = 14.dp)
                            .testTag("front_page_zen_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.zenIconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalFlorist,
                                contentDescription = null,
                                tint = colors.zenIconTint,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = stringResource(R.string.front_page_zen_title),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                letterSpacing = 1.2.sp,
                                color = colors.primaryInk
                            )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = stringResource(R.string.front_page_zen_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = colors.zenSubtitleText,
                                textAlign = TextAlign.Center
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 3. "Two Complementary Ways" Overview Card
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

                    // Item 2: Zen
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = colors.brandCircleBg,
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

                Spacer(modifier = Modifier.height(28.dp))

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
            }
        }
    }
}

@Preview(name = "Front Page Light", showBackground = true)
@Composable
fun GotMindFrontPageLightPreview() {
    MaterialTheme {
        GotMindFrontPageScreen(
            onGamesClick = {},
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
            onZenClick = {}
        )
    }
}
