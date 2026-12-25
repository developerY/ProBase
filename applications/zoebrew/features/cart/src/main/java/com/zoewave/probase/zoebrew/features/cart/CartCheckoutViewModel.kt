package com.zoewave.probase.zoebrew.features.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.data.domain.RewardsCalculator
import com.zoewave.probase.zoebrew.data.repository.PlaceOrderResult
import com.zoewave.probase.zoebrew.model.*
import java.util.UUID

data class CartCheckoutUiState(
    val cartQuote: CartQuote? = null,
    val isGuest: Boolean = true,
    val paymentMethod: PaymentMethodOption? = null,
    val paymentMethods: List<PaymentMethodOption> = ZoeBrewSeedCatalog.paymentMethods,
    val affordableRewards: List<RewardCatalogueItem> = emptyList(),
    val appliedRewardId: String? = null,
    val pointsBalance: Int = 0,
    val isOnline: Boolean = true,
    val isSubmitting: Boolean = false,
    val checkoutError: String? = null,
    val confirmedOrderId: String? = null
) {
    val canCheckout: Boolean
        get() = cartQuote?.canCheckout == true && isOnline && !isSubmitting
    val pointsToEarn: Int
        get() = if (isGuest) 0 else RewardsCalculator.calculateEarnedPoints(cartQuote?.totalCents ?: 0L)
}

sealed interface CartEvent {
    data class ChangeQuantity(val item: CartItem, val delta: Int) : CartEvent
    data class RemoveItem(val item: CartItem) : CartEvent
    /** Null checks out without a reward. */
    data class SelectReward(val rewardId: String?) : CartEvent
    data class SelectPayment(val tokenId: String) : CartEvent
    data object PlaceOrder : CartEvent
    data object AcceptPrices : CartEvent
}

@HiltViewModel
class CartCheckoutViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository,
    private val prefs: ZoeBrewPreferencesRepository,
    private val catalog: ZoeBrewCatalogSyncRepository
) : ViewModel() {

    private data class Submission(
        val isSubmitting: Boolean = false,
        val error: String? = null,
        val confirmedOrderId: String? = null
    )

    private val submission = MutableStateFlow(Submission())

    // One key per cart revision: retries reuse it, so a repeated tap can't create a second order.
    private var idempotencyKey: String? = null
    private var keyedItems: List<CartItem>? = null

    private val rewardsState = combine(
        ordering.rewardsAccountFlow, catalog.rewardCatalogueFlow, prefs.appliedRewardIdFlow
    ) { account, rewards, appliedId ->
        Triple(account, rewards.filter { it.pointsCost <= account.pointsBalance }, appliedId)
    }

    val uiState = combine(
        combine(ordering.cartQuoteFlow, prefs.customerSessionFlow, prefs.selectedPaymentMethodFlow, ::Triple),
        rewardsState,
        catalog.isOnlineFlow,
        submission
    ) { (quote, session, payment), (account, affordable, appliedId), isOnline, current ->
        CartCheckoutUiState(
            cartQuote = quote,
            isGuest = session.isGuest,
            paymentMethod = payment,
            affordableRewards = if (session.isGuest) emptyList() else affordable,
            appliedRewardId = appliedId,
            pointsBalance = account.pointsBalance,
            isOnline = isOnline,
            isSubmitting = current.isSubmitting,
            checkoutError = current.error,
            confirmedOrderId = current.confirmedOrderId
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CartCheckoutUiState())

    private fun changeQuantity(cartItemId: String, delta: Int) {
        clearError()
        viewModelScope.launch { ordering.updateCartItemQuantity(cartItemId, delta) }
    }

    private fun removeItem(item: CartItem) = changeQuantity(item.cartItemId, -item.quantity)

    private fun selectReward(rewardId: String?) {
        viewModelScope.launch { prefs.setAppliedRewardId(rewardId) }
    }

    private fun selectPaymentMethod(tokenId: String) {
        viewModelScope.launch { prefs.selectPaymentMethod(tokenId) }
    }

    private fun acceptPrices() {
        clearError()
        viewModelScope.launch { ordering.acceptCurrentPrices() }
    }

    private fun clearError() = submission.update { it.copy(error = null) }

    private fun placeOrder() {
        val state = uiState.value
        val items = state.cartQuote?.items ?: return
        if (!state.canCheckout || submission.value.isSubmitting) return
        submission.value = Submission(isSubmitting = true)

        if (items != keyedItems) {
            keyedItems = items
            idempotencyKey = null
        }
        val key = idempotencyKey ?: UUID.randomUUID().toString().also { idempotencyKey = it }

        viewModelScope.launch {
            submission.value = when (val result = ordering.placeOrder(key)) {
                is PlaceOrderResult.Confirmed -> Submission(confirmedOrderId = result.order.orderId)
                is PlaceOrderResult.ValidationFailed -> Submission(error = result.reason)
            }
        }
    }

    fun onEvent(event: CartEvent) {
        when (event) {
            is CartEvent.ChangeQuantity -> changeQuantity(event.item.cartItemId, event.delta)
            is CartEvent.RemoveItem -> removeItem(event.item)
            is CartEvent.SelectReward -> selectReward(event.rewardId)
            is CartEvent.SelectPayment -> selectPaymentMethod(event.tokenId)
            CartEvent.PlaceOrder -> placeOrder()
            CartEvent.AcceptPrices -> acceptPrices()
        }
    }
}
