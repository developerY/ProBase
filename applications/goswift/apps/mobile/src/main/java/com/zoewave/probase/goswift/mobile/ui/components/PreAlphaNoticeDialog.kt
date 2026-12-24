package com.zoewave.probase.goswift.mobile.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.zoewave.probase.goswift.data.ThemeMode
import com.zoewave.probase.goswift.mobile.ui.theme.GoSwiftTheme

private const val FEEDBACK_URL = "https://www.hummingbirdfuel.com"

object PreAlphaNoticeTestTags {
    const val DIALOG = "pre_alpha_notice_dialog"
    const val CONFIRM = "pre_alpha_notice_confirm"
    const val FEEDBACK_LINK = "pre_alpha_notice_feedback_link"
}

/**
 * Launch-time notice telling testers that GoSwift is an Open Pre-Alpha build
 * distributed through the live Google Play Open Testing track.
 */
@Composable
fun PreAlphaNoticeDialog(
    versionName: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag(PreAlphaNoticeTestTags.DIALOG),
        icon = {
            Icon(
                imageVector = Icons.Default.Science,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Open Pre-Alpha Testing",
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiveOpenTestingBadge()
                Text(
                    text = "GoSwift is in active development.",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Features, screens, and caffeine estimates may change between builds. " +
                            "Thanks for testing! Please share feedback through the Google Play testing page or at:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                TextButton(
                    onClick = { runCatching { uriHandler.openUri(FEEDBACK_URL) } },
                    modifier = Modifier.testTag(PreAlphaNoticeTestTags.FEEDBACK_LINK)
                ) {
                    Text(
                        text = "www.hummingbirdfuel.com",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        textDecoration = TextDecoration.Underline,
                        textAlign = TextAlign.Center
                    )
                }
                if (!versionName.isNullOrBlank()) {
                    Text(
                        text = "Version $versionName",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(PreAlphaNoticeTestTags.CONFIRM)
            ) {
                Text("Got it")
            }
        }
    )
}

@Composable
private fun LiveOpenTestingBadge() {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            )
            Text(
                text = "Live Open Testing",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Preview(name = "Light")
@Composable
private fun PreAlphaNoticeDialogLightPreview() {
    GoSwiftTheme(themeMode = ThemeMode.LIGHT) {
        PreAlphaNoticeDialog(versionName = "0.1.0-alpha01", onDismiss = {})
    }
}

@Preview(name = "Dark")
@Composable
private fun PreAlphaNoticeDialogDarkPreview() {
    GoSwiftTheme(themeMode = ThemeMode.DARK) {
        PreAlphaNoticeDialog(versionName = "0.1.0-alpha01", onDismiss = {})
    }
}