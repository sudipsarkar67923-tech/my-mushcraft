package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.IndianState
import com.example.model.UserRole
import com.example.model.WbDistrict
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.authDataStore by preferencesDataStore(name = "mushroom_auth_store")

data class LocalUserAccount(
    val mobileNumber: String,
    val fullName: String,
    val role: UserRole,
    val district: WbDistrict,
    val pinCode: String,
    val passwordHash: String,
    val passwordSalt: String,
    val biometricEnabled: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val stateKey: String = IndianState.stateForPin(pinCode).name,
    val buyerTypeKey: String = com.example.model.BuyerType.HOME_RETAIL.name,
    val isPhotoVerified: Boolean = false,
    val verifiedPhotoPath: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("mobileNumber", mobileNumber)
        put("fullName", fullName)
        put("role", role.name)
        put("district", district.name)
        put("pinCode", pinCode)
        put("passwordHash", passwordHash)
        put("passwordSalt", passwordSalt)
        put("biometricEnabled", biometricEnabled)
        put("createdAtMillis", createdAtMillis)
        put("stateKey", stateKey)
        put("buyerTypeKey", buyerTypeKey)
        put("isPhotoVerified", isPhotoVerified)
        put("verifiedPhotoPath", verifiedPhotoPath)
    }

    companion object {
        fun fromJson(obj: JSONObject): LocalUserAccount? {
            val mobile = obj.optString("mobileNumber", "")
            val fullName = obj.optString("fullName", "")
            val hash = obj.optString("passwordHash", "")
            val salt = obj.optString("passwordSalt", "")
            if (mobile.isBlank() || fullName.isBlank()) return null
            val role = UserRole.entries.firstOrNull { it.name == obj.optString("role") } ?: UserRole.FARMER
            val district = WbDistrict.entries.firstOrNull { it.name == obj.optString("district") } ?: WbDistrict.HOWRAH
            val pin = obj.optString("pinCode", district.defaultPin)
            val stateKey = obj.optString("stateKey", "").ifBlank { IndianState.stateForPin(pin).name }
            val buyerTypeKey = obj.optString("buyerTypeKey", com.example.model.BuyerType.HOME_RETAIL.name)
            return LocalUserAccount(
                mobileNumber = mobile,
                fullName = fullName,
                role = role,
                district = district,
                pinCode = pin,
                passwordHash = hash,
                passwordSalt = salt,
                biometricEnabled = obj.optBoolean("biometricEnabled", false),
                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis()),
                stateKey = stateKey,
                buyerTypeKey = buyerTypeKey,
                isPhotoVerified = obj.optBoolean("isPhotoVerified", false),
                verifiedPhotoPath = obj.optString("verifiedPhotoPath", "")
            )
        }
    }
}

data class AuthSessionState(
    val activeAccount: LocalUserAccount? = null,
    val biometricQuickAccount: LocalUserAccount? = null,
    val accounts: List<LocalUserAccount> = emptyList(),
    val lastCloudBackupEpochMs: Long = 0L,
    val pendingCloudSync: Boolean = false,
    val guestDemoActive: Boolean = false,
    val googleUserUid: String? = null,
    val googleUserEmail: String? = null,
    val isSyncingCloud: Boolean = false
) {
    val isSignedInLocally: Boolean get() = activeAccount != null
    val isCloudLinked: Boolean get() = !googleUserUid.isNullOrBlank()
    val hasEnteredWorkspace: Boolean get() = isSignedInLocally || isCloudLinked || guestDemoActive
}

class AuthAccountStore(private val context: Context) {
    private val keyAccountsJson = stringPreferencesKey("accounts_json")
    private val keyActiveMobile = stringPreferencesKey("active_mobile")
    private val keyBiometricMobile = stringPreferencesKey("biometric_mobile")
    private val keyLastBackupMs = longPreferencesKey("last_cloud_backup_ms")
    private val keyPendingSync = booleanPreferencesKey("pending_cloud_sync")
    private val keyGuestDemoActive = booleanPreferencesKey("guest_demo_active")

    val sessionFlow: Flow<AuthSessionState> = context.authDataStore.data.map { prefs ->
        val accounts = parseAccounts(prefs[keyAccountsJson])
        val activeMobile = prefs[keyActiveMobile].orEmpty()
        val bioMobile = prefs[keyBiometricMobile].orEmpty()
        val active = accounts.firstOrNull { it.mobileNumber == activeMobile }
        val bioAccount = accounts.firstOrNull { it.mobileNumber == bioMobile && it.biometricEnabled }
            ?: accounts.firstOrNull { it.biometricEnabled }

        AuthSessionState(
            activeAccount = active,
            biometricQuickAccount = bioAccount,
            accounts = accounts,
            lastCloudBackupEpochMs = prefs[keyLastBackupMs] ?: 0L,
            pendingCloudSync = prefs[keyPendingSync] ?: false,
            guestDemoActive = prefs[keyGuestDemoActive] ?: false
        )
    }

    suspend fun getSnapshot(): AuthSessionState = sessionFlow.first()

    suspend fun upsertAndActivateAccount(account: LocalUserAccount) {
        context.authDataStore.edit { prefs ->
            val current = parseAccounts(prefs[keyAccountsJson]).toMutableList()
            val idx = current.indexOfFirst { it.mobileNumber == account.mobileNumber }
            if (idx >= 0) {
                current[idx] = account
            } else {
                current.add(0, account)
            }
            prefs[keyAccountsJson] = serializeAccounts(current)
            prefs[keyActiveMobile] = account.mobileNumber
            prefs[keyGuestDemoActive] = false
            if (account.biometricEnabled) {
                prefs[keyBiometricMobile] = account.mobileNumber
            } else if (prefs[keyBiometricMobile] == account.mobileNumber) {
                prefs.remove(keyBiometricMobile)
            }
        }
    }

    suspend fun setActiveMobile(mobileNumber: String) {
        context.authDataStore.edit { prefs ->
            prefs[keyActiveMobile] = mobileNumber
            prefs[keyGuestDemoActive] = false
        }
    }

    suspend fun setGuestDemoActive(active: Boolean) {
        context.authDataStore.edit { prefs ->
            prefs[keyGuestDemoActive] = active
        }
    }

    suspend fun setBiometricEnabled(mobileNumber: String, enabled: Boolean) {
        context.authDataStore.edit { prefs ->
            val current = parseAccounts(prefs[keyAccountsJson]).map { acc ->
                if (acc.mobileNumber == mobileNumber) acc.copy(biometricEnabled = enabled) else acc
            }
            prefs[keyAccountsJson] = serializeAccounts(current)
            if (enabled) {
                prefs[keyBiometricMobile] = mobileNumber
            } else if (prefs[keyBiometricMobile] == mobileNumber) {
                prefs.remove(keyBiometricMobile)
            }
        }
    }

    suspend fun updatePassword(mobileNumber: String, newHash: String, newSalt: String) {
        context.authDataStore.edit { prefs ->
            val current = parseAccounts(prefs[keyAccountsJson]).map { acc ->
                if (acc.mobileNumber == mobileNumber) {
                    acc.copy(passwordHash = newHash, passwordSalt = newSalt)
                } else {
                    acc
                }
            }
            prefs[keyAccountsJson] = serializeAccounts(current)
            prefs[keyActiveMobile] = mobileNumber
        }
    }

    suspend fun markCloudSyncStatus(lastBackupEpochMs: Long, pendingSync: Boolean) {
        context.authDataStore.edit { prefs ->
            if (lastBackupEpochMs > 0L) {
                prefs[keyLastBackupMs] = lastBackupEpochMs
            }
            prefs[keyPendingSync] = pendingSync
        }
    }

    suspend fun signOutLocalSession() {
        context.authDataStore.edit { prefs ->
            prefs.remove(keyActiveMobile)
            prefs[keyGuestDemoActive] = false
        }
    }

    private fun parseAccounts(rawJson: String?): List<LocalUserAccount> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(rawJson)
            (0 until arr.length()).mapNotNull { idx ->
                arr.optJSONObject(idx)?.let { LocalUserAccount.fromJson(it) }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeAccounts(accounts: List<LocalUserAccount>): String {
        val arr = JSONArray()
        accounts.forEach { arr.put(it.toJson()) }
        return arr.toString()
    }
}
