package com.zoewave.probase.zoebrew.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme

/** Themed background for component `@Preview`s; stacks several variations with a gap between them. */
@Composable
fun ZoeBrewPreviewSurface(content: @Composable () -> Unit) {
    ZoeBrewTheme {
        Surface(color = ZoeBrewPalette.CreamBackground) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}
