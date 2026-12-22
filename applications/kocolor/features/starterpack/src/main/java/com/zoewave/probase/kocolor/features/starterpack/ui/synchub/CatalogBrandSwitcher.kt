package com.zoewave.probase.kocolor.features.starterpack.ui.synchub

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zoewave.probase.kocolor.features.starterpack.data.CatalogBrand

private val KoColorPlum = Color(0xFF5A3854)
private val KoColorGold = Color(0xFFD4AF37)
private val ZoeNudeBambooDark = Color(0xFF6E5338)
private val ZoeNudeBambooWarm = Color(0xFFC9A97E)
private val SwitcherTrackBg = Color(0xFFF3EFEA)

/**
 * Effortless 1-tap catalog switcher letting users toggle between
 * **KoColor Atelier** and **Zoe Nude Cosmetics**.
 */
@Composable
fun CatalogBrandSwitcher(
    selectedBrand: CatalogBrand,
    onBrandSelected: (CatalogBrand) -> Unit,
    modifier: Modifier = Modifier,
    koColorCount: Int? = null,
    zoeNudeCount: Int? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SwitcherTrackBg,
        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.06f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CatalogBrand.entries.forEach { brand ->
                val isSelected = brand == selectedBrand
                val accentColor = when (brand) {
                    CatalogBrand.KOCOLOR -> KoColorPlum
                    CatalogBrand.ZOE_NUDE -> ZoeNudeBambooDark
                }
                val dotColor = when (brand) {
                    CatalogBrand.KOCOLOR -> KoColorGold
                    CatalogBrand.ZOE_NUDE -> ZoeNudeBambooWarm
                }
                val countLabel = when (brand) {
                    CatalogBrand.KOCOLOR -> koColorCount?.let { "$it Vaults" } ?: "Chromatic Lab"
                    CatalogBrand.ZOE_NUDE -> zoeNudeCount?.let { "$it Vaults" } ?: "Bamboo Clean"
                }

                val cardBg by animateColorAsState(
                    targetValue = if (isSelected) Color.White else Color.Transparent,
                    label = "catalogBrandBg"
                )
                val titleColor by animateColorAsState(
                    targetValue = if (isSelected) accentColor else Color(0xFF6B6460),
                    label = "catalogBrandTitle"
                )

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(17.dp))
                        .clickable { onBrandSelected(brand) },
                    shape = RoundedCornerShape(17.dp),
                    color = cardBg,
                    shadowElevation = if (isSelected) 2.dp else 0.dp,
                    border = if (isSelected) {
                        BorderStroke(1.dp, accentColor.copy(alpha = 0.22f))
                    } else null
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) dotColor else Color(0xFFC2BAB2))
                            )
                            Text(
                                text = brand.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = FontFamily.Serif,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = countLabel.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) accentColor.copy(alpha = 0.75f) else Color(0xFF8E8680),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CatalogBrandSwitcherPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CatalogBrandSwitcher(
                selectedBrand = CatalogBrand.KOCOLOR,
                onBrandSelected = {},
                koColorCount = 12,
                zoeNudeCount = 7
            )
            CatalogBrandSwitcher(
                selectedBrand = CatalogBrand.ZOE_NUDE,
                onBrandSelected = {},
                koColorCount = 12,
                zoeNudeCount = 7
            )
        }
    }
}
