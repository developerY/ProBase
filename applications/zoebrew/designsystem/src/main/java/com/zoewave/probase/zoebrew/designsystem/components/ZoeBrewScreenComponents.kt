package com.zoewave.probase.zoebrew.designsystem.components

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun formatDateTime(epochMs: Long): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .format(Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZoeBrewTopBar(
    title: String,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        navigationIcon = {
            if (onBackClick != null) {
                IconButton(onClick = onBackClick) {
                    Icon(ZoeBrewIcons.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = ZoeBrewPalette.CreamBackground,
            titleContentColor = ZoeBrewPalette.DeepGreen,
            navigationIconContentColor = ZoeBrewPalette.DeepGreen
        )
    )
}

@Composable
fun ZoeBrewCard(
    modifier: Modifier = Modifier,
    color: Color = ZoeBrewPalette.CardWhite,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, color = color, border = border, content = body)
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = color, border = border, content = body)
    }
}

@Composable
fun ZoeBrewSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = ZoeBrewPalette.BotanicalText,
        modifier = modifier.semantics { heading() }
    )
}

@Composable
fun ZoeBrewTextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(onClick = onClick, modifier = modifier, enabled = enabled) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) ZoeBrewPalette.CoastalTeal else ZoeBrewPalette.MutedText
        )
    }
}

@Composable
fun ZoeBrewSelectChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(label, style = MaterialTheme.typography.labelLarge) },
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ZoeBrewPalette.DeepGreen,
            selectedLabelColor = Color.White,
            labelColor = ZoeBrewPalette.BotanicalText
        )
    )
}

@Composable
fun ZoeBrewQuantityStepper(
    quantity: Int,
    itemName: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
    canDecrease: Boolean = true
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = ZoeBrewPalette.StoneSurface,
        border = BorderStroke(1.dp, ZoeBrewPalette.BorderSubtle)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onDecrease,
                enabled = canDecrease,
                modifier = Modifier.semantics { contentDescription = "One less $itemName" }
            ) { Text("−", style = MaterialTheme.typography.titleMedium) }
            Text("$quantity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            IconButton(
                onClick = onIncrease,
                modifier = Modifier.semantics { contentDescription = "One more $itemName" }
            ) { Text("+", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

enum class NoticeTone { INFO, WARNING, ERROR }

@Composable
fun ZoeBrewNotice(text: String, modifier: Modifier = Modifier, tone: NoticeTone = NoticeTone.INFO) {
    val (background, foreground) = when (tone) {
        NoticeTone.INFO -> ZoeBrewPalette.SkyBlue to ZoeBrewPalette.SkyBlueText
        NoticeTone.WARNING -> ZoeBrewPalette.WarmGold to ZoeBrewPalette.WarmGoldText
        NoticeTone.ERROR -> ZoeBrewPalette.RoseOfferBg to ZoeBrewPalette.TerracottaAlert
    }
    Surface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), color = background) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = foreground,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}

@Composable
fun ZoeBrewEmptyState(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {}
) {
    Box(modifier = modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = ZoeBrewPalette.MutedText,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null) ZoeBrewOutlinedButton(text = actionLabel, onClick = onAction)
        }
    }
}

/**
 * Text field that owns its text and reports changes. Round-tripping each keystroke through a
 * ViewModel flow can drop characters, because the flow delivers the new value a frame late.
 */
@Composable
fun ZoeBrewTextField(
    initialValue: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    var text by remember { mutableStateOf(initialValue) }
    OutlinedTextField(
        value = text,
        onValueChange = {
            text = it
            onValueChange(it)
        },
        label = { Text(label) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = singleLine,
        leadingIcon = leadingIcon,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    )
}

// region Previews

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewTopBarPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewTopBar("Menu")
        ZoeBrewTopBar("Order", onBackClick = {}) { ZoeBrewTextLink("Order Help", {}) }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewCardPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewCard { Text("Card") }
        ZoeBrewCard(color = ZoeBrewPalette.StoneSurface, onClick = {}) { Text("Clickable card") }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewSectionTitlePreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewSectionTitle("Section title")
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewTextLinkPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewTextLink("Enabled", {})
        ZoeBrewTextLink("Disabled", {}, enabled = false)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewSelectChipPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewSelectChip("Selected", selected = true, {})
        ZoeBrewSelectChip("Not selected", selected = false, {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewQuantityStepperPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewQuantityStepper(1, "drink", {}, {}, canDecrease = false)
        ZoeBrewQuantityStepper(3, "drink", {}, {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewNoticePreview() {
    ZoeBrewPreviewSurface {
        NoticeTone.entries.forEach { ZoeBrewNotice("${it.name} notice", tone = it) }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun ZoeBrewEmptyStatePreview() {
    ZoeBrewTheme {
        ZoeBrewEmptyState("Your cart is empty.", actionLabel = "Browse Menu")
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ZoeBrewTextFieldPreview() {
    ZoeBrewPreviewSurface {
        ZoeBrewTextField("", {}, "Full Name")
        ZoeBrewTextField("ada@", {}, "Email", error = "Invalid email address")
    }
}

// endregion
