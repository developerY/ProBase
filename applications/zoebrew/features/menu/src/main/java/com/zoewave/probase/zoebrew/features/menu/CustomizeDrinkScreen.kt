package com.zoewave.probase.zoebrew.features.menu

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.data.domain.CustomizationCalculator
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import androidx.compose.ui.tooling.preview.Preview
import com.zoewave.probase.zoebrew.model.navigation.ZoeBrewRoute
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import com.zoewave.probase.zoebrew.model.ModifierGroup
import com.zoewave.probase.zoebrew.model.ModifierGroupStyle
import com.zoewave.probase.zoebrew.model.ModifierOption

@Composable
fun CustomizeDrinkScreen(
    uiState: CustomizeUiState,
    onEvent: (CustomizeEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val product = uiState.product
    Scaffold(
        modifier = modifier,
        topBar = {
            ZoeBrewTopBar(title = "Customize Drink", onBackClick = { navTo(ZoeBrewRoute.Back) }) {
                if (product != null) {
                    IconButton(onClick = { onEvent(CustomizeEvent.ToggleFavorite) }) {
                        Icon(
                            if (uiState.isFavorite) ZoeBrewIcons.HeartFilled else ZoeBrewIcons.HeartOutline,
                            contentDescription = if (uiState.isFavorite) "Remove from favorites" else "Save to favorites",
                            tint = ZoeBrewPalette.TerracottaAlert
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (product != null) {
                Surface(color = ZoeBrewPalette.CreamBackground, shadowElevation = 8.dp) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ZoeBrewQuantityStepper(
                            quantity = uiState.quantity,
                            itemName = product.name,
                            onDecrease = { onEvent(CustomizeEvent.ChangeQuantity(-1)) },
                            onIncrease = { onEvent(CustomizeEvent.ChangeQuantity(1)) },
                            canDecrease = uiState.quantity > 1
                        )
                        ZoeBrewPrimaryButton(
                            text = if (uiState.isEditing) "Update" else "Add to Cart",
                            trailingText = formatUsdCents(uiState.totalCents),
                            onClick = { onEvent(CustomizeEvent.Submit) },
                            enabled = uiState.canSubmit,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        if (product == null) {
            ZoeBrewEmptyState(
                message = if (uiState.isLoading) "Loading…" else "This item is no longer on the menu.",
                modifier = Modifier.padding(padding)
            )
            return@Scaffold
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ZoeBrewBeverageImage(
                imageUrl = product.imageUrl,
                blurHash = product.blurHash,
                artworkPaletteKey = product.artworkPaletteKey,
                contentDescription = product.imageAltText,
                modifier = Modifier.fillMaxWidth().height(220.dp),
                cornerRadius = 22.dp
            )
            Text(product.detailCategoryOverline, style = MaterialTheme.typography.labelMedium, color = ZoeBrewPalette.Copper)
            Text(product.name, style = MaterialTheme.typography.headlineMedium, color = ZoeBrewPalette.BotanicalText)
            Text(product.longDescription, style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.MutedText)
            product.academyLessonId?.let { lessonId ->
                ZoeBrewTextLink("Learn how we craft this in ZoeBrew Academy", { navTo(ZoeBrewRoute.Academy(lessonId)) })
            }
            uiState.error?.let { ZoeBrewNotice(it, tone = NoticeTone.ERROR) }

            val evaluated = uiState.evaluated ?: return@Column
            product.modifierGroups.forEach { group ->
                ModifierGroupSection(
                    group = group,
                    selectedIds = evaluated.selectedOptionsByGroup[group.groupId].orEmpty(),
                    error = evaluated.groupErrors[group.groupId],
                    onOptionClick = { onEvent(CustomizeEvent.ToggleOption(group, it)) }
                )
            }

            ZoeBrewCard(color = ZoeBrewPalette.StoneSurface) {
                ZoeBrewSectionTitle("Estimated Nutrition")
                Text("~${evaluated.estimatedCalories} kcal · ~${evaluated.estimatedCaffeineMg} mg caffeine", style = MaterialTheme.typography.titleSmall)
                if (evaluated.dietaryLabels.isNotEmpty()) {
                    Text(evaluated.dietaryLabels.joinToString(" · ") { it.label }, style = MaterialTheme.typography.bodyMedium)
                }
                if (evaluated.allergens.isNotEmpty()) {
                    Text(
                        evaluated.allergens.joinToString(" · ") { it.label },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = ZoeBrewPalette.TerracottaAlert
                    )
                }
                Text(
                    "Values are estimates and change with your choices. Everything is prepared on shared equipment; " +
                        "if you have a severe allergy, contact the location before ordering.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.MutedText
                )
            }
        }
    }
}

@Composable
private fun ModifierGroupSection(
    group: ModifierGroup,
    selectedIds: List<String>,
    error: String?,
    onOptionClick: (String) -> Unit
) {
    val isFull = group.maxSelections > 1 && selectedIds.size >= group.maxSelections
    val perRow = when (group.style) {
        ModifierGroupStyle.CARD_GRID -> 3
        ModifierGroupStyle.SEGMENTED_TWO -> 2
        ModifierGroupStyle.PILL_ROW -> 4
        ModifierGroupStyle.ADDON_LIST -> 1
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            ZoeBrewSectionTitle(group.title)
            Text(
                text = when {
                    group.isRequired -> "Required"
                    group.maxSelections > 1 -> "Up to ${group.maxSelections}"
                    else -> "Optional"
                },
                style = MaterialTheme.typography.labelMedium,
                color = ZoeBrewPalette.CoastalTeal
            )
        }
        group.options.chunked(perRow).forEach { rowOptions ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowOptions.forEach { option ->
                    val isSelected = option.optionId in selectedIds
                    OptionTile(
                        option = option,
                        isWide = perRow == 1,
                        isSelected = isSelected,
                        enabled = isSelected || !isFull,
                        role = if (group.maxSelections == 1) Role.RadioButton else Role.Checkbox,
                        onClick = { onOptionClick(option.optionId) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                repeat(perRow - rowOptions.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (error != null) {
            Text(error, style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.TerracottaAlert)
        }
    }
}

@Composable
private fun OptionTile(
    option: ModifierOption,
    isWide: Boolean,
    isSelected: Boolean,
    enabled: Boolean,
    role: Role,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Seed data repeats the price in the subtitle, so only add it when the subtitle doesn't.
    val price = option.priceDeltaCents.takeIf { it != 0L }?.let { (if (it > 0) "+" else "") + formatUsdCents(it) }
    val detail = option.subtitle ?: price
    val textColor = if (enabled) ZoeBrewPalette.BotanicalText else ZoeBrewPalette.MutedText
    Surface(
        modifier = modifier.toggleable(value = isSelected, enabled = enabled, role = role, onValueChange = { onClick() }),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) ZoeBrewPalette.MintCardTint else ZoeBrewPalette.CardWhite,
        border = BorderStroke(
            if (isSelected) 2.dp else 1.dp,
            if (isSelected) ZoeBrewPalette.DeepGreen else ZoeBrewPalette.BorderSubtle
        )
    ) {
        if (isWide) {
            Row(
                Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(option.label, Modifier.weight(1f), color = textColor, style = MaterialTheme.typography.bodyLarge)
                if (detail != null) Text(detail, color = textColor, style = MaterialTheme.typography.labelLarge)
            }
        } else {
            Column(
                Modifier.heightIn(min = 48.dp).padding(horizontal = 6.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(option.label, color = textColor, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge)
                if (detail != null) Text(detail, color = textColor, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

// region Previews

private val previewProduct = ZoeBrewSeedCatalog.buildDefaultBundle().products.first { it.modifierGroups.isNotEmpty() }

private val previewState = CustomizeUiState(
    product = previewProduct,
    evaluated = CustomizationCalculator.evaluate(previewProduct, CustomizationCalculator.defaultSelections(previewProduct)),
    isLoading = false
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CustomizeDrinkScreenPreview() {
    ZoeBrewTheme {
        CustomizeDrinkScreen(uiState = previewState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CustomizeDrinkScreenEditingPreview() {
    ZoeBrewTheme {
        CustomizeDrinkScreen(uiState = previewState.copy(quantity = 3, isEditing = true, isFavorite = true), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun CustomizeDrinkScreenUnavailablePreview() {
    ZoeBrewTheme {
        CustomizeDrinkScreen(uiState = CustomizeUiState(isLoading = false), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun ModifierGroupSectionPreview() {
    ZoeBrewPreviewSurface {
        previewProduct.modifierGroups.forEach { group ->
            ModifierGroupSection(group, group.options.take(1).map { it.optionId }, error = null, onOptionClick = {})
        }
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun OptionTilePreview() {
    ZoeBrewPreviewSurface {
        val option = previewProduct.modifierGroups.first().options.last()
        OptionTile(option, isWide = false, isSelected = true, enabled = true, role = Role.RadioButton, onClick = {})
        OptionTile(option, isWide = true, isSelected = false, enabled = true, role = Role.Checkbox, onClick = {})
        OptionTile(option, isWide = true, isSelected = false, enabled = false, role = Role.Checkbox, onClick = {})
    }
}

// endregion
