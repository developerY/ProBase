package com.zoewave.probase.zoebrew.features.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.PlaceOrderResult
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class CartCheckoutUiState(
    val cartQuote: CartQuote? = null,
    val session: CustomerSession? = null,
    val paymentMethod: PaymentMethodOption? = null,
    val rewardCatalogue: List<RewardCatalogueItem> = emptyList(),
    val rewardsAccount: RewardsAccount? = null,
    val isSubmitting: Boolean = false,
    val checkoutError: String? = null,
    val confirmedOrderId: String? = null
) {
    val canCheckout: Boolean
        get() = cartQuote?.items?.isNotEmpty() == true &&
                cartQuote.unavailableItemReasons.isEmpty() &&
                !isSubmitting
}

@HiltViewModel
class CartCheckoutViewModel @Inject constructor(
    private val ordering: ZoeBrewOrderingRepository,
    private val prefs: ZoeBrewPreferencesRepository,
    private val catalog: ZoeBrewCatalogSyncRepository
) : ViewModel() {

    private val _isSubmitting = MutableStateFlow(false)
    private val _checkoutError = MutableStateFlow<String?>(null)
    private val _confirmedOrderId = MutableStateFlow<String?>(null)

    private var pendingIdempotencyKey: String? = null
    private var lastCartRevision: Int = 0

    val uiState = combine(
        combine(ordering.cartQuoteFlow, prefs.customerSessionFlow, prefs.selectedPaymentMethodFlow, catalog.rewardCatalogueFlow) { q, s, p, c ->
            listOf(q, s, p, c)
        },
        combine(prefs.rewardsAccountFlow, _isSubmitting, _checkoutError, _confirmedOrderId) { a, sub, e, o ->
            listOf(a, sub, e, o)
        }
    ) { list1, list2 ->
        val quote = list1[0] as CartQuote
        val session = list1[1] as CustomerSession
        val pay = list1[2] as? PaymentMethodOption
        val cat = list1[3] as List<RewardCatalogueItem>
        val acc = list2[0] as RewardsAccount
        val sub = list2[1] as Boolean
        val err = list2[2] as String?
        val ord = list2[3] as String?

        val currentRevision = quote.items.hashCode()
        if (currentRevision != lastCartRevision) {
            pendingIdempotencyKey = null
            lastCartRevision = currentRevision
        }

        CartCheckoutUiState(
            cartQuote = quote, session = session, paymentMethod = pay,
            rewardCatalogue = cat, rewardsAccount = acc, isSubmitting = sub,
            checkoutError = err, confirmedOrderId = ord
        )
    }.stateIn(viewModelScope, SharingStarted.Lazily, CartCheckoutUiState())

    fun selectReward(rewardId: String?) {
        viewModelScope.launch {
            prefs.setAppliedRewardId(rewardId)
        }
    }

    fun placeOrder() {
        val quote = uiState.value.cartQuote ?: return
        if (!uiState.value.canCheckout) return

        _isSubmitting.value = true
        _checkoutError.value = null

        val idempotencyKey = pendingIdempotencyKey ?: UUID.randomUUID().toString().also { pendingIdempotencyKey = it }

        viewModelScope.launch {
            when (val result = ordering.placeOrder(idempotencyKey)) {
                is PlaceOrderResult.Confirmed -> {
                    pendingIdempotencyKey = null
                    _confirmedOrderId.value = result.order.orderId
                }
                is PlaceOrderResult.ValidationFailed -> {
                    _checkoutError.value = result.reason
                }
            }
            _isSubmitting.value = false
        }
    }
}
