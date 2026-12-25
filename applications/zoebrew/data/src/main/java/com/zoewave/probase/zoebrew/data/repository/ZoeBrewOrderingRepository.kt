package com.zoewave.probase.zoebrew.data.repository

import com.zoewave.probase.zoebrew.data.domain.RewardsCalculator
import com.zoewave.probase.zoebrew.model.RewardsAccount
import com.zoewave.probase.core.util.HashUtils
import com.zoewave.probase.zoebrew.data.di.ZoeBrewJson
import com.zoewave.probase.zoebrew.data.domain.CustomizationCalculator
import com.zoewave.probase.zoebrew.db.AcademyProgressEntity
import com.zoewave.probase.zoebrew.db.CartItemEntity
import com.zoewave.probase.zoebrew.db.FavoriteDrinkEntity
import com.zoewave.probase.zoebrew.db.OrderEntity
import com.zoewave.probase.zoebrew.db.PointsTransactionEntity
import com.zoewave.probase.zoebrew.db.SupportCaseEntity
import com.zoewave.probase.zoebrew.db.ZoeBrewDao
import com.zoewave.probase.zoebrew.model.CartItem
import com.zoewave.probase.zoebrew.model.CartQuote
import com.zoewave.probase.zoebrew.model.FavoriteDrinkPreset
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.model.OrderTimelineStep
import com.zoewave.probase.zoebrew.model.PointsTransaction
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.model.ReorderValidationResult
import com.zoewave.probase.zoebrew.model.RewardCatalogueItem
import com.zoewave.probase.zoebrew.model.ServiceMode
import com.zoewave.probase.zoebrew.model.SupportCase
import com.zoewave.probase.zoebrew.model.SupportIssueType
import com.zoewave.probase.zoebrew.model.ZoeBrewLocation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToLong

sealed interface PlaceOrderResult {
    data class Confirmed(val order: Order, val wasDeduplicated: Boolean = false) : PlaceOrderResult
    data class ValidationFailed(val reason: String) : PlaceOrderResult
}

@Singleton
class ZoeBrewOrderingRepository @Inject constructor(
    private val dao: ZoeBrewDao,
    private val catalogRepository: ZoeBrewCatalogSyncRepository,
    private val preferencesRepository: ZoeBrewPreferencesRepository,
    @ZoeBrewJson private val json: Json,
    private val monitor: DataCorruptionMonitor
) {
    private val orderMutex = Mutex()

    val cartItemsFlow: Flow<List<CartItem>> = dao.observeCartItems().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<CartItem>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.PERSONAL); null } }
    }

    val ordersFlow: Flow<List<Order>> = dao.observeOrders().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<Order>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.PERSONAL); null } }
    }

    val pointsTransactionsFlow: Flow<List<PointsTransaction>> = dao.observePointsTransactions().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<PointsTransaction>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.PERSONAL); null } }
    }

    /**
     * The balance is the sum of the points history, so the two can't disagree. The sum can dip below zero when an
     * order whose points were already spent is canceled; that shows as 0 and is earned back first.
     */
    val rewardsAccountFlow: Flow<RewardsAccount> = combine(
        preferencesRepository.customerSessionFlow,
        pointsTransactionsFlow
    ) { session, transactions ->
        RewardsAccount(
            pointsBalance = if (session.isGuest) 0 else transactions.sumOf { it.pointsDelta }.coerceAtLeast(0),
            tierTitle = if (session.isGuest) "Guest" else "Botanical Member",
            nextMilestonePoints = 500,
            nextMilestoneRewardTitle = "Free Signature Beverage"
        )
    }

    val favoritesFlow: Flow<List<FavoriteDrinkPreset>> = dao.observeFavorites().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<FavoriteDrinkPreset>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.PERSONAL); null } }
    }

    val completedAcademyLessonIdsFlow: Flow<Set<String>> = dao.observeAcademyProgress().map { rows ->
        rows.filter { it.isCompleted }.map { it.lessonId }.toSet()
    }

    val bookmarkedAcademyLessonIdsFlow: Flow<Set<String>> = dao.observeAcademyProgress().map { rows ->
        rows.filter { it.isBookmarked }.map { it.lessonId }.toSet()
    }

    val supportCasesFlow: Flow<List<SupportCase>> = dao.observeSupportCases().map { rows ->
        rows.mapNotNull { try { json.decodeFromString<SupportCase>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.PERSONAL); null } }
    }

    suspend fun selectLocationAndMode(location: ZoeBrewLocation, serviceMode: ServiceMode, tableToken: String? = null) {
        if (!location.isTakingOrders) return
        preferencesRepository.selectLocationAndMode(location.locationId, serviceMode, tableToken)
    }

    /** Null until the customer chooses a store, or when their store has left the catalog. */
    val selectedLocationFlow: Flow<ZoeBrewLocation?> = combine(
        catalogRepository.locationsFlow,
        preferencesRepository.selectedLocationIdFlow
    ) { locations, selectedId ->
        locations.firstOrNull { it.locationId == selectedId }
    }

    val cartQuoteFlow: Flow<CartQuote> = combine(
        cartItemsFlow,
        selectedLocationFlow,
        preferencesRepository.selectedServiceModeFlow,
        rewardsAccountFlow,
        combine(
            preferencesRepository.appliedRewardIdFlow,
            catalogRepository.rewardCatalogueFlow,
            catalogRepository.productsFlow
        ) { rewardId, rewards, products -> Triple(rewardId, rewards, products) }
    ) { storedItems, location, savedMode, rewardsAccount, (appliedRewardId, rewardCatalogue, products) ->
        val mode = location?.serviceModeOrDefault(savedMode)
        val productById = products.associateBy { it.productId }
        val unavailableReasons = LinkedHashMap<String, String>()
        val previousPrices = LinkedHashMap<String, Long>()
        val items = storedItems.map { cartItem ->
            val prod = productById[cartItem.productId]
            unavailableReason(prod, location, mode)?.let {
                unavailableReasons[cartItem.cartItemId] = it
                return@map cartItem
            }
            val currentPrice = prod?.let { currentUnitPrice(it, cartItem) }
            when {
                currentPrice == null -> {
                    unavailableReasons[cartItem.cartItemId] = "An option you chose is no longer offered. Edit it to continue."
                    cartItem
                }
                currentPrice != cartItem.unitPriceCents -> {
                    previousPrices[cartItem.cartItemId] = cartItem.unitPriceCents
                    cartItem.copy(unitPriceCents = currentPrice)
                }
                else -> cartItem
            }
        }

        val subtotal = items.sumOf { it.lineTotalCents }
        val matchedReward: RewardCatalogueItem? = appliedRewardId?.let { id ->
            rewardCatalogue.firstOrNull { it.rewardId == id && rewardsAccount.pointsBalance >= it.pointsCost }
        }
        val discount = if (subtotal > 0L && matchedReward != null) {
            matchedReward.discountCents.coerceAtMost(subtotal)
        } else {
            0L
        }
        val taxable = (subtotal - discount).coerceAtLeast(0L)
        val estimatedTax = (taxable * (location?.taxRate ?: 0.0)).roundToLong()
        val total = taxable + estimatedTax

        CartQuote(
            locationId = location?.locationId,
            locationName = location?.displayName,
            serviceMode = mode,
            items = items,
            subtotalCents = subtotal,
            rewardDiscountCents = discount,
            redeemedPoints = if (discount > 0L) (matchedReward?.pointsCost ?: 0) else 0,
            appliedRewardTitle = if (discount > 0L) matchedReward?.title else null,
            estimatedTaxCents = estimatedTax,
            totalCents = total,
            unavailableItemReasons = unavailableReasons,
            previousUnitPrices = previousPrices
        )
    }

    /** Why [product] can't be ordered right now, or null if it can. Store rules apply once a store is chosen. */
    private fun unavailableReason(product: Product?, location: ZoeBrewLocation?, mode: ServiceMode?): String? = when {
        product == null -> "No longer offered on current menu."
        product.isPlaceholder -> "Connect to the internet to order this."
        product.isSoldOut -> "${product.name} is temporarily sold out."
        mode != null && mode !in product.supportedServiceModes -> "Unavailable for ${mode.displayLabel}."
        location != null && !location.supportsEquipment(product.requiredEquipment) ->
            location.stationInterruptionNotice ?: "Production station temporarily paused."
        else -> null
    }

    /** Today's price for the same choices, or null when any of them is no longer offered. */
    private fun currentUnitPrice(product: Product, item: CartItem): Long? {
        val evaluated = CustomizationCalculator.evaluate(product, item.selectedOptionsByGroup)
        val keepsEveryChoice = item.selectedOptionsByGroup.all { (groupId, optionIds) ->
            evaluated.selectedOptionsByGroup[groupId].orEmpty().containsAll(optionIds)
        }
        return evaluated.unitPriceCents.takeIf { evaluated.isValid && keepsEveryChoice }
    }

    /** Records that the customer agreed to the current menu prices. */
    suspend fun acceptCurrentPrices() = orderMutex.withLock {
        val quote = cartQuoteFlow.first()
        val changed = quote.items.filter { it.cartItemId in quote.previousUnitPrices }.associateBy { it.cartItemId }
        dao.upsertCartItems(
            dao.getCartItemsSnapshot().mapNotNull { row ->
                changed[row.cartItemId]?.let { row.copy(payloadJson = json.encodeToString(it)) }
            }
        )
    }

    suspend fun addOrUpdateCustomizedProduct(
        product: Product,
        selectedOptionsByGroup: Map<String, List<String>>,
        quantity: Int = 1,
        editingCartItemId: String? = null
    ): Result<CartItem> {
        if (product.isPlaceholder || product.isSoldOut) {
            return Result.failure(IllegalStateException(unavailableReason(product, location = null, mode = null)))
        }
        val evaluated = CustomizationCalculator.evaluate(product, selectedOptionsByGroup)
        if (!evaluated.isValid) {
            return Result.failure(IllegalArgumentException(evaluated.groupErrors.values.firstOrNull() ?: "Invalid customization"))
        }
        val itemId = editingCartItemId ?: "cart_${UUID.randomUUID().toString().take(8)}"
        val cartItem = CartItem(
            cartItemId = itemId,
            productId = product.productId,
            productName = product.name,
            imageUrl = product.imageUrl,
            blurHash = product.blurHash,
            artworkPaletteKey = product.artworkPaletteKey,
            quantity = quantity.coerceAtLeast(1),
            selectedOptionsByGroup = evaluated.selectedOptionsByGroup,
            customizationSummary = evaluated.summaryText,
            unitPriceCents = evaluated.unitPriceCents,
            estimatedCalories = evaluated.estimatedCalories,
            estimatedCaffeineMg = evaluated.estimatedCaffeineMg,
            allergenSummary = evaluated.allergens,
            recipeReference = "${product.recipeId}@v${product.recipeVersion}"
        )
        dao.upsertCartItem(
            CartItemEntity(
                cartItemId = cartItem.cartItemId,
                addedAtEpochMs = System.currentTimeMillis(),
                payloadJson = json.encodeToString(cartItem)
            )
        )
        return Result.success(cartItem)
    }

    suspend fun updateCartItemQuantity(cartItemId: String, delta: Int) {
        val existing = dao.getCartItemsSnapshot()
            .firstOrNull { it.cartItemId == cartItemId }
            ?: return
        val decoded = try {
            json.decodeFromString<CartItem>(existing.payloadJson)
        } catch (e: Exception) {
            monitor.reportCorruption(e, StoredData.PERSONAL)
            return
        }
        val newQty = decoded.quantity + delta
        if (newQty <= 0) {
            dao.deleteCartItem(cartItemId)
        } else {
            val updated = decoded.copy(quantity = newQty)
            dao.upsertCartItem(existing.copy(payloadJson = json.encodeToString(updated)))
        }
    }

    /**
     * Idempotent order submission (Specification §5.5, §13.1–13.3, §15.1, §15.4).
     * Revalidates location capabilities, product stock, table token (when table delivery is chosen),
     * deduplicates repeated `idempotencyKey` submissions, and creates an opaque rotating QR token.
     */
    suspend fun placeOrder(idempotencyKey: String): PlaceOrderResult = orderMutex.withLock {
        require(idempotencyKey.isNotBlank()) { "idempotencyKey must not be blank" }

        // 1. Idempotency check: repeated taps or network retries return the original confirmed order
        dao.getOrderByIdempotencyKey(idempotencyKey)?.let { existingRow ->
            val existingOrder = decodeOrder(existingRow)
                ?: return@withLock PlaceOrderResult.ValidationFailed("Your order was placed but can't be shown. Please contact the store.")
            return@withLock PlaceOrderResult.Confirmed(order = existingOrder, wasDeduplicated = true)
        }

        val quote = cartQuoteFlow.first()
        if (quote.items.isEmpty()) {
            return@withLock PlaceOrderResult.ValidationFailed("Your cart is empty.")
        }
        if (quote.unavailableItemReasons.isNotEmpty()) {
            val firstReason = quote.unavailableItemReasons.values.first()
            return@withLock PlaceOrderResult.ValidationFailed(firstReason)
        }

        val location = selectedLocationFlow.first()
            ?: return@withLock PlaceOrderResult.ValidationFailed("Choose a store before placing your order.")
        // The store can change between the two reads; never charge one store's tax for another's order.
        val mode = quote.serviceMode?.takeIf { quote.locationId == location.locationId }
            ?: return@withLock PlaceOrderResult.ValidationFailed("Your store changed. Check your order and try again.")
        if (!location.isTakingOrders || location.taxRate == null) {
            return@withLock PlaceOrderResult.ValidationFailed("${location.displayName} isn't taking orders right now.")
        }
        if (quote.previousUnitPrices.isNotEmpty()) {
            return@withLock PlaceOrderResult.ValidationFailed("Some prices changed. Review them before placing your order.")
        }

        val tableToken = preferencesRepository.activeTableTokenFlow.first()
        if (mode == ServiceMode.CAFE_TABLE_DELIVERY) {
            if (tableToken == null || tableToken !in location.validTableTokens) {
                return@withLock PlaceOrderResult.ValidationFailed(
                    "Scan a valid table QR token at ${location.displayName} before placing a Table Delivery order."
                )
            }
        }

        val paymentMethod = preferencesRepository.selectedPaymentMethodFlow.first()
        val session = preferencesRepository.customerSessionFlow.first()
        val nowMs = System.currentTimeMillis()
        val pickupCode = java.security.SecureRandom().nextInt(9000).plus(1000).toString()
        val orderNumber = "ZB-" + java.util.UUID.randomUUID().toString().take(8).uppercase()
        val opaqueQrToken = "ZB-PKP-" + HashUtils.calculateSha256("$idempotencyKey:$nowMs")
            .take(12)
            .uppercase()

        val pickupPoint = if (mode == ServiceMode.CAFE_TABLE_DELIVERY) {
            "Table ${tableToken.orEmpty().removePrefix("ZB-TABLE-")}"
        } else {
            location.pickupPointFor(mode)
        }

        val pointsEarned = if (session.isGuest) 0 else RewardsCalculator.calculateEarnedPoints(quote.totalCents)

        val confirmedOrder = Order(
            orderId = "ord_${UUID.randomUUID().toString().take(8)}",
            displayOrderNumber = orderNumber,
            pickupCode = pickupCode,
            rotatingQrToken = opaqueQrToken,
            idempotencyKey = idempotencyKey,
            locationId = location.locationId,
            locationName = location.displayName,
            locationAddress = location.addressLine,
            serviceMode = mode,
            tableToken = tableToken,
            items = quote.items,
            subtotalCents = quote.subtotalCents,
            discountCents = quote.rewardDiscountCents,
            taxCents = quote.estimatedTaxCents,
            totalPaidCents = quote.totalCents,
            pointsEarned = pointsEarned,
            pointsRedeemed = quote.redeemedPoints,
            paymentMethodLabel = paymentMethod.displayName,
            paymentReference = "pay_${paymentMethod.tokenId}_${pickupCode}",
            orderStatus = OrderStatus.CONFIRMED,
            pickupPointLabel = pickupPoint,
            pickupInstructions = location.pickupInstructionFor(mode),
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs
        )

        val points = buildList {
            if (confirmedOrder.pointsRedeemed > 0) {
                add(pointsEntry("pt_red_${confirmedOrder.orderId}", "Redeemed on $orderNumber", -confirmedOrder.pointsRedeemed, nowMs - 1L))
            }
            if (pointsEarned > 0) {
                add(pointsEntry("pt_earn_${confirmedOrder.orderId}", "${location.displayName} ($orderNumber)", pointsEarned, nowMs))
            }
        }
        dao.placeOrder(confirmedOrder.toEntity(), points)
        // Stored outside the database. If this is missed, the reward is still shown as selected in the next cart.
        preferencesRepository.setAppliedRewardId(null)

        PlaceOrderResult.Confirmed(order = confirmedOrder, wasDeduplicated = false)
    }

    /** Debug stand-in for store updates. Leaves [OrderStatus.READY_FOR_ARRIVAL] to [confirmArrival]. */
    suspend fun advanceOrderLifecycle(orderId: String): Order? = orderMutex.withLock {
        val order = findOrder(orderId) ?: return@withLock null
        val nextStatus = when (order.orderStatus) {
            OrderStatus.CONFIRMED, OrderStatus.QUEUED -> OrderStatus.IN_PREPARATION
            OrderStatus.IN_PREPARATION -> OrderStatus.QUALITY_CHECK
            OrderStatus.QUALITY_CHECK ->
                if (order.serviceMode == ServiceMode.DRIVE_THROUGH) OrderStatus.READY_FOR_ARRIVAL
                else OrderStatus.READY_FOR_PICKUP
            OrderStatus.ARRIVAL_CONFIRMED -> OrderStatus.AT_PICKUP_POINT
            OrderStatus.READY_FOR_PICKUP, OrderStatus.AT_PICKUP_POINT -> OrderStatus.COMPLETED
            else -> return@withLock order
        }
        order.movedTo(nextStatus).also { dao.upsertOrder(it.toEntity()) }
    }

    /**
     * Checks a customer in at the drive-through. [code] is either the code posted at that store's arrival point or
     * the order's own pickup code.
     */
    suspend fun confirmArrival(orderId: String, code: String): Result<Order> = orderMutex.withLock {
        val order = findOrder(orderId) ?: return@withLock failure("This order isn't on this phone.")
        when (order.orderStatus) {
            OrderStatus.READY_FOR_ARRIVAL -> Unit
            OrderStatus.ARRIVAL_CONFIRMED, OrderStatus.AT_PICKUP_POINT -> return@withLock failure("You're already checked in.")
            else -> return@withLock failure("This order isn't ready for arrival check-in.")
        }
        val arrivalTokens = catalogRepository.locationsFlow.first()
            .firstOrNull { it.locationId == order.locationId }?.arrivalTokens.orEmpty()
        val entered = code.trim()
        if (entered != order.pickupCode && arrivalTokens.none { it.equals(entered, ignoreCase = true) }) {
            return@withLock failure("That code doesn't match ${order.locationName} or this order.")
        }
        Result.success(order.movedTo(OrderStatus.AT_PICKUP_POINT).also { dao.upsertOrder(it.toEntity()) })
    }

    /** Cancels an order that isn't being made yet, returning redeemed points and taking back earned ones. */
    suspend fun requestCancelOrder(orderId: String): Result<Order> = orderMutex.withLock {
        val order = findOrder(orderId) ?: return@withLock failure("This order isn't on this phone.")
        // Spec §5.5: Orders cannot be canceled once brewing/preparation starts
        if (order.orderStatus != OrderStatus.CONFIRMED && order.orderStatus != OrderStatus.QUEUED) {
            return@withLock failure("Preparation has already completed or started; please use Order Help for support.")
        }
        val canceled = order.copy(orderStatus = OrderStatus.CANCELED, updatedAtEpochMs = System.currentTimeMillis())
        val points = buildList {
            val now = canceled.updatedAtEpochMs
            if (order.pointsRedeemed > 0) {
                add(pointsEntry("pt_cancel_red_$orderId", "Returned from ${order.displayOrderNumber}", order.pointsRedeemed, now))
            }
            if (order.pointsEarned > 0) {
                add(pointsEntry("pt_cancel_earn_$orderId", "Canceled ${order.displayOrderNumber}", -order.pointsEarned, now))
            }
        }
        dao.saveOrderWithPoints(canceled.toEntity(), points)
        Result.success(canceled)
    }

    private fun failure(message: String): Result<Order> = Result.failure(IllegalStateException(message))

    private suspend fun findOrder(orderId: String): Order? = dao.getOrderById(orderId)?.let(::decodeOrder)

    private fun decodeOrder(row: OrderEntity): Order? =
        runCatching { json.decodeFromString<Order>(row.payloadJson) }
            .onFailure { monitor.reportCorruption(it, StoredData.PERSONAL) }
            .getOrNull()

    private fun Order.toEntity() = OrderEntity(
        orderId = orderId,
        idempotencyKey = idempotencyKey,
        createdAtEpochMs = createdAtEpochMs,
        statusName = orderStatus.name,
        payloadJson = json.encodeToString(this)
    )

    /** Changes status and replaces the QR token, so an older screenshot of the code stops matching. */
    private fun Order.movedTo(status: OrderStatus): Order {
        val now = System.currentTimeMillis()
        return copy(
            orderStatus = status,
            rotatingQrToken = "ZB-PKP-" + HashUtils.calculateSha256("$orderId:$now").take(12).uppercase(),
            updatedAtEpochMs = now
        )
    }

    private fun pointsEntry(id: String, title: String, delta: Int, atMs: Long): PointsTransactionEntity {
        val transaction = PointsTransaction(id, title, delta, timestampLabel = "Just now", epochMs = atMs)
        return PointsTransactionEntity(id, atMs, json.encodeToString(transaction))
    }

    /**
     * Revalidates every item against current location menu, prices, modifiers & station capability
     * before adding to cart; never silently substitutes an unavailable drink (Specification §5.7).
     */
    suspend fun reorderValidated(itemsToReorder: List<CartItem>): ReorderValidationResult {
        val productsById = dao.getProductsSnapshot()
            .mapNotNull { try { json.decodeFromString<Product>(it.payloadJson) } catch (e: Exception) { monitor.reportCorruption(e, StoredData.CATALOG); null } }
            .associateBy { it.productId }
        val currentLocation = selectedLocationFlow.first()
        val mode = currentLocation?.serviceModeOrDefault(preferencesRepository.selectedServiceModeFlow.first())

        var addedCount = 0
        val skippedNames = mutableListOf<String>()

        for (priorItem in itemsToReorder) {
            val liveProduct = productsById[priorItem.productId]
            val isOrderable = liveProduct != null &&
                unavailableReason(liveProduct, currentLocation, mode) == null &&
                currentUnitPrice(liveProduct, priorItem) != null
            val wasAdded = isOrderable && addOrUpdateCustomizedProduct(
                product = liveProduct,
                selectedOptionsByGroup = priorItem.selectedOptionsByGroup,
                quantity = priorItem.quantity
            ).isSuccess
            if (wasAdded) addedCount++ else skippedNames.add(priorItem.productName)
        }

        val message = when {
            skippedNames.isEmpty() -> "Added to your cart at current prices."
            addedCount == 0 -> "${skippedNames.joinToString()} currently unavailable${currentLocation?.let { " at ${it.displayName}" }.orEmpty()}."
            else -> "Added $addedCount item(s). Unavailable right now: ${skippedNames.joinToString()}."
        }
        return ReorderValidationResult(
            addedItemsCount = addedCount,
            unavailableProductNames = skippedNames,
            message = message
        )
    }

    fun buildTimelineFor(order: Order): List<OrderTimelineStep> {
        return when (order.serviceMode) {
            ServiceMode.DRIVE_THROUGH -> {
                val stage = when (order.orderStatus) {
                    OrderStatus.CONFIRMED, OrderStatus.QUEUED -> 1
                    OrderStatus.IN_PREPARATION, OrderStatus.QUALITY_CHECK -> 2
                    OrderStatus.READY_FOR_ARRIVAL -> 3
                    OrderStatus.ARRIVAL_CONFIRMED, OrderStatus.AT_PICKUP_POINT -> 4
                    OrderStatus.COMPLETED -> 5
                    else -> 1
                }
                listOf(
                    OrderTimelineStep("Order confirmed & queued", isCompleted = stage >= 1, isCurrent = stage == 1),
                    OrderTimelineStep("Crafted & quality check complete", isCompleted = stage >= 3, isCurrent = stage == 2),
                    OrderTimelineStep(
                        label = if (stage >= 4) "Arrived · Collect at ${order.pickupPointLabel}"
                        else "Ready for arrival at ${order.pickupPointLabel}",
                        isCompleted = stage >= 5,
                        isCurrent = stage == 3 || stage == 4
                    )
                )
            }
            else -> {
                val stage = when (order.orderStatus) {
                    OrderStatus.CONFIRMED, OrderStatus.QUEUED -> 1
                    OrderStatus.IN_PREPARATION, OrderStatus.QUALITY_CHECK -> 2
                    OrderStatus.READY_FOR_PICKUP -> 3
                    OrderStatus.COMPLETED -> 4
                    else -> 1
                }
                listOf(
                    OrderTimelineStep("Order confirmed & queued", isCompleted = stage >= 1, isCurrent = stage == 1),
                    OrderTimelineStep("Handcrafting & quality check", isCompleted = stage >= 3, isCurrent = stage == 2),
                    OrderTimelineStep("Ready at ${order.pickupPointLabel}", isCompleted = stage >= 4, isCurrent = stage == 3)
                )
            }
        }
    }

    suspend fun toggleFavoriteDrink(
        product: Product,
        selectedOptionsByGroup: Map<String, List<String>>
    ): Boolean {
        if (product.isPlaceholder) return false
        val existing = dao.getFavoriteByProductId(product.productId)
        return if (existing != null) {
            dao.deleteFavoriteByProductId(product.productId)
            false
        } else {
            val evaluated = CustomizationCalculator.evaluate(product, selectedOptionsByGroup)
            val preset = FavoriteDrinkPreset(
                favoriteId = "fav_${product.productId}",
                productId = product.productId,
                productName = product.name,
                customizationSummary = evaluated.summaryText,
                selectedOptionsByGroup = evaluated.selectedOptionsByGroup,
                unitPriceCents = evaluated.unitPriceCents
            )
            dao.upsertFavorite(
                FavoriteDrinkEntity(
                    favoriteId = preset.favoriteId,
                    productId = product.productId,
                    savedAtEpochMs = System.currentTimeMillis(),
                    payloadJson = json.encodeToString(preset)
                )
            )
            true
        }
    }

    suspend fun toggleAcademyLessonCompleted(lessonId: String, completed: Boolean, bookmarked: Boolean) {
        dao.upsertAcademyProgress(
            AcademyProgressEntity(
                lessonId = lessonId,
                isCompleted = completed,
                isBookmarked = bookmarked,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun createSupportCase(
        orderNumber: String?,
        issueType: SupportIssueType,
        notes: String
    ): SupportCase {
        val now = System.currentTimeMillis()
        val supportCase = SupportCase(
            caseId = "CASE-${((now % 8999) + 1000)}",
            orderNumber = orderNumber,
            issueType = issueType,
            notes = notes.ifBlank { "Submitted from ZoeBrew mobile app" },
            statusLabel = "Saved on this phone · not sent yet",
            createdAtEpochMs = now
        )
        dao.insertSupportCase(
            SupportCaseEntity(
                caseId = supportCase.caseId,
                createdAtEpochMs = now,
                payloadJson = json.encodeToString(supportCase)
            )
        )
        return supportCase
    }

    /** Signs a member in, first removing anything a different member left on this phone. */
    suspend fun signInMember(displayName: String, email: String) {
        val previousEmail = preferencesRepository.lastMemberEmailFlow.first()
        if (previousEmail != null && !previousEmail.equals(email.trim(), ignoreCase = true)) {
            dao.clearOrders()
            dao.clearPointsTransactions()
            dao.clearFavorites()
            dao.clearAcademyProgress()
            dao.clearSupportCases()
        }
        preferencesRepository.signInMember(displayName, email)
    }

    suspend fun requestAccountDeletion() {
        dao.clearPersonalAccountData()
        preferencesRepository.wipeAccountPreferences()
    }
}
