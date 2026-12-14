package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import com.example.model.UserRole
import com.example.util.MonetizationEngine
import com.example.util.SubscriptionPlan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mushroom_farm_prefs")

data class FarmPrefSnapshot(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val activeRole: UserRole = UserRole.FARMER,
    val subscriptionPlan: SubscriptionPlan = SubscriptionPlan.FREE,
    val demoProEnabled: Boolean = false,
    val proExpiryDateMillis: Long = 0L,
    val weeklyScanCount: Int = 0,
    val weekStartEpochMs: Long = System.currentTimeMillis(),
    val farmLat: Double? = null,
    val farmLng: Double? = null,
    val farmLocationLabel: String = "",
    val soakEndEpochMs: Long = 0L,
    val simulateFarmEntry: Boolean = false,
    val selectedStateKey: String = "WEST_BENGAL"
)

class LanguagePreferences(private val context: Context) {
    private val keyLanguage = stringPreferencesKey("app_language")
    private val keyRole = stringPreferencesKey("active_role")
    private val keyPlan = stringPreferencesKey("subscription_plan")
    private val keyDemoPro = booleanPreferencesKey("demo_pro_enabled")
    private val keyProExpiryMs = longPreferencesKey("pro_expiry_ms")
    private val keyWeeklyScanCount = intPreferencesKey("weekly_scan_count")
    private val keyWeekStartMs = longPreferencesKey("week_start_ms")
    private val keyFarmLat = doublePreferencesKey("farm_lat")
    private val keyFarmLng = doublePreferencesKey("farm_lng")
    private val keyFarmLabel = stringPreferencesKey("farm_location_label")
    private val keySoakEndMs = longPreferencesKey("soak_end_ms")
    private val keySimEntry = booleanPreferencesKey("simulate_farm_entry")
    private val keyStateKey = stringPreferencesKey("selected_state_key")

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.entries.firstOrNull { it.name == prefs[keyLanguage] } ?: AppLanguage.ENGLISH
    }

    val farmPrefsFlow: Flow<FarmPrefSnapshot> = context.dataStore.data.map { prefs ->
        val lang = AppLanguage.entries.firstOrNull { it.name == prefs[keyLanguage] } ?: AppLanguage.ENGLISH
        val role = UserRole.entries.firstOrNull { it.name == prefs[keyRole] } ?: UserRole.FARMER
        val demoPro = prefs[keyDemoPro] ?: false
        val savedPlan = SubscriptionPlan.fromName(prefs[keyPlan])
        val now = System.currentTimeMillis()
        val proExpiry = prefs[keyProExpiryMs] ?: 0L
        val bundleProActive = MonetizationEngine.isProActiveFromBundle(proExpiry, now)
        val effectivePlan = when {
            savedPlan != SubscriptionPlan.FREE -> savedPlan
            demoPro || bundleProActive -> SubscriptionPlan.PRO_MONTHLY
            else -> SubscriptionPlan.FREE
        }
        val weekStart = prefs[keyWeekStartMs] ?: now
        val rawScans = prefs[keyWeeklyScanCount] ?: 0
        val effectiveScans = if (now - weekStart >= MonetizationEngine.ONE_WEEK_MILLIS) 0 else rawScans

        FarmPrefSnapshot(
            language = lang,
            activeRole = role,
            subscriptionPlan = effectivePlan,
            demoProEnabled = demoPro,
            proExpiryDateMillis = proExpiry,
            weeklyScanCount = effectiveScans,
            weekStartEpochMs = weekStart,
            farmLat = prefs[keyFarmLat],
            farmLng = prefs[keyFarmLng],
            farmLocationLabel = prefs[keyFarmLabel] ?: "",
            soakEndEpochMs = prefs[keySoakEndMs] ?: 0L,
            simulateFarmEntry = prefs[keySimEntry] ?: false,
            selectedStateKey = prefs[keyStateKey] ?: "WEST_BENGAL"
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[keyLanguage] = language.name
        }
    }

    suspend fun setActiveRole(role: UserRole) {
        context.dataStore.edit { prefs ->
            prefs[keyRole] = role.name
        }
    }

    suspend fun setSubscriptionPlan(plan: SubscriptionPlan, demoEnabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keyPlan] = plan.name
            prefs[keyDemoPro] = demoEnabled
            if (plan == SubscriptionPlan.FREE && !demoEnabled) {
                prefs[keyProExpiryMs] = 0L
            }
        }
    }

    suspend fun grantFreeProBundle30Days(): Long {
        val now = System.currentTimeMillis()
        var resultExpiry = now + MonetizationEngine.THIRTY_DAYS_MILLIS
        context.dataStore.edit { prefs ->
            val currentExpiry = prefs[keyProExpiryMs] ?: 0L
            resultExpiry = MonetizationEngine.computeProExpiryAfterKitPurchase(currentExpiry, now)
            prefs[keyProExpiryMs] = resultExpiry
            if (SubscriptionPlan.fromName(prefs[keyPlan]) == SubscriptionPlan.FREE) {
                prefs[keyPlan] = SubscriptionPlan.PRO_MONTHLY.name
            }
        }
        return resultExpiry
    }

    suspend fun incrementWeeklyScanCount() {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val currentStart = prefs[keyWeekStartMs] ?: 0L
            if (currentStart == 0L || now - currentStart >= MonetizationEngine.ONE_WEEK_MILLIS) {
                prefs[keyWeekStartMs] = now
                prefs[keyWeeklyScanCount] = 1
            } else {
                prefs[keyWeeklyScanCount] = (prefs[keyWeeklyScanCount] ?: 0) + 1
            }
        }
    }

    suspend fun saveFarmLocation(lat: Double, lng: Double, label: String) {
        context.dataStore.edit { prefs ->
            prefs[keyFarmLat] = lat
            prefs[keyFarmLng] = lng
            prefs[keyFarmLabel] = label
        }
    }

    suspend fun setSimulateFarmEntry(simulate: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[keySimEntry] = simulate
        }
    }

    suspend fun setSoakEndTimestamp(endMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[keySoakEndMs] = endMillis
        }
    }

    suspend fun setSelectedStateKey(stateKey: String) {
        context.dataStore.edit { prefs ->
            prefs[keyStateKey] = stateKey
        }
    }

    suspend fun restoreFromBackupPrefs(snapshot: FarmPrefSnapshot) {
        context.dataStore.edit { prefs ->
            prefs[keyLanguage] = snapshot.language.name
            prefs[keyRole] = snapshot.activeRole.name
            prefs[keyPlan] = snapshot.subscriptionPlan.name
            prefs[keyDemoPro] = snapshot.demoProEnabled
            prefs[keyStateKey] = snapshot.selectedStateKey
            if (snapshot.proExpiryDateMillis > 0L) {
                prefs[keyProExpiryMs] = snapshot.proExpiryDateMillis
            }
            if (snapshot.farmLat != null && snapshot.farmLng != null) {
                prefs[keyFarmLat] = snapshot.farmLat
                prefs[keyFarmLng] = snapshot.farmLng
                prefs[keyFarmLabel] = snapshot.farmLocationLabel
            }
        }
    }
}
