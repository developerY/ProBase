package com.zoewave.probase.zoebrew.features.rewards

import com.zoewave.probase.zoebrew.designsystem.theme.ZoeBrewTheme
import com.zoewave.probase.zoebrew.model.RewardsAccount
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import com.zoewave.probase.zoebrew.model.RewardCatalogueItem

@Composable
fun RewardsScreen(
    uiState: RewardsUiState,
    onEvent: (RewardsEvent) -> Unit,
    navTo: (ZoeBrewRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = { ZoeBrewTopBar(title = "ZoeBrew Rewards") { ZoeBrewTextLink("Program Terms", { navTo(ZoeBrewRoute.Legal) }) } },
        containerColor = ZoeBrewPalette.CreamBackground
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.isGuest) GuestCard { navTo(ZoeBrewRoute.SignIn) } else BalanceCard(uiState)

            if (uiState.offers.isNotEmpty()) {
                ZoeBrewSectionTitle("Active Offers")
                uiState.offers.forEach { offer ->
                    ZoeBrewCard(color = ZoeBrewPalette.RoseOfferBg) {
                        Text(offer.overline, style = MaterialTheme.typography.labelMedium, color = ZoeBrewPalette.RoseOfferText)
                        Text(offer.title, style = MaterialTheme.typography.titleMedium, color = ZoeBrewPalette.RoseOfferText)
                        Text(offer.description, style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.RoseOfferText)
                        ZoeBrewMintPillButton("Order", { navTo(ZoeBrewRoute.Menu(offer.targetCategoryId)) })
                    }
                }
            }
            if (uiState.catalogue.isNotEmpty()) {
                ZoeBrewSectionTitle("Redeem Rewards")
                uiState.catalogue.sortedBy { it.pointsCost }.forEach { reward ->
                    RewardRow(reward, uiState) { onEvent(RewardsEvent.SelectReward(it)) }
                }
            }
            if (!uiState.isGuest) {
                ZoeBrewSectionTitle("Points History")
                ZoeBrewCard {
                    if (uiState.transactions.isEmpty()) {
                        Text("Points from your orders will show here.", style = MaterialTheme.typography.bodyMedium)
                    }
                    uiState.transactions.forEach { transaction ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(transaction.title, style = MaterialTheme.typography.bodyMedium)
                                Text(formatDateTime(transaction.epochMs), style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
                            }
                            Text(
                                (if (transaction.pointsDelta > 0) "+" else "") + "${transaction.pointsDelta} pts",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Text("Points are kept on this phone for now.", style = MaterialTheme.typography.bodySmall, color = ZoeBrewPalette.MutedText)
        }
    }
}

@Composable
private fun GuestCard(onSignInClick: () -> Unit) {
    ZoeBrewCard(color = ZoeBrewPalette.DeepGreen) {
        Text("Join ZoeBrew Rewards", style = MaterialTheme.typography.headlineSmall, color = Color.White)
        Text("Earn points on every order and trade them for drinks.", style = MaterialTheme.typography.bodyMedium, color = ZoeBrewPalette.SageSubtext)
        ZoeBrewMintPillButton("Sign In or Join", onSignInClick)
    }
}

@Composable
private fun BalanceCard(uiState: RewardsUiState) {
    val account = uiState.account ?: return
    ZoeBrewCard(color = ZoeBrewPalette.DeepGreen) {
        Text("CURRENT BALANCE · ${account.tierTitle}", style = MaterialTheme.typography.labelMedium, color = ZoeBrewPalette.SageSubtext)
        Text("${account.pointsBalance} pts", style = MaterialTheme.typography.displaySmall, color = Color.White)
        LinearProgressIndicator(
            progress = { account.progressFraction },
            modifier = Modifier.fillMaxWidth(),
            color = ZoeBrewPalette.WarmGoldBar,
            trackColor = ZoeBrewPalette.DeepGreenElevated
        )
        Text(
            if (account.pointsNeededForMilestone == 0) "You can redeem a ${account.nextMilestoneRewardTitle}."
            else "${account.pointsNeededForMilestone} pts to a ${account.nextMilestoneRewardTitle}",
            style = MaterialTheme.typography.bodySmall,
            color = ZoeBrewPalette.SageSubtext
        )
    }
}

@Composable
private fun RewardRow(reward: RewardCatalogueItem, uiState: RewardsUiState, onRewardSelect: (String?) -> Unit) {
    val balance = uiState.account?.pointsBalance ?: 0
    val isAffordable = !uiState.isGuest && balance >= reward.pointsCost
    val isApplied = isAffordable && reward.rewardId == uiState.appliedRewardId
    ZoeBrewCard(color = if (isAffordable) ZoeBrewPalette.CardWhite else ZoeBrewPalette.StoneSurface) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(reward.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${reward.pointsCost} pts · " + when {
                        isApplied -> "On your next order"
                        isAffordable -> "Available now"
                        uiState.isGuest -> "Members only"
                        else -> "${reward.pointsCost - balance} pts needed"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ZoeBrewPalette.MutedText
                )
            }
            ZoeBrewMintPillButton(
                text = if (isApplied) "Remove" else if (isAffordable) "Redeem" else "Locked",
                onClick = { onRewardSelect(reward.rewardId.takeUnless { isApplied }) },
                enabled = isAffordable
            )
        }
    }
}

// region Previews

private val previewMemberState = ZoeBrewSeedCatalog.buildDefaultBundle().let { bundle ->
    RewardsUiState(
        isGuest = false,
        account = RewardsAccount(320, "Botanical Member", 500, "Free Signature Beverage"),
        offers = bundle.rewardOffers,
        catalogue = bundle.rewardCatalogue,
        transactions = ZoeBrewSeedCatalog.initialPointsLedger()
    )
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun RewardsScreenMemberPreview() {
    ZoeBrewTheme {
        RewardsScreen(uiState = previewMemberState, onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun RewardsScreenGuestPreview() {
    ZoeBrewTheme {
        RewardsScreen(uiState = previewMemberState.copy(isGuest = true, account = null), onEvent = {}, navTo = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun GuestCardPreview() {
    ZoeBrewPreviewSurface {
        GuestCard(onSignInClick = {})
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun BalanceCardPreview() {
    ZoeBrewPreviewSurface {
        BalanceCard(previewMemberState)
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
private fun RewardRowPreview() {
    ZoeBrewPreviewSurface {
        val reward = previewMemberState.catalogue.minBy { it.pointsCost }
        RewardRow(reward, previewMemberState, onRewardSelect = {})
        RewardRow(reward, previewMemberState.copy(appliedRewardId = reward.rewardId), onRewardSelect = {})
        RewardRow(previewMemberState.catalogue.maxBy { it.pointsCost }, previewMemberState, onRewardSelect = {})
    }
}

// endregion
