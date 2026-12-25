package com.zoewave.probase.zoebrew.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.model.AcademyLesson
import com.zoewave.probase.zoebrew.model.CartItem
import com.zoewave.probase.zoebrew.model.MenuCategoryId
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.model.ServiceMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExploreCategoryCardItem(
    val categoryId: MenuCategoryId,
    val label: String,
    val imageUrl: String,
    val blurHash: String,
    val artworkPaletteKey: String
)

data class HomeUiState(
    val greetingOverline: String = "",
    val isGuest: Boolean = true,
    val pointsBalance: Int = 0,
    val cartCount: Int = 0,
    val locationName: String = "",
    val serviceMode: ServiceMode = ServiceMode.WALK_UP_KIOSK,
    val locationStatusSubtitle: String = "",
    val stationInterruptionNotice: String? = null,
    val quickReorderItem: CartItem? = null,
    val exploreCategories: List<ExploreCategoryCardItem> = emptyList(),
    val seasonalFeature: Product? = null,
    val featuredAcademyLesson: AcademyLesson? = null,
    val bannerFeedback: String? = null,
    val isLoading: Boolean = true
)

sealed interface HomeEvent {
    data class QuickReorder(val item: CartItem) : HomeEvent
    data object DismissFeedback : HomeEvent
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val catalogSyncRepository: ZoeBrewCatalogSyncRepository,
    private val orderingRepository: ZoeBrewOrderingRepository,
    private val preferencesRepository: ZoeBrewPreferencesRepository
) : ViewModel() {

    private val feedbackFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        preferencesRepository.customerSessionFlow,
        preferencesRepository.rewardsAccountFlow,
        orderingRepository.selectedLocationFlow,
        preferencesRepository.selectedServiceModeFlow,
        combine(
            orderingRepository.cartQuoteFlow,
            orderingRepository.ordersFlow,
            catalogSyncRepository.productsFlow,
            catalogSyncRepository.academyLessonsFlow,
            feedbackFlow
        ) { quote, orders, products, lessons, feedback ->
            HomeCatalogSnapshot(quote.totalItemCount, orders.flatMap { it.items }, products, lessons, feedback)
        }
    ) { session, rewards, location, mode, snap ->
        val resolvedMode = if (location != null && mode in location.supportedServiceModes) {
            mode
        } else {
            location?.primaryFormat ?: mode
        }

        val hour = java.time.LocalTime.now().hour
        val timeGreeting = when {
            hour < 12 -> "Good morning"
            hour in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
        val greetingName = if (session.isGuest) timeGreeting.uppercase() else "${timeGreeting.uppercase()}, ${session.firstName.uppercase()}"
        val subtitle = if (location != null) {
            "${location.hoursLabel} · Est. ready in ${location.estimatedPrepMinutes} min"
        } else {
            "Open 24/7 · Est. ready in 4 min"
        }

        val availableCategories = snap.products
            .filter { p -> !p.isSoldOut && (location == null || location.supportsEquipment(p.requiredEquipment)) }
            .map { it.categoryId }
            .distinct()
            .sortedBy { it.sortOrder }

        val exploreCards = availableCategories.mapNotNull { catId ->
            val hero = snap.products.firstOrNull { it.categoryId == catId && it.isExploreCategoryHero }
                ?: snap.products.firstOrNull { it.categoryId == catId }
            hero?.let {
                ExploreCategoryCardItem(
                    categoryId = catId,
                    label = it.detailCategoryOverline,
                    imageUrl = it.imageUrl,
                    blurHash = it.blurHash,
                    artworkPaletteKey = it.artworkPaletteKey
                )
            }
        }

        val quickReorder = snap.priorOrderItems.firstOrNull()

        HomeUiState(
            greetingOverline = greetingName,
            isGuest = session.isGuest,
            pointsBalance = rewards.pointsBalance,
            cartCount = snap.cartCount,
            locationName = location?.displayName ?: "",
            serviceMode = resolvedMode,
            locationStatusSubtitle = subtitle,
            stationInterruptionNotice = location?.stationInterruptionNotice,
            quickReorderItem = quickReorder,
            exploreCategories = exploreCards,
            seasonalFeature = snap.products.firstOrNull { it.isSeasonalFeatured }
                ?: snap.products.firstOrNull(),
            featuredAcademyLesson = snap.lessons.firstOrNull(),
            bannerFeedback = snap.feedback,
            isLoading = snap.products.isEmpty()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    private fun onQuickReorder(item: CartItem) {
        viewModelScope.launch {
            val result = orderingRepository.reorderValidated(listOf(item))
            feedbackFlow.value = result.message
        }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            catalogSyncRepository.syncCatalogFromCdn(force = true)
        }
    }

    private fun dismissFeedback() {
        feedbackFlow.value = null
    }

    private data class HomeCatalogSnapshot(
        val cartCount: Int,
        val priorOrderItems: List<CartItem>,
        val products: List<Product>,
        val lessons: List<AcademyLesson>,
        val feedback: String?
    )

    fun onEvent(event: HomeEvent) {
        when (event) {
            is HomeEvent.QuickReorder -> onQuickReorder(event.item)
            HomeEvent.DismissFeedback -> dismissFeedback()
        }
    }
}
