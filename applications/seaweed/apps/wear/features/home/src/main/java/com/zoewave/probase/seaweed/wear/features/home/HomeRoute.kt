package com.zoewave.probase.seaweed.wear.features.home

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material3.*
import com.zoewave.probase.seaweed.model.Category
import com.zoewave.probase.seaweed.model.CategoryOverview
import com.zoewave.probase.seaweed.model.FinancialProfile
import com.zoewave.probase.seaweed.model.SpendingType
import com.zoewave.probase.seaweed.model.Transaction
import com.zoewave.probase.seaweed.model.finance.SeaweedMoney
import com.zoewave.probase.seaweed.model.navigation.SeaweedDestination
import com.zoewave.probase.seaweed.wear.features.home.R
import java.math.RoundingMode

private fun formatWholeDollars(minorCents: Long): String {
    val absMajor = SeaweedMoney.minorToMajorBigDecimal(kotlin.math.abs(minorCents))
        .setScale(0, RoundingMode.HALF_UP)
        .toPlainString()
    return if (minorCents < 0L) "-$$absMajor" else "$$absMajor"
}

@Composable
fun HomeRoute(
    navTo: (SeaweedDestination) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HomeRoute(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        navTo = navTo,
        modifier = modifier
    )
}

@Composable
internal fun HomeRoute(
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    navTo: (SeaweedDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    HomeScreen(
        uiState = uiState,
        onEvent = onEvent,
        navTo = navTo,
        modifier = modifier
    )
}

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onEvent: (HomeUiEvent) -> Unit,
    navTo: (SeaweedDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberScalingLazyListState()

    ScreenScaffold(
        scrollState = listState,
        modifier = modifier
    ) {
        ScalingLazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (uiState) {
                HomeUiState.Loading -> {
                    item {
                        CircularProgressIndicator(modifier = Modifier.padding(top = 20.dp))
                    }
                }
                is HomeUiState.Success -> {
                    val profile = uiState.profile
                    val selectedCategoryLabel = uiState.selectedCategory
                        ?.let { "${it.icon} ${it.name}" }
                        ?: "Dining"

                    item {
                        Text(
                            text = stringResource(R.string.applications_seaweed_apps_wear_features_home_real_money),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    item {
                        Text(
                            text = formatWholeDollars(profile.flexibleMoneyRemainingCents),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                    }

                    item {
                        LinearProgressIndicator(
                            progress = { profile.monthProgress },
                            modifier = Modifier.width(100.dp).height(6.dp)
                        )
                    }

                    item {
                        ListHeader {
                            Text(stringResource(R.string.applications_seaweed_apps_wear_features_home_quick_log))
                        }
                    }

                    item {
                        FilledTonalButton(
                            onClick = { onEvent(HomeUiEvent.CycleQuickCategory) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.applications_seaweed_apps_wear_features_home_tap_category,
                                    selectedCategoryLabel
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuickAmountChip(
                                label = "-$5",
                                onClick = { onEvent(HomeUiEvent.LogQuickExpense(500L)) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickAmountChip(
                                label = "-$10",
                                onClick = { onEvent(HomeUiEvent.LogQuickExpense(1000L)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuickAmountChip(
                                label = "-$20",
                                onClick = { onEvent(HomeUiEvent.LogQuickExpense(2000L)) },
                                modifier = Modifier.weight(1f)
                            )
                            QuickAmountChip(
                                label = "-$50",
                                onClick = { onEvent(HomeUiEvent.LogQuickExpense(5000L)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    item {
                        ListHeader {
                            Text(stringResource(R.string.applications_seaweed_apps_wear_features_home_monthly_income_header))
                        }
                    }

                    item {
                        Card(
                            onClick = { onEvent(HomeUiEvent.AdjustMonthlyIncome(500.0)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CompactButton(
                                    onClick = { onEvent(HomeUiEvent.AdjustMonthlyIncome(-500.0)) }
                                ) {
                                    Text(stringResource(R.string.applications_seaweed_apps_wear_features_home_income_minus))
                                }
                                Text(
                                    text = formatWholeDollars(profile.monthlyIncomeCents),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                CompactButton(
                                    onClick = { onEvent(HomeUiEvent.AdjustMonthlyIncome(500.0)) }
                                ) {
                                    Text(stringResource(R.string.applications_seaweed_apps_wear_features_home_income_plus))
                                }
                            }
                        }
                    }

                    val activeBudgets = profile.categoryOverviews.filter { it.limitAmountCents != null }
                    if (activeBudgets.isNotEmpty()) {
                        item {
                            ListHeader {
                                Text(stringResource(R.string.applications_seaweed_apps_wear_features_home_envelopes))
                            }
                        }

                        items(activeBudgets) { budget ->
                            val remainingCents = budget.remainingAmountCents ?: 0L
                            val isOverBudget = remainingCents < 0L

                            Card(
                                onClick = { },
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isOverBudget) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainer
                                )
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = budget.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = formatWholeDollars(remainingCents),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOverBudget) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    LinearProgressIndicator(
                                        progress = { budget.progressPercentage.coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.recentTransactions.isNotEmpty()) {
                        item {
                            ListHeader {
                                Text(stringResource(R.string.applications_seaweed_apps_wear_features_home_recent))
                            }
                        }

                        items(uiState.recentTransactions) { transaction ->
                            val isExpense = transaction.amountCents < 0
                            val categoryLabel = uiState.categoryNamesById[transaction.categoryId]
                                ?: transaction.categoryId
                            Card(
                                onClick = { },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = transaction.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = categoryLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 8.sp
                                        )
                                    }
                                    Text(
                                        text = formatWholeDollars(transaction.amountCents),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isExpense) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    item {
                        Button(
                            onClick = { navTo(SeaweedDestination.Transactions(category = null)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.List, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.applications_seaweed_apps_wear_features_home_spend))
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { navTo(SeaweedDestination.Bills) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.applications_seaweed_apps_wear_features_home_bills))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAmountChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(device = "id:wearos_small_round", showBackground = true)
@Composable
private fun HomeScreenPreview() {
    MaterialTheme {
        HomeScreen(
            uiState = HomeUiState.Success(
                profile = FinancialProfile(
                    monthlyIncomeCents = 500000L,
                    totalFixedCostsCents = 150000L,
                    realStartingBalanceCents = 350000L,
                    monthlyVariableSpendingCents = 120000L,
                    flexibleMoneyRemainingCents = 230000L,
                    totalBudgetedAmountCents = 200000L,
                    unallocatedMoneyCents = 150000L,
                    categoryOverviews = listOf(
                        CategoryOverview("food_id", "Food", 40000L, 15, 50000L, 10000L, 0.8f),
                        CategoryOverview("coffee_id", "Coffee", 15000L, 20, 10000L, -5000L, 1.5f)
                    ),
                    monthProgress = 0.5f
                ),
                recentTransactions = listOf(
                    Transaction("1", -4200L, "food_id", "Lunch at Cafe", 1000L, defaultType = SpendingType.NEED)
                ),
                categories = listOf(Category("food_id", "Food", SpendingType.NEED, "🍎")),
                selectedCategory = Category("food_id", "Food", SpendingType.NEED, "🍎"),
                categoryNamesById = mapOf("food_id" to "Food")
            ),
            onEvent = {},
            navTo = {}
        )
    }
}

@Preview(device = "id:wearos_small_round", showBackground = true)
@Composable
private fun HomeScreenLoadingPreview() {
    MaterialTheme {
        HomeScreen(
            uiState = HomeUiState.Loading,
            onEvent = {},
            navTo = {}
        )
    }
}
