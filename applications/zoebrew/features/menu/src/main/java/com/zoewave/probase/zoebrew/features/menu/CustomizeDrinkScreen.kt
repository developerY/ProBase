package com.zoewave.probase.zoebrew.features.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zoewave.probase.zoebrew.designsystem.components.*
import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeDrinkScreen(
    uiState: CustomizeUiState,
    onBackClick: () -> Unit = {},
    onSubmitClick: () -> Unit = {}
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Customize") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(ZoeBrewIcons.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ZoeBrewPalette.CreamBackground,
                    titleContentColor = ZoeBrewPalette.DeepGreen,
                    navigationIconContentColor = ZoeBrewPalette.DeepGreen
                )
            )
        },
        bottomBar = {
            Surface(
                color = ZoeBrewPalette.CreamBackground,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    ZoeBrewPrimaryButton(
                        text = "Add to Cart - \$$((uiState.evaluated?.unitPriceCents ?: 0) / 100.0)",
                        onClick = onSubmitClick,
                        enabled = uiState.evaluated?.isValid == true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            uiState.product?.let { product ->
                ZoeBrewBeverageImage(
                    imageUrl = product.imageUrl,
                    blurHash = product.blurHash,
                    artworkPaletteKey = product.artworkPaletteKey,
                    contentDescription = product.imageAltText,
                    modifier = Modifier.fillMaxWidth().height(250.dp),
                    cornerRadius = 0.dp
                )

                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ZoeBrewPalette.BotanicalText,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = product.longDescription,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZoeBrewPalette.MutedText
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    uiState.evaluated?.let { eval ->
                        if (!eval.isValid && eval.groupErrors.isNotEmpty()) {
                            Surface(
                                color = com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette.DeepGreen.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                            ) {
                                Text(
                                    text = eval.groupErrors.values.first(),
                                    color = com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewPalette.DeepGreen,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }

                    Text(
                        text = "Customization Options",
                        style = MaterialTheme.typography.titleLarge,
                        color = ZoeBrewPalette.DeepGreen
                    )

                    product.modifierGroups.forEach { group ->
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = group.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = ZoeBrewPalette.BotanicalText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        // Simplified rendering
                        group.options.forEach { option ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(option.label, style = MaterialTheme.typography.bodyMedium)
                                val isSelected = uiState.evaluated?.selectedOptionsByGroup?.get(group.groupId)?.contains(option.optionId) == true
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { /* update selection via VM */ }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    Text(
                        text = "Nutrition & Allergens",
                        style = MaterialTheme.typography.titleLarge,
                        color = ZoeBrewPalette.DeepGreen
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Estimated Calories: ${uiState.evaluated?.estimatedCalories ?: 0}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Estimated Caffeine: ${uiState.evaluated?.estimatedCaffeineMg ?: 0} mg",
                        style = MaterialTheme.typography.bodyMedium
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Items are prepared on shared equipment. If you have a severe allergy, please contact the location before ordering.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ZoeBrewPalette.MutedText
                    )
                }
            }
        }
    }
}
