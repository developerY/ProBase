package com.zoewave.probase.zoebrew.features.rewards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.PointsTransaction
import com.zoewave.probase.zoebrew.model.RewardCatalogueItem
import com.zoewave.probase.zoebrew.model.RewardOffer
import com.zoewave.probase.zoebrew.model.RewardsAccount
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class RewardsUiState(
    val isGuest: Boolean = true,
    val account: RewardsAccount? = null,
    val offers: List<RewardOffer> = emptyList(),
    val catalogue: List<RewardCatalogueItem> = emptyList(),
    val transactions: List<PointsTransaction> = emptyList(),
    val appliedRewardId: String? = null
)

sealed interface RewardsEvent {
    /** Null removes the applied reward. */
    data class SelectReward(val rewardId: String?) : RewardsEvent
}

@HiltViewModel
class RewardsViewModel @Inject constructor(
    private val catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository,
    private val prefs: ZoeBrewPreferencesRepository
) : ViewModel() {
    private fun selectReward(rewardId: String?) {
        viewModelScope.launch { prefs.setAppliedRewardId(rewardId) }
    }

    val uiState = combine(
        prefs.customerSessionFlow,
        ordering.rewardsAccountFlow,
        catalog.rewardOffersFlow,
        catalog.rewardCatalogueFlow,
        ordering.pointsTransactionsFlow
    ) { session, acc, offers, cat, txs ->
        RewardsUiState(
            isGuest = session.isGuest,
            account = acc,
            offers = offers,
            catalogue = cat,
            transactions = txs
        )
    }.combine(prefs.appliedRewardIdFlow) { state, appliedId ->
        state.copy(appliedRewardId = appliedId)
    }.stateIn(viewModelScope, SharingStarted.Lazily, RewardsUiState())

    fun onEvent(event: RewardsEvent) {
        when (event) {
            is RewardsEvent.SelectReward -> selectReward(event.rewardId)
        }
    }
}
