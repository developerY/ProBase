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

data class RewardsUiState(
    val isGuest: Boolean = true,
    val account: RewardsAccount? = null,
    val offers: List<RewardOffer> = emptyList(),
    val catalogue: List<RewardCatalogueItem> = emptyList(),
    val transactions: List<PointsTransaction> = emptyList()
)

@HiltViewModel
class RewardsViewModel @Inject constructor(
    private val catalog: ZoeBrewCatalogSyncRepository,
    private val ordering: ZoeBrewOrderingRepository,
    private val prefs: ZoeBrewPreferencesRepository
) : ViewModel() {
    val uiState = combine(
        prefs.customerSessionFlow,
        prefs.rewardsAccountFlow,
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
    }.stateIn(viewModelScope, SharingStarted.Lazily, RewardsUiState())
}
