package com.zoewave.probase.zoebrew.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zoewave.probase.zoebrew.data.catalog.ZoeBrewSeedCatalog
import com.zoewave.probase.zoebrew.model.CustomerSession
import com.zoewave.probase.zoebrew.model.DietaryPreferenceTag
import com.zoewave.probase.zoebrew.model.NotificationPreferences
import com.zoewave.probase.zoebrew.model.PaymentMethodOption
import com.zoewave.probase.zoebrew.model.RewardsAccount
import com.zoewave.probase.zoebrew.model.ServiceMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zoeBrewDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "zoebrew_user_preferences"
)

@Singleton
class ZoeBrewPreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.zoeBrewDataStore)

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val IS_GUEST = booleanPreferencesKey("is_guest")
        val MEMBER_NAME = stringPreferencesKey("member_name")
        val MEMBER_EMAIL = stringPreferencesKey("member_email")
        val SELECTED_LOCATION_ID = stringPreferencesKey("selected_location_id")
        val SELECTED_SERVICE_MODE = stringPreferencesKey("selected_service_mode")
        val ACTIVE_TABLE_TOKEN = stringPreferencesKey("active_table_token")
        val POINTS_BALANCE = intPreferencesKey("points_balance")
        val REDEEM_REWARD_ID = stringPreferencesKey("redeem_reward_id")
        val PAYMENT_TOKEN_ID = stringPreferencesKey("payment_token_id")
        val DIETARY_TAGS = stringSetPreferencesKey("dietary_tags")
        val NOTIF_ESSENTIAL = booleanPreferencesKey("notif_essential")
        val NOTIF_ARRIVAL = booleanPreferencesKey("notif_arrival")
        val NOTIF_PROMO = booleanPreferencesKey("notif_promo")
        val QUIET_HOURS = booleanPreferencesKey("quiet_hours")
        val SYNCED_CATALOG_VERSION = intPreferencesKey("synced_catalog_version")
        val LAST_CDN_SYNC_STATUS = stringPreferencesKey("last_cdn_sync_status")
        val CATALOG_ORIGIN = stringPreferencesKey("catalog_origin")
    }

    val customerSessionFlow: Flow<CustomerSession> = dataStore.data.map { prefs ->
        val isGuest = prefs[Keys.IS_GUEST] ?: true
        val fullName = if (isGuest) "Guest Explorer" else prefs[Keys.MEMBER_NAME].orEmpty().ifBlank { "ZoeBrew Member" }
        val parts = fullName.trim().split(" ").filter { it.isNotBlank() }
        val firstName = parts.first()
        val initials = parts.take(2).joinToString("") { it.first().uppercase() }
        val email = if (isGuest) "Browsing as Guest · Sign in for ZoeBrew Rewards"
        else prefs[Keys.MEMBER_EMAIL].orEmpty()

        CustomerSession(
            isGuest = isGuest,
            customerId = if (isGuest) "guest_session_local" else "member_session_local",
            displayName = fullName,
            firstName = firstName,
            initials = initials,
            email = email,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
        )
    }

    /** Email of the last member on this phone, kept after sign-out so their data can be recognised. */
    val lastMemberEmailFlow: Flow<String?> = dataStore.data.map { prefs -> prefs[Keys.MEMBER_EMAIL] }

    val selectedLocationIdFlow: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.SELECTED_LOCATION_ID] ?: "loc_marina_dt"
    }

    val selectedServiceModeFlow: Flow<ServiceMode> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.SELECTED_SERVICE_MODE]
        ServiceMode.entries.firstOrNull { it.name == raw } ?: ServiceMode.DRIVE_THROUGH
    }

    val activeTableTokenFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_TABLE_TOKEN]?.takeIf { it.isNotBlank() }
    }

    val rewardsAccountFlow: Flow<RewardsAccount> = dataStore.data.map { prefs ->
        val isGuest = prefs[Keys.IS_GUEST] ?: true
        val pts = if (isGuest) 0 else (prefs[Keys.POINTS_BALANCE] ?: 0)
        RewardsAccount(
            pointsBalance = pts,
            tierTitle = if (isGuest) "Guest" else "Botanical Member",
            nextMilestonePoints = 500,
            nextMilestoneRewardTitle = "Free Signature Beverage"
        )
    }

    val appliedRewardIdFlow: Flow<String?> = dataStore.data.map { prefs ->
        val isGuest = prefs[Keys.IS_GUEST] ?: true
        if (isGuest) null else prefs[Keys.REDEEM_REWARD_ID]?.takeIf { it != "NONE" }
    }

    val selectedPaymentMethodFlow: Flow<PaymentMethodOption> = dataStore.data.map { prefs ->
        val tokenId = prefs[Keys.PAYMENT_TOKEN_ID] ?: ZoeBrewSeedCatalog.paymentMethods.first().tokenId
        ZoeBrewSeedCatalog.paymentMethods.firstOrNull { it.tokenId == tokenId }
            ?: ZoeBrewSeedCatalog.paymentMethods.first()
    }

    val dietaryPreferencesFlow: Flow<Set<DietaryPreferenceTag>> = dataStore.data.map { prefs ->
        prefs[Keys.DIETARY_TAGS].orEmpty().mapNotNull { name ->
            DietaryPreferenceTag.entries.firstOrNull { it.name == name }
        }.toSet()
    }

    val notificationPreferencesFlow: Flow<NotificationPreferences> = dataStore.data.map { prefs ->
        NotificationPreferences(
            essentialOrderUpdates = prefs[Keys.NOTIF_ESSENTIAL] ?: true,
            arrivalAndPickupReminders = prefs[Keys.NOTIF_ARRIVAL] ?: true,
            promotionalOffersOptIn = prefs[Keys.NOTIF_PROMO] ?: false,
            quietHoursEnabled = prefs[Keys.QUIET_HOURS] ?: true
        )
    }

    val syncedCatalogVersionFlow: Flow<Int> = dataStore.data.map { prefs ->
        prefs[Keys.SYNCED_CATALOG_VERSION] ?: 1
    }

    val lastCdnSyncStatusFlow: Flow<String> = dataStore.data.map { prefs ->
        prefs[Keys.LAST_CDN_SYNC_STATUS] ?: "Verified Seed Catalog v1 (Ed25519 + Zstd Ready)"
    }

    val catalogOriginFlow: Flow<com.zoewave.probase.zoebrew.model.CatalogOrigin> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.CATALOG_ORIGIN]
        if (raw != null) {
            runCatching { com.zoewave.probase.zoebrew.model.CatalogOrigin.valueOf(raw) }.getOrDefault(com.zoewave.probase.zoebrew.model.CatalogOrigin.NONE)
        } else {
            com.zoewave.probase.zoebrew.model.CatalogOrigin.NONE
        }
    }

    suspend fun setCatalogOrigin(origin: com.zoewave.probase.zoebrew.model.CatalogOrigin) {
        dataStore.edit { prefs ->
            prefs[Keys.CATALOG_ORIGIN] = origin.name
        }
    }

    suspend fun completeOnboardingAsGuest() {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
            prefs[Keys.IS_GUEST] = true
        }
    }

    suspend fun signInMember(displayName: String, email: String) {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = true
            prefs[Keys.IS_GUEST] = false
            if (!prefs[Keys.MEMBER_EMAIL].equals(email.trim(), ignoreCase = true)) {
                prefs.remove(Keys.POINTS_BALANCE)
                prefs.remove(Keys.REDEEM_REWARD_ID)
            }
            prefs[Keys.MEMBER_NAME] = displayName.trim()
            prefs[Keys.MEMBER_EMAIL] = email.trim()
        }
    }

    suspend fun signOutToGuest() {
        dataStore.edit { prefs ->
            prefs[Keys.IS_GUEST] = true
            prefs[Keys.REDEEM_REWARD_ID] = "NONE"
        }
    }

    suspend fun selectLocationAndMode(
        locationId: String,
        serviceMode: ServiceMode,
        tableToken: String? = null
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.SELECTED_LOCATION_ID] = locationId
            prefs[Keys.SELECTED_SERVICE_MODE] = serviceMode.name
            prefs[Keys.ACTIVE_TABLE_TOKEN] = tableToken.orEmpty()
        }
    }

    suspend fun setAppliedRewardId(rewardId: String?) {
        dataStore.edit { prefs ->
            prefs[Keys.REDEEM_REWARD_ID] = rewardId ?: "NONE"
        }
    }

    suspend fun adjustPointsBalance(delta: Int) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.POINTS_BALANCE] ?: 0
            prefs[Keys.POINTS_BALANCE] = (current + delta).coerceAtLeast(0)
        }
    }

    suspend fun selectPaymentMethod(tokenId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.PAYMENT_TOKEN_ID] = tokenId
        }
    }

    suspend fun toggleDietaryPreference(tag: DietaryPreferenceTag) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.DIETARY_TAGS].orEmpty().toMutableSet()
            if (!current.add(tag.name)) {
                current.remove(tag.name)
            }
            prefs[Keys.DIETARY_TAGS] = current
        }
    }

    suspend fun updateNotificationPreferences(updated: NotificationPreferences) {
        dataStore.edit { prefs ->
            prefs[Keys.NOTIF_ESSENTIAL] = updated.essentialOrderUpdates
            prefs[Keys.NOTIF_ARRIVAL] = updated.arrivalAndPickupReminders
            prefs[Keys.NOTIF_PROMO] = updated.promotionalOffersOptIn
            prefs[Keys.QUIET_HOURS] = updated.quietHoursEnabled
        }
    }

    suspend fun recordCdnSyncResult(version: Int, statusSummary: String) {
        dataStore.edit { prefs ->
            prefs[Keys.SYNCED_CATALOG_VERSION] = version
            prefs[Keys.LAST_CDN_SYNC_STATUS] = statusSummary
        }
    }

    /** Clears personal data but keeps catalog sync state, because the catalog itself stays in Room. */
    suspend fun wipeAccountPreferences() {
        dataStore.edit { prefs ->
            val catalogOrigin = prefs[Keys.CATALOG_ORIGIN]
            val catalogVersion = prefs[Keys.SYNCED_CATALOG_VERSION]
            val syncStatus = prefs[Keys.LAST_CDN_SYNC_STATUS]
            prefs.clear()
            catalogOrigin?.let { prefs[Keys.CATALOG_ORIGIN] = it }
            catalogVersion?.let { prefs[Keys.SYNCED_CATALOG_VERSION] = it }
            syncStatus?.let { prefs[Keys.LAST_CDN_SYNC_STATUS] = it }
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = false
            prefs[Keys.IS_GUEST] = true
        }
    }
}
