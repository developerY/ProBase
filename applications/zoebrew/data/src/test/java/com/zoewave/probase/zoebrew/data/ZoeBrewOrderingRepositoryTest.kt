package com.zoewave.probase.zoebrew.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewOfflinePreviewProvider
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.data.domain.CustomizationCalculator
import com.zoewave.probase.zoebrew.data.domain.RewardsCalculator
import com.zoewave.probase.zoebrew.data.repository.DataCorruptionMonitor
import com.zoewave.probase.zoebrew.data.repository.PlaceOrderResult
import com.zoewave.probase.zoebrew.data.repository.StoredData
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewCatalogSyncRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewOrderingRepository
import com.zoewave.probase.zoebrew.data.repository.ZoeBrewPreferencesRepository
import com.zoewave.probase.zoebrew.db.CartItemEntity
import com.zoewave.probase.zoebrew.db.OrderEntity
import com.zoewave.probase.zoebrew.db.PointsTransactionEntity
import com.zoewave.probase.zoebrew.db.ProductEntity
import com.zoewave.probase.zoebrew.db.ZoeBrewDao
import com.zoewave.probase.zoebrew.model.Order
import com.zoewave.probase.zoebrew.model.OrderStatus
import com.zoewave.probase.zoebrew.model.PointsTransaction
import com.zoewave.probase.zoebrew.model.Product
import com.zoewave.probase.zoebrew.model.ServiceMode
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ZoeBrewOrderingRepositoryTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private val json = Json { ignoreUnknownKeys = true }
    private val bundle = ZoeBrewSeedCatalog.buildDefaultBundle()
    private val stores = MutableStateFlow(bundle.locations)
    private val products = MutableStateFlow(bundle.products)
    private val driveThrough = bundle.locations.single { it.locationId == "loc_marina_dt" }
    private val cafe = bundle.locations.single { it.locationId == "loc_hayes_cafe" }
    private val monitor = DataCorruptionMonitor()

    private val cart = MutableStateFlow(emptyList<CartItemEntity>())
    private val orders = MutableStateFlow(emptyList<OrderEntity>())
    private val points = MutableStateFlow(emptyList<PointsTransactionEntity>())
    private val dao = mockk<ZoeBrewDao>(relaxed = true) {
        every { observeCartItems() } returns cart
        every { observeOrders() } returns orders
        every { observePointsTransactions() } returns points
        coEvery { getCartItemsSnapshot() } answers { cart.value }
        coEvery { upsertCartItem(any()) } answers { putCartItems(listOf(firstArg())) }
        coEvery { upsertCartItems(any()) } answers { putCartItems(firstArg()) }
        coEvery { clearCart() } answers { cart.value = emptyList() }
        coEvery { upsertOrder(any()) } answers {
            val row = firstArg<OrderEntity>()
            orders.update { rows -> rows.filter { it.orderId != row.orderId } + row }
        }
        coEvery { insertPointsTransactions(any()) } answers {
            val new = firstArg<List<PointsTransactionEntity>>()
            points.update { rows -> rows.filter { row -> new.none { it.transactionId == row.transactionId } } + new }
        }
        coEvery { getOrderById(any()) } answers { orders.value.firstOrNull { it.orderId == firstArg() } }
        coEvery { getOrderByIdempotencyKey(any()) } answers { orders.value.firstOrNull { it.idempotencyKey == firstArg() } }
        coEvery { getProductsSnapshot() } answers {
            products.value.map { ProductEntity(it.productId, it.categoryId.id, 0, json.encodeToString(it)) }
        }
        coEvery { saveOrderWithPoints(any(), any()) } answers { callOriginal() }
        coEvery { placeOrder(any(), any()) } answers { callOriginal() }
    }
    private val catalog = mockk<ZoeBrewCatalogSyncRepository> {
        every { locationsFlow } returns stores
        every { productsFlow } returns products
        every { rewardCatalogueFlow } returns flowOf(bundle.rewardCatalogue)
    }
    private lateinit var prefs: ZoeBrewPreferencesRepository

    private fun putCartItems(new: List<CartItemEntity>) =
        cart.update { rows -> rows.filter { row -> new.none { it.cartItemId == row.cartItemId } } + new }

    private fun TestScope.newRepository(): ZoeBrewOrderingRepository {
        prefs = ZoeBrewPreferencesRepository(
            PreferenceDataStoreFactory.create(scope = backgroundScope) { File(tempFolder.root, "test.preferences_pb") }
        )
        return ZoeBrewOrderingRepository(dao, catalog, prefs, json, monitor)
    }

    private fun orderable(mode: ServiceMode) = products.value.first {
        !it.isSoldOut && mode in it.supportedServiceModes && driveThrough.supportsEquipment(it.requiredEquipment) &&
            cafe.supportsEquipment(it.requiredEquipment)
    }

    private fun defaults(product: Product) = CustomizationCalculator.defaultSelections(product)

    private suspend fun ZoeBrewOrderingRepository.addDrink(mode: ServiceMode = ServiceMode.DRIVE_THROUGH): Product {
        val product = orderable(mode)
        assertTrue(addOrUpdateCustomizedProduct(product, defaults(product)).isSuccess)
        return product
    }

    private suspend fun ZoeBrewOrderingRepository.placeDriveThroughOrder(key: String = "key"): Order {
        selectLocationAndMode(driveThrough, ServiceMode.DRIVE_THROUGH)
        addDrink()
        return (placeOrder(key) as PlaceOrderResult.Confirmed).order
    }

    private suspend fun givePoints(amount: Int) = dao.insertPointsTransactions(
        listOf(PointsTransactionEntity("gift", 1, json.encodeToString(PointsTransaction("gift", "Gift", amount, "", 1))))
    )

    private fun changePrice(product: Product, delta: Long) = products.update { list ->
        list.map { if (it.productId == product.productId) it.copy(basePriceCents = it.basePriceCents + delta) else it }
    }

    @Test
    fun `points are earned per twenty cents`() {
        assertEquals(51, RewardsCalculator.calculateEarnedPoints(1020L))
    }

    @Test
    fun `nothing is assumed until a store is chosen`() = runTest {
        val repo = newRepository()
        repo.addDrink()

        val quote = repo.cartQuoteFlow.first()
        assertNull(quote.locationId)
        assertNull(quote.serviceMode)
        assertEquals(0L, quote.estimatedTaxCents)
        assertFalse(quote.canCheckout)
        assertTrue(repo.placeOrder("key") is PlaceOrderResult.ValidationFailed)
        assertTrue(orders.value.isEmpty())
    }

    @Test
    fun `a store without a tax rate cannot take orders`() = runTest {
        val repo = newRepository()
        stores.value = listOf(driveThrough.copy(taxRate = null))
        repo.selectLocationAndMode(driveThrough, ServiceMode.DRIVE_THROUGH)
        repo.addDrink()

        assertTrue(repo.placeOrder("key") is PlaceOrderResult.ValidationFailed)
        assertTrue(orders.value.isEmpty())
    }

    @Test
    fun `pickup point comes from the store`() = runTest {
        val repo = newRepository()
        stores.value = listOf(driveThrough.copy(pickupPointByMode = mapOf(ServiceMode.DRIVE_THROUGH to "Window 7")))

        assertEquals("Window 7", repo.placeDriveThroughOrder().pickupPointLabel)
    }

    @Test
    fun `price change blocks checkout until accepted`() = runTest {
        val repo = newRepository()
        repo.selectLocationAndMode(driveThrough, ServiceMode.DRIVE_THROUGH)
        val product = repo.addDrink()
        val oldPrice = repo.cartItemsFlow.first().single().unitPriceCents
        changePrice(product, 75)

        val changed = repo.cartQuoteFlow.first()
        assertEquals(oldPrice + 75, changed.items.single().unitPriceCents)
        assertEquals(oldPrice, changed.previousUnitPrices.values.single())
        assertFalse(changed.canCheckout)
        assertTrue(repo.placeOrder("key") is PlaceOrderResult.ValidationFailed)

        repo.acceptCurrentPrices()

        assertTrue(repo.cartQuoteFlow.first().canCheckout)
        val order = (repo.placeOrder("key") as PlaceOrderResult.Confirmed).order
        assertEquals(oldPrice + 75, order.subtotalCents)
    }

    @Test
    fun `an option that left the menu makes the item unavailable`() = runTest {
        val repo = newRepository()
        repo.selectLocationAndMode(driveThrough, ServiceMode.DRIVE_THROUGH)
        val product = products.value.first { p ->
            !p.isSoldOut && ServiceMode.DRIVE_THROUGH in p.supportedServiceModes &&
                driveThrough.supportsEquipment(p.requiredEquipment) && defaults(p).values.any { it.isNotEmpty() }
        }
        repo.addOrUpdateCustomizedProduct(product, defaults(product))
        products.update { list ->
            list.map { p -> if (p.productId == product.productId) p.copy(modifierGroups = emptyList()) else p }
        }

        assertEquals(1, repo.cartQuoteFlow.first().unavailableItemReasons.size)
        val previous = repo.cartItemsFlow.first()
        assertEquals(0, repo.reorderValidated(previous).addedItemsCount)
    }

    @Test
    fun `placing an order saves it, its points and the empty cart in one write`() = runTest {
        val repo = newRepository()
        repo.signInMember("Ada Byron", "ada@example.com")
        givePoints(500)
        val reward = bundle.rewardCatalogue.first { it.pointsCost <= 500 && it.discountCents > 0 }
        prefs.setAppliedRewardId(reward.rewardId)

        val order = repo.placeDriveThroughOrder()

        coVerify(exactly = 1) { dao.placeOrder(any(), any()) }
        assertTrue(cart.value.isEmpty())
        assertEquals(reward.pointsCost, order.pointsRedeemed)
        assertEquals(500 - reward.pointsCost + order.pointsEarned, repo.rewardsAccountFlow.first().pointsBalance)
        assertNull(prefs.appliedRewardIdFlow.first())
    }

    @Test
    fun `failed write leaves cart, reward and points alone`() = runTest {
        val repo = newRepository()
        repo.signInMember("Ada Byron", "ada@example.com")
        givePoints(500)
        val reward = bundle.rewardCatalogue.first { it.pointsCost <= 500 }
        prefs.setAppliedRewardId(reward.rewardId)
        repo.selectLocationAndMode(driveThrough, ServiceMode.DRIVE_THROUGH)
        repo.addDrink()
        coEvery { dao.placeOrder(any(), any()) } throws IllegalStateException("disk full")

        assertTrue(runCatching { repo.placeOrder("key") }.isFailure)

        assertEquals(1, cart.value.size)
        assertEquals(reward.rewardId, prefs.appliedRewardIdFlow.first())
        assertEquals(500, repo.rewardsAccountFlow.first().pointsBalance)
    }

    @Test
    fun `same key returns the first order`() = runTest {
        val repo = newRepository()
        val first = repo.placeDriveThroughOrder()
        val again = repo.placeOrder("key") as PlaceOrderResult.Confirmed

        assertTrue(again.wasDeduplicated)
        assertEquals(first.orderId, again.order.orderId)
        assertEquals(1, orders.value.size)
    }

    @Test
    fun `canceling a drive-through order restores the points balance once`() = runTest {
        val repo = newRepository()
        repo.signInMember("Ada Byron", "ada@example.com")
        givePoints(500)
        prefs.setAppliedRewardId(bundle.rewardCatalogue.first { it.pointsCost <= 500 }.rewardId)
        val order = repo.placeDriveThroughOrder()

        assertEquals(OrderStatus.CANCELED, repo.requestCancelOrder(order.orderId).getOrThrow().orderStatus)
        assertEquals(500, repo.rewardsAccountFlow.first().pointsBalance)
        assertTrue(repo.requestCancelOrder(order.orderId).isFailure)
        assertEquals(500, repo.rewardsAccountFlow.first().pointsBalance)
    }

    @Test
    fun `an order being made cannot be canceled`() = runTest {
        val repo = newRepository()
        val order = repo.placeDriveThroughOrder()
        repo.advanceOrderLifecycle(order.orderId)

        assertTrue(repo.requestCancelOrder(order.orderId).isFailure)
    }

    @Test
    fun `arrival needs a ready order and a matching code`() = runTest {
        val repo = newRepository()
        val order = repo.placeDriveThroughOrder()
        val storeCode = driveThrough.arrivalTokens.first()
        assertTrue("not ready yet", repo.confirmArrival(order.orderId, storeCode).isFailure)

        repeat(3) { repo.advanceOrderLifecycle(order.orderId) }
        assertEquals(OrderStatus.READY_FOR_ARRIVAL, repo.ordersFlow.first().single().orderStatus)
        assertTrue(repo.confirmArrival(order.orderId, "https://example.com").isFailure)
        assertTrue(repo.confirmArrival(order.orderId, "").isFailure)

        val arrived = repo.confirmArrival(order.orderId, " ${storeCode.lowercase()} ").getOrThrow()
        assertEquals(OrderStatus.AT_PICKUP_POINT, arrived.orderStatus)
        assertTrue("already checked in", repo.confirmArrival(order.orderId, storeCode).isFailure)
    }

    @Test
    fun `pickup code works for arrival but a canceled order stays canceled`() = runTest {
        val repo = newRepository()
        val ready = repo.placeDriveThroughOrder("one")
        repeat(3) { repo.advanceOrderLifecycle(ready.orderId) }
        assertTrue(repo.confirmArrival(ready.orderId, ready.pickupCode).isSuccess)

        val canceled = repo.placeDriveThroughOrder("two")
        repo.requestCancelOrder(canceled.orderId)
        assertTrue(repo.confirmArrival(canceled.orderId, canceled.pickupCode).isFailure)
        assertEquals(
            OrderStatus.CANCELED,
            repo.ordersFlow.first().single { it.orderId == canceled.orderId }.orderStatus
        )
    }

    @Test
    fun `preview items are never saved`() = runTest {
        val repo = newRepository()
        val preview = ZoeBrewOfflinePreviewProvider.previewProducts.first()

        assertTrue(repo.addOrUpdateCustomizedProduct(preview, defaults(preview)).isFailure)
        assertFalse(repo.toggleFavoriteDrink(preview, defaults(preview)))
        repo.selectLocationAndMode(ZoeBrewOfflinePreviewProvider.previewLocations.first(), ServiceMode.DRIVE_THROUGH)

        coVerify(exactly = 0) { dao.upsertCartItem(any()) }
        coVerify(exactly = 0) { dao.upsertFavorite(any()) }
        assertNull(prefs.selectedLocationIdFlow.first())
    }

    @Test
    fun `points stay with their member across sign-out`() = runTest {
        val repo = newRepository()
        repo.signInMember("Ada Byron", "ada@example.com")
        givePoints(300)
        prefs.signOutToGuest()
        assertEquals(0, repo.rewardsAccountFlow.first().pointsBalance)

        repo.signInMember("Ada Byron", "ADA@example.com")
        assertEquals(300, repo.rewardsAccountFlow.first().pointsBalance)
        coVerify(exactly = 0) { dao.clearPointsTransactions() }

        prefs.signOutToGuest()
        repo.signInMember("Grace Hopper", "grace@example.com")
        coVerify(exactly = 1) { dao.clearPointsTransactions() }
    }

    @Test
    fun `unreadable order is skipped and reported`() = runTest {
        val repo = newRepository()
        orders.value = listOf(OrderEntity("bad", "k", 0, "CONFIRMED", "{"))

        assertTrue(repo.ordersFlow.first().isEmpty())
        assertEquals(setOf(StoredData.PERSONAL), monitor.unreadableDataFlow.value)
        assertTrue(repo.requestCancelOrder("bad").isFailure)
    }
}
