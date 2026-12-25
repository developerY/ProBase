package com.zoewave.probase.zoebrew.features.account

import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewPreviewSurface
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.ZoeBrewIcons
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette

@Composable
internal fun LinkRow(title: String, subtitle: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = ZoeBrewPalette.BotanicalText)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
        }
        Icon(ZoeBrewIcons.ChevronRight, contentDescription = null, Modifier.size(18.dp), tint = ZoeBrewPalette.MutedText)
    }
}

// region Previews

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun LinkRowPreview() {
    ZoeBrewPreviewSurface {
        LinkRow("Help & Order Support", onClick = {})
        LinkRow("Golden Hour Vanilla Oat Latte", "16 oz · Iced · Oat Milk", onClick = {})
    }
}

// endregion
