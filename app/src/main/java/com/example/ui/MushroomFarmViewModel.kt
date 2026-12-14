package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GroundingWebSource
import com.example.ai.MushroomAiService
import com.example.data.AppDatabase
import com.example.data.BatchCheckEntity
import com.example.data.BatchHistoryRepository
import com.example.data.BatchLedgerEntity
import com.example.data.FarmPrefSnapshot
import com.example.data.FlushBatchEntity
import com.example.data.KrishiNewsEntity
import com.example.data.LanguagePreferences
import com.example.data.MarketListingEntity
import com.example.data.MarketOrderEntity
import com.example.data.MilestoneAlertEntity
import com.example.data.NetworkMemberEntity
import com.example.data.QueuedAnalysisEntity
import com.example.data.RetailSkuEntity
import com.example.data.VideoNoteEntity
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.model.BuyerType
import com.example.model.CartItem
import com.example.model.CheckType
import com.example.model.CropStage
import com.example.model.CropSymptom
import com.example.model.DiagnosisResult
import com.example.model.IndianState
import com.example.model.ListingPackType
import com.example.model.MoistureTest
import com.example.model.MushroomVariety
import com.example.model.OrderPaymentMethod
import com.example.model.OrderStatus
import com.example.model.PasteurizationMethod
import com.example.model.RetailSkuCategory
import com.example.model.SubstrateType
import com.example.model.UserRole
import com.example.model.WbDistrict
import com.example.model.WeatherShieldReport
import com.example.model.WestBengalSeason
import com.example.util.FarmSpeechHelper
import com.example.util.ImageUtils
import com.example.util.LocationHelper
import com.example.util.MonetizationEngine
import com.example.util.NetworkMonitor
import com.example.util.NotificationHelper
import com.example.util.PinProximityEngine
import com.example.util.SubscriptionPlan
import com.example.util.VideoVerificationEngine
import com.example.util.WeatherService
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.data.AuthAccountStore
import com.example.data.AuthSessionState
import com.example.data.CloudBackupRepository
import com.example.data.LocalUserAccount
import com.example.util.AuthSecurityUtils
import com.example.util.BackupJsonSerializer
import com.example.util.FullBackupSnapshot
import com.example.util.SecurityGuard
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Calendar
import java.util.Locale

private const val TAG = "MushroomFarmViewModel"

data class SubstrateFormState(
    val batchName: String = "",
    val variety: MushroomVariety = MushroomVariety.OYSTER,
    val substrateType: SubstrateType = SubstrateType.PADDY_STRAW,
    val pasteurizationMethod: PasteurizationMethod = PasteurizationMethod.CHEMICAL_COLD_DIP,
    val moistureTest: MoistureTest = MoistureTest.DAMP_NO_DRIPS,
    val pasteurizationDay: Int = 2,
    val bagCountInput: String = "50",
    val dryWeightKgInput: String = "10",
    val marketPriceInrInput: String = "180",
    val photoBitmap: Bitmap? = null,
    val isResizingPhoto: Boolean = false
)

data class CropCheckFormState(
    val batchName: String = "",
    val variety: MushroomVariety = MushroomVariety.OYSTER,
    val stage: CropStage = CropStage.ACTIVE_FRUITING,
    val temperatureInput: String = "26.0",
    val humidityInput: String = "85",
    val goodAirflow: Boolean = true,
    val selectedSymptoms: Set<CropSymptom> = emptySet(),
    val bagCountInput: String = "50",
    val dryWeightKgInput: String = "75",
    val marketPriceInrInput: String = "180",
    val photoBitmap: Bitmap? = null,
    val isResizingPhoto: Boolean = false,
    val isScanningMeter: Boolean = false,
    val meterFeedback: String? = null
)

data class ActiveHealthCardContext(
    val checkId: Long,
    val batchName: String,
    val variety: MushroomVariety,
    val checkType: CheckType,
    val measuredTempC: Double?,
    val measuredHumidityPct: Double?,
    val thumbnailPath: String?,
    val result: DiagnosisResult
)

sealed interface DiagnosisUiState {
    data object Idle : DiagnosisUiState
    data object Loading : DiagnosisUiState
    data class Success(val card: ActiveHealthCardContext) : DiagnosisUiState
    data class Error(val message: String, val lastAttemptType: CheckType) : DiagnosisUiState
}

class MushroomFarmViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = MushroomAiService()
    private val speechHelper = FarmSpeechHelper(application)
    private val networkMonitor = NetworkMonitor(application)
    private val languagePrefs = LanguagePreferences(application)
    private val authAccountStore = AuthAccountStore(application)
    private val cloudBackupRepository = CloudBackupRepository(application)
    private val db = AppDatabase.getInstance(application)
    private val repository: BatchHistoryRepository = BatchHistoryRepository(
        checkDao = db.batchCheckDao(),
        ledgerDao = db.batchLedgerDao(),
        queueDao = db.queuedAnalysisDao(),
        flushDao = db.flushBatchDao(),
        milestoneDao = db.milestoneAlertDao(),
        listingDao = db.marketListingDao(),
        skuDao = db.retailSkuDao(),
        orderDao = db.marketOrderDao(),
        newsDao = db.krishiNewsDao(),
        networkMemberDao = db.networkMemberDao(),
        videoNoteDao = db.videoNoteDao()
    )

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val language: StateFlow<AppLanguage> = languagePrefs.languageFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppLanguage.ENGLISH
    )

    val farmPrefs: StateFlow<FarmPrefSnapshot> = languagePrefs.farmPrefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FarmPrefSnapshot()
    )

    val batchHistory: StateFlow<List<BatchCheckEntity>> = repository.allChecks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val ledgerBatches: StateFlow<List<BatchLedgerEntity>> = repository.allLedgerBatches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val queuedItems: StateFlow<List<QueuedAnalysisEntity>> = repository.queuedItems.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val flushBatches: StateFlow<List<FlushBatchEntity>> = repository.allFlushBatches.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val milestones: StateFlow<List<MilestoneAlertEntity>> = repository.allMilestones.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val marketListings: StateFlow<List<MarketListingEntity>> = repository.allListings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val retailSkus: StateFlow<List<RetailSkuEntity>> = repository.allRetailSkus.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val marketOrders: StateFlow<List<MarketOrderEntity>> = repository.allOrders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val krishiNews: StateFlow<List<KrishiNewsEntity>> = repository.allNews.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val networkMembers: StateFlow<List<NetworkMemberEntity>> = repository.allNetworkMembers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val videoNotes: StateFlow<List<VideoNoteEntity>> = repository.allVideoNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _showVideoConnectModal = MutableStateFlow(false)
    val showVideoConnectModal: StateFlow<Boolean> = _showVideoConnectModal.asStateFlow()

    private val _videoCallTargetMember = MutableStateFlow<String?>(null)
    val videoCallTargetMember: StateFlow<String?> = _videoCallTargetMember.asStateFlow()

    private val _activeJitsiRoomUrl = MutableStateFlow<String?>(null)
    val activeJitsiRoomUrl: StateFlow<String?> = _activeJitsiRoomUrl.asStateFlow()

    val isSpeaking: StateFlow<Boolean> = speechHelper.isSpeaking

    private val _isSyncingQueue = MutableStateFlow(false)
    val isSyncingQueue: StateFlow<Boolean> = _isSyncingQueue.asStateFlow()

    private val _selectedSeason = MutableStateFlow(detectCurrentWestBengalSeason())
    val selectedSeason: StateFlow<WestBengalSeason> = _selectedSeason.asStateFlow()

    private val _substrateForm = MutableStateFlow(SubstrateFormState())
    val substrateForm: StateFlow<SubstrateFormState> = _substrateForm.asStateFlow()

    private val _cropForm = MutableStateFlow(CropCheckFormState())
    val cropForm: StateFlow<CropCheckFormState> = _cropForm.asStateFlow()

    private val _diagnosisState = MutableStateFlow<DiagnosisUiState>(DiagnosisUiState.Idle)
    val diagnosisState: StateFlow<DiagnosisUiState> = _diagnosisState.asStateFlow()

    private val _checkedChecklistIndices = MutableStateFlow<Set<Int>>(emptySet())
    val checkedChecklistIndices: StateFlow<Set<Int>> = _checkedChecklistIndices.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _showProModal = MutableStateFlow(false)
    val showProModal: StateFlow<Boolean> = _showProModal.asStateFlow()

    private val _distanceFromFarmMeters = MutableStateFlow<Float?>(null)
    val distanceFromFarmMeters: StateFlow<Float?> = _distanceFromFarmMeters.asStateFlow()

    private val _weatherReport = MutableStateFlow<WeatherShieldReport?>(null)
    val weatherReport: StateFlow<WeatherShieldReport?> = _weatherReport.asStateFlow()

    private val _isWeatherLoading = MutableStateFlow(false)
    val isWeatherLoading: StateFlow<Boolean> = _isWeatherLoading.asStateFlow()

    private val _groundingSources = MutableStateFlow<List<GroundingWebSource>>(emptyList())
    val groundingSources: StateFlow<List<GroundingWebSource>> = _groundingSources.asStateFlow()

    private val _isRefreshingNews = MutableStateFlow(false)
    val isRefreshingNews: StateFlow<Boolean> = _isRefreshingNews.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _bundleUnlockedExpiryMillis = MutableStateFlow<Long?>(null)
    val bundleUnlockedExpiryMillis: StateFlow<Long?> = _bundleUnlockedExpiryMillis.asStateFlow()

    private val _showAuthModal = MutableStateFlow(false)
    val showAuthModal: StateFlow<Boolean> = _showAuthModal.asStateFlow()

    private val _isSyncingCloud = MutableStateFlow(false)

    private val firebaseUserFlow = callbackFlow {
        val auth = Firebase.auth
        trySend(auth.currentUser)
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    val authSessionState: StateFlow<AuthSessionState> = combine(
        authAccountStore.sessionFlow,
        firebaseUserFlow,
        _isSyncingCloud
    ) { localSession, firebaseUser, syncing ->
        localSession.copy(
            googleUserUid = firebaseUser?.uid,
            googleUserEmail = firebaseUser?.email,
            isSyncingCloud = syncing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AuthSessionState()
    )

    init {
        viewModelScope.launch {
            AppDatabase.ensurePrepopulated(db)
        }
        viewModelScope.launch {
            val snap = authAccountStore.getSnapshot()
            if (snap.activeAccount == null && !snap.guestDemoActive && Firebase.auth.currentUser == null) {
                _showAuthModal.value = true
            }
        }
        viewModelScope.launch {
            purgeExpiredVerificationVideos()
        }
        observeConnectivityForAutoSync()
        observeDueMilestonesLoop()
        refreshWeatherShield()
    }

    private suspend fun purgeExpiredVerificationVideos() {
        val expiredOrders = repository.getExpiredVideoOrders(System.currentTimeMillis())
        if (expiredOrders.isNotEmpty()) {
            VideoVerificationEngine.purgeVideoFiles(expiredOrders.map { it.verifiedVideoPath })
            expiredOrders.forEach { order ->
                repository.clearOrderVideoPath(order.id)
            }
        }
    }

    private fun detectCurrentWestBengalSeason(): WestBengalSeason {
        return when (Calendar.getInstance().get(Calendar.MONTH)) {
            Calendar.NOVEMBER, Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY -> WestBengalSeason.WINTER
            Calendar.MARCH, Calendar.APRIL, Calendar.MAY, Calendar.JUNE -> WestBengalSeason.SUMMER
            else -> WestBengalSeason.MONSOON
        }
    }

    private fun observeConnectivityForAutoSync() {
        viewModelScope.launch {
            networkMonitor.isOnline.collect { online ->
                if (online) {
                    syncQueuedItems()
                    if (_weatherReport.value == null) {
                        refreshWeatherShield()
                    }
                    if (Firebase.auth.currentUser != null && authAccountStore.getSnapshot().pendingCloudSync) {
                        backupToCloudNow(silent = true)
                    }
                }
            }
        }
    }

    private fun observeDueMilestonesLoop() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                milestones.value
                    .filter { !it.isCompleted && it.dueAtMillis <= now && it.notifiedAtMillis == null }
                    .forEach { due ->
                        NotificationHelper.showFarmAlertNotification(
                            context = getApplication(),
                            notificationId = due.id.toInt().coerceAtLeast(100),
                            title = "MushCraft: ${due.title}",
                            body = due.instruction.ifBlank { "Scheduled shed care action is due now." }
                        )
                        repository.markMilestoneNotified(due.id, now)
                    }
                delay(60_000L)
            }
        }
    }

    override fun onCleared() {
        speechHelper.shutdown()
        networkMonitor.unregister()
        super.onCleared()
    }

    // --- Role, Subscription & Language Controls ---
    fun selectRole(role: UserRole) {
        viewModelScope.launch {
            languagePrefs.setActiveRole(role)
        }
    }

    fun openProModal() {
        _showProModal.value = true
    }

    fun closeProModal() {
        _showProModal.value = false
    }

    fun selectSubscriptionPlan(plan: SubscriptionPlan, demoEnabled: Boolean) {
        viewModelScope.launch {
            languagePrefs.setSubscriptionPlan(plan, demoEnabled)
            markCloudChangeForSync()
        }
    }

    fun toggleDemoPro(enabled: Boolean) {
        viewModelScope.launch {
            val targetPlan = if (enabled) SubscriptionPlan.PRO_MONTHLY else SubscriptionPlan.FREE
            languagePrefs.setSubscriptionPlan(targetPlan, enabled)
            markCloudChangeForSync()
        }
    }

    fun dismissBundleUnlockedDialog() {
        _bundleUnlockedExpiryMillis.value = null
    }

    fun selectSeason(season: WestBengalSeason) {
        _selectedSeason.value = season
    }

    fun toggleLanguage(target: AppLanguage) {
        speechHelper.stop()
        viewModelScope.launch {
            languagePrefs.setLanguage(target)
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun postMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    // --- GPS Farm Biosecurity Geofence ---
    fun saveFarmGps() {
        viewModelScope.launch {
            val strings = stringsFor(language.value)
            val point = LocationHelper.getCurrentLocation(getApplication())
            if (point == null) {
                _snackbarMessage.value = "Unable to acquire GPS fix. Check location settings."
                return@launch
            }
            val label = "Shed GPS (${String.format(Locale.US, "%.4f, %.4f", point.latitude, point.longitude)})"
            languagePrefs.saveFarmLocation(point.latitude, point.longitude, label)
            _distanceFromFarmMeters.value = 0f
            _snackbarMessage.value = strings.gpsSavedMsg
            refreshWeatherShield()
            markCloudChangeForSync()
        }
    }

    fun checkBiosecurityEntry() {
        viewModelScope.launch {
            val prefs = farmPrefs.value
            val lat = prefs.farmLat ?: return@launch
            val lng = prefs.farmLng ?: return@launch
            val current = LocationHelper.getCurrentLocation(getApplication())
            if (current == null) {
                _snackbarMessage.value = "Unable to acquire current GPS fix."
                return@launch
            }
            val dist = LocationHelper.distanceMetersBetween(lat, lng, current.latitude, current.longitude)
            _distanceFromFarmMeters.value = dist
            if (dist <= LocationHelper.BIOSECURITY_GEOFENCE_METERS) {
                NotificationHelper.showFarmAlertNotification(
                    context = getApplication(),
                    notificationId = 9001,
                    title = stringsFor(language.value).biosecurityAlertHeader,
                    body = stringsFor(language.value).biosecurityRules.joinToString(" ")
                )
            }
        }
    }

    fun toggleSimulateFarmEntry(simulate: Boolean) {
        viewModelScope.launch {
            languagePrefs.setSimulateFarmEntry(simulate)
        }
    }

    fun readBiosecurityRulesAloud() {
        if (speechHelper.isSpeaking.value) {
            speechHelper.stop()
            return
        }
        val strings = stringsFor(language.value)
        val spoken = "${strings.biosecurityAlertHeader}. ${strings.biosecurityRules.joinToString(" ")}"
        if (!speechHelper.speak(spoken, language.value)) {
            _snackbarMessage.value = strings.ttsUnavailableMsg
        }
    }

    fun selectIndianState(state: IndianState) {
        viewModelScope.launch {
            languagePrefs.setSelectedStateKey(state.name)
            refreshWeatherShield()
        }
    }

    // --- Weather Risk Shield (Open-Meteo) ---
    fun refreshWeatherShield() {
        if (_isWeatherLoading.value || !isOnline.value) return
        viewModelScope.launch {
            _isWeatherLoading.value = true
            val prefs = farmPrefs.value
            val state = IndianState.fromKey(prefs.selectedStateKey)
            val result = WeatherService.fetch48HourWeatherShield(
                latitude = prefs.farmLat ?: state.lat,
                longitude = prefs.farmLng ?: state.lng,
                locationLabel = prefs.farmLocationLabel.ifBlank { "${state.hubCity}, ${state.displayEn}" }
            )
            _isWeatherLoading.value = false
            result.onSuccess { report ->
                _weatherReport.value = report
            }.onFailure { err ->
                Log.w(TAG, "Open-Meteo weather fetch warning", err)
            }
        }
    }

    // --- 18-Hour Soak Timer ---
    fun startSoakTimer() {
        viewModelScope.launch {
            val eighteenHoursMs = 18L * 60L * 60L * 1000L
            languagePrefs.setSoakEndTimestamp(System.currentTimeMillis() + eighteenHoursMs)
        }
    }

    fun pauseSoakTimer() {
        viewModelScope.launch {
            languagePrefs.setSoakEndTimestamp(0L)
        }
    }

    fun resetSoakTimer() {
        viewModelScope.launch {
            languagePrefs.setSoakEndTimestamp(0L)
        }
    }

    // --- TTS Readout ---
    fun readTopBarAlertAloud() {
        if (speechHelper.isSpeaking.value) {
            speechHelper.stop()
            return
        }
        val currentState = _diagnosisState.value
        val strings = stringsFor(language.value)
        if (currentState is DiagnosisUiState.Success) {
            toggleSpeakDiagnosis(currentState.card.result)
            return
        }
        val latest = batchHistory.value.firstOrNull()
        if (latest != null) {
            val parsed = runCatching { DiagnosisResult.fromJsonString(latest.fullResultJson) }.getOrNull()
            if (parsed != null) {
                toggleSpeakDiagnosis(parsed)
                return
            }
        }
        val seasonTip = when (_selectedSeason.value) {
            WestBengalSeason.WINTER -> strings.seasonWinterTip
            WestBengalSeason.SUMMER -> strings.seasonSummerTip
            WestBengalSeason.MONSOON -> strings.seasonMonsoonTip
        }
        val ok = speechHelper.speak(seasonTip, language.value)
        if (!ok) {
            _snackbarMessage.value = strings.ttsUnavailableMsg
        }
    }

    fun toggleSpeakDiagnosis(result: DiagnosisResult) {
        if (speechHelper.isSpeaking.value) {
            speechHelper.stop()
            return
        }
        val strings = stringsFor(language.value)
        val spokenBuilder = StringBuilder().apply {
            append(result.stageDetected).append(". ")
            append(result.waterSprayRule).append(". ")
            append(result.diagnosisAndYieldImpact).append(". ")
            if (result.climateOptimizer.immediateAction.isNotBlank()) {
                append(strings.climateActionLabel).append(": ")
                append(result.climateOptimizer.immediateAction).append(". ")
            }
            if (result.pestAndDiseaseShield.quarantineRequired) {
                append(strings.quarantineBannerWarning).append(" ")
            }
            if (result.pestAndDiseaseShield.organicTreatmentSteps.isNotEmpty()) {
                append(strings.organicControlTitle).append(": ")
                append(result.pestAndDiseaseShield.organicTreatmentSteps.joinToString(". ")).append(". ")
            }
            if (result.profitAndHarvestAdvisor.profitTip.isNotBlank()) {
                append(result.profitAndHarvestAdvisor.profitTip)
            }
        }
        val started = speechHelper.speak(spokenBuilder.toString(), language.value)
        if (!started) {
            _snackbarMessage.value = strings.ttsUnavailableMsg
        }
    }

    // --- Substrate Prep Updates ---
    fun updateSubstrateBatchName(name: String) {
        _substrateForm.update { it.copy(batchName = name) }
    }

    fun updateSubstrateVariety(variety: MushroomVariety) {
        _substrateForm.update { it.copy(variety = variety) }
    }

    fun updateSubstrateType(type: SubstrateType) {
        _substrateForm.update { it.copy(substrateType = type) }
    }

    fun updatePasteurizationMethod(method: PasteurizationMethod) {
        _substrateForm.update { it.copy(pasteurizationMethod = method) }
    }

    fun updateMoistureTest(test: MoistureTest) {
        _substrateForm.update { it.copy(moistureTest = test) }
    }

    fun updatePasteurizationDay(day: Int) {
        _substrateForm.update { it.copy(pasteurizationDay = day.coerceIn(0, 60)) }
    }

    fun updateSubstrateEconomics(bags: String? = null, dryKg: String? = null, priceInr: String? = null) {
        _substrateForm.update {
            it.copy(
                bagCountInput = bags ?: it.bagCountInput,
                dryWeightKgInput = dryKg ?: it.dryWeightKgInput,
                marketPriceInrInput = priceInr ?: it.marketPriceInrInput
            )
        }
    }

    fun setSubstratePhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            _substrateForm.update { it.copy(isResizingPhoto = true) }
            val resized = ImageUtils.decodeAndResizeTo800(getApplication(), uri)
            _substrateForm.update { it.copy(photoBitmap = resized, isResizingPhoto = false) }
        }
    }

    // --- Crop & Room Check Updates ---
    fun updateCropBatchName(name: String) {
        _cropForm.update { it.copy(batchName = name) }
    }

    fun updateCropVariety(variety: MushroomVariety) {
        _cropForm.update { it.copy(variety = variety) }
    }

    fun updateCropStage(stage: CropStage) {
        _cropForm.update { it.copy(stage = stage) }
    }

    fun updateTemperatureInput(text: String) {
        _cropForm.update { it.copy(temperatureInput = text, meterFeedback = null) }
    }

    fun updateHumidityInput(text: String) {
        _cropForm.update { it.copy(humidityInput = text, meterFeedback = null) }
    }

    fun updateAirflow(goodAirflow: Boolean) {
        _cropForm.update { it.copy(goodAirflow = goodAirflow) }
    }

    fun updateCropEconomics(bags: String? = null, dryKg: String? = null, priceInr: String? = null) {
        _cropForm.update {
            it.copy(
                bagCountInput = bags ?: it.bagCountInput,
                dryWeightKgInput = dryKg ?: it.dryWeightKgInput,
                marketPriceInrInput = priceInr ?: it.marketPriceInrInput
            )
        }
    }

    fun toggleSymptom(symptom: CropSymptom) {
        _cropForm.update { current ->
            val updated = if (symptom in current.selectedSymptoms) {
                current.selectedSymptoms - symptom
            } else {
                current.selectedSymptoms + symptom
            }
            current.copy(selectedSymptoms = updated)
        }
    }

    fun setCropPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            _cropForm.update { it.copy(isResizingPhoto = true) }
            val resized = ImageUtils.decodeAndResizeTo800(getApplication(), uri)
            _cropForm.update { it.copy(photoBitmap = resized, isResizingPhoto = false) }
        }
    }

    fun scanThermoHygrometerUri(uri: Uri) {
        val strings = stringsFor(language.value)
        val rate = SecurityGuard.checkAndConsumeAiScanCooldown()
        if (!rate.allowed) {
            _snackbarMessage.value = "${strings.secScanCooldownPrefix} ${rate.remainingSeconds} ${strings.secScanCooldownSuffix}"
            return
        }
        viewModelScope.launch {
            _cropForm.update { it.copy(isScanningMeter = true, meterFeedback = null) }
            try {
                val bitmap = ImageUtils.decodeAndResizeTo800(getApplication(), uri)
                    ?: error("Unable to load meter image.")
                val scan = aiService.scanThermoHygrometer(bitmap)
                _cropForm.update { current ->
                    current.copy(
                        temperatureInput = scan.temperatureCelsius?.let { String.format(Locale.US, "%.1f", it) }
                            ?: current.temperatureInput,
                        humidityInput = scan.humidityPercent?.let { String.format(Locale.US, "%.0f", it) }
                            ?: current.humidityInput,
                        isScanningMeter = false,
                        meterFeedback = if (scan.temperatureCelsius != null || scan.humidityPercent != null) {
                            "${strings.meterScannedSuccess} ${scan.meterNote}".trim()
                        } else {
                            scan.meterNote
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Meter scan timed out", e)
                _cropForm.update {
                    it.copy(isScanningMeter = false, meterFeedback = "Meter scan timed out. Please retry.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Meter scan failed", e)
                _cropForm.update {
                    it.copy(isScanningMeter = false, meterFeedback = e.localizedMessage ?: "Failed to read meter photo.")
                }
            }
        }
    }

    private suspend fun persistAutoScheduledMilestones(batchName: String, result: DiagnosisResult) {
        val now = System.currentTimeMillis()
        result.autoScheduledMilestones.forEach { spec ->
            val dueMillis = now + spec.dueInHours.coerceAtLeast(0) * 3_600_000L
            repository.upsertMilestone(
                MilestoneAlertEntity(
                    title = spec.title,
                    instruction = spec.instruction,
                    dueAtMillis = dueMillis,
                    isRecurringDaily = spec.title.contains("Mist", ignoreCase = true) ||
                        spec.title.contains("Air", ignoreCase = true),
                    sourceBatchName = batchName
                )
            )
        }
        if (result.estimatedHoursToHarvest > 0) {
            repository.upsertMilestone(
                MilestoneAlertEntity(
                    title = "Harvest Window • $batchName",
                    instruction = "Prepare sanitized knife & ventilated crates (${result.stageDetected}).",
                    dueAtMillis = now + result.estimatedHoursToHarvest * 3_600_000L,
                    isRecurringDaily = false,
                    sourceBatchName = batchName
                )
            )
        }
    }

    private suspend fun queueSubstrateOffline(
        bitmap: Bitmap,
        resolvedBatch: String,
        form: SubstrateFormState,
        bagCount: Int,
        dryWeightKg: Double,
        marketPriceInr: Double
    ) {
        val path = ImageUtils.saveOfflinePhoto800(getApplication(), bitmap, "subq")
        if (path != null) {
            repository.enqueueOffline(
                QueuedAnalysisEntity(
                    checkType = CheckType.SUBSTRATE_PREP.name,
                    batchName = resolvedBatch,
                    varietyKey = form.variety.name,
                    substrateKey = form.substrateType.name,
                    pasteurizationMethodKey = form.pasteurizationMethod.name,
                    moistureTestKey = form.moistureTest.name,
                    pasteurizationDay = form.pasteurizationDay,
                    stageKey = CropStage.SPAWN_RUN.name,
                    tempCelsius = null,
                    humidityPercent = null,
                    goodAirflow = true,
                    symptomsCsv = "",
                    bagCount = bagCount,
                    dryWeightKg = dryWeightKg,
                    marketPriceInr = marketPriceInr,
                    languageKey = language.value.name,
                    photoFilePath = path
                )
            )
            _snackbarMessage.value = stringsFor(language.value).savedOfflineQueueMsg
        }
    }

    private suspend fun queueCropOffline(
        bitmap: Bitmap,
        resolvedBatch: String,
        form: CropCheckFormState,
        tempVal: Double,
        humVal: Double,
        bagCount: Int,
        dryWeightKg: Double,
        marketPriceInr: Double
    ) {
        val path = ImageUtils.saveOfflinePhoto800(getApplication(), bitmap, "cropq")
        if (path != null) {
            repository.enqueueOffline(
                QueuedAnalysisEntity(
                    checkType = CheckType.ROOM_CROP_CHECK.name,
                    batchName = resolvedBatch,
                    varietyKey = form.variety.name,
                    substrateKey = "",
                    pasteurizationMethodKey = "",
                    moistureTestKey = "",
                    pasteurizationDay = 0,
                    stageKey = form.stage.name,
                    tempCelsius = tempVal,
                    humidityPercent = humVal,
                    goodAirflow = form.goodAirflow,
                    symptomsCsv = form.selectedSymptoms.joinToString(",") { it.name },
                    bagCount = bagCount,
                    dryWeightKg = dryWeightKg,
                    marketPriceInr = marketPriceInr,
                    languageKey = language.value.name,
                    photoFilePath = path
                )
            )
            _snackbarMessage.value = stringsFor(language.value).savedOfflineQueueMsg
        }
    }

    fun analyzeSubstrate(onNavigateToHealthCard: () -> Unit) {
        speechHelper.stop()
        val form = _substrateForm.value
        val strings = stringsFor(language.value)
        val bitmap = form.photoBitmap
        if (bitmap == null) {
            _snackbarMessage.value = strings.missingPhotoError
            return
        }

        val bagCount = form.bagCountInput.trim().toIntOrNull()?.coerceAtLeast(1) ?: 50
        val dryWeightKg = form.dryWeightKgInput.trim().toDoubleOrNull()?.coerceAtLeast(1.0) ?: 10.0
        val marketPriceInr = form.marketPriceInrInput.trim().toDoubleOrNull()?.coerceAtLeast(10.0) ?: 180.0
        val cleanBatchInput = SecurityGuard.sanitizeTextInput(form.batchName, maxLength = 120)
        val resolvedBatch = cleanBatchInput.ifBlank {
            "${form.variety.label(strings)} • D${form.pasteurizationDay}"
        }

        if (!isOnline.value) {
            viewModelScope.launch {
                queueSubstrateOffline(bitmap, resolvedBatch, form, bagCount, dryWeightKg, marketPriceInr)
            }
            return
        }

        val rate = SecurityGuard.checkAndConsumeAiScanCooldown()
        if (!rate.allowed) {
            _snackbarMessage.value = "${strings.secScanCooldownPrefix} ${rate.remainingSeconds} ${strings.secScanCooldownSuffix}"
            return
        }

        onNavigateToHealthCard()
        viewModelScope.launch {
            _diagnosisState.value = DiagnosisUiState.Loading
            try {
                val result = aiService.analyzeSubstrate(
                    bitmap = bitmap,
                    batchName = resolvedBatch,
                    variety = form.variety,
                    substrateType = form.substrateType,
                    pasteurizationMethod = form.pasteurizationMethod,
                    moistureTest = form.moistureTest,
                    pasteurizationDay = form.pasteurizationDay,
                    bagCount = bagCount,
                    dryWeightKg = dryWeightKg,
                    marketPriceInr = marketPriceInr,
                    language = language.value,
                    stateContext = IndianState.fromKey(farmPrefs.value.selectedStateKey)
                )
                val effectiveTemp = result.meterOcrReading.detectedTempC
                val effectiveHum = result.meterOcrReading.detectedHumidityPct
                val thumbPath = ImageUtils.saveThumbnail(getApplication(), bitmap, "sub")
                val entity = BatchCheckEntity(
                    checkType = CheckType.SUBSTRATE_PREP.name,
                    batchName = resolvedBatch,
                    varietyKey = form.variety.name,
                    substrateKey = form.substrateType.name,
                    tempCelsius = effectiveTemp,
                    humidityPercent = effectiveHum,
                    healthScore = result.readinessOrHealthScore,
                    statusBadge = result.statusBadge,
                    stageDetected = result.stageDetected,
                    issueDetected = result.pestAndDiseaseShield.issueDetected,
                    assessmentSummary = result.diagnosisAndYieldImpact,
                    estimatedYieldKg = result.profitAndHarvestAdvisor.estimatedYieldKg,
                    estimatedRevenueInr = result.profitAndHarvestAdvisor.estimatedRevenueInr,
                    quarantineRequired = result.pestAndDiseaseShield.quarantineRequired,
                    thumbnailPath = thumbPath,
                    fullResultJson = result.toJsonString()
                )
                val insertedId = repository.saveCheck(entity)
                persistAutoScheduledMilestones(resolvedBatch, result)
                _checkedChecklistIndices.value = emptySet()
                _diagnosisState.value = DiagnosisUiState.Success(
                    ActiveHealthCardContext(
                        checkId = insertedId,
                        batchName = resolvedBatch,
                        variety = form.variety,
                        checkType = CheckType.SUBSTRATE_PREP,
                        measuredTempC = effectiveTemp,
                        measuredHumidityPct = effectiveHum,
                        thumbnailPath = thumbPath,
                        result = result
                    )
                )
                markCloudChangeForSync()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Substrate analysis timed out", e)
                _diagnosisState.value = DiagnosisUiState.Error(
                    message = "Analysis timed out. Please check your connection and retry.",
                    lastAttemptType = CheckType.SUBSTRATE_PREP
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                Log.w(TAG, "Network dropped mid-request; queuing offline", e)
                queueSubstrateOffline(bitmap, resolvedBatch, form, bagCount, dryWeightKg, marketPriceInr)
                _diagnosisState.value = DiagnosisUiState.Idle
            } catch (e: Exception) {
                Log.e(TAG, "Substrate analysis failed", e)
                _diagnosisState.value = DiagnosisUiState.Error(
                    message = e.localizedMessage ?: "Substrate analysis failed.",
                    lastAttemptType = CheckType.SUBSTRATE_PREP
                )
            }
        }
    }

    fun analyzeCropAndRoom(onNavigateToHealthCard: () -> Unit) {
        speechHelper.stop()
        val strings = stringsFor(language.value)
        val prefs = farmPrefs.value
        if (!MonetizationEngine.canRunAiScan(
                plan = prefs.subscriptionPlan,
                weeklyScanCount = prefs.weeklyScanCount,
                weekStartEpochMs = prefs.weekStartEpochMs
            )
        ) {
            _snackbarMessage.value = strings.scanLimitReachedMsg
            _showProModal.value = true
            return
        }

        val form = _cropForm.value
        val bitmap = form.photoBitmap
        if (bitmap == null) {
            _snackbarMessage.value = strings.missingPhotoError
            return
        }
        val tempVal = form.temperatureInput.trim().toDoubleOrNull()
        val humVal = form.humidityInput.trim().toDoubleOrNull()
        if (tempVal == null || humVal == null) {
            _snackbarMessage.value = strings.invalidTempHumError
            return
        }
        if (!SecurityGuard.isValidTemperatureCelsius(tempVal)) {
            _snackbarMessage.value = strings.secTempOutOfBoundsMsg
            return
        }
        if (!SecurityGuard.isValidHumidityPercent(humVal)) {
            _snackbarMessage.value = strings.secHumidityOutOfBoundsMsg
            return
        }

        val bagCount = form.bagCountInput.trim().toIntOrNull()?.coerceAtLeast(1) ?: 50
        val dryWeightKg = form.dryWeightKgInput.trim().toDoubleOrNull()?.coerceAtLeast(1.0) ?: 75.0
        val marketPriceInr = form.marketPriceInrInput.trim().toDoubleOrNull()?.coerceAtLeast(10.0) ?: 180.0
        val cleanBatchInput = SecurityGuard.sanitizeTextInput(form.batchName, maxLength = 120)
        val resolvedBatch = cleanBatchInput.ifBlank {
            "${form.variety.label(strings)} • ${String.format(Locale.US, "%.1f", tempVal)}°C"
        }

        if (!isOnline.value) {
            viewModelScope.launch {
                queueCropOffline(bitmap, resolvedBatch, form, tempVal, humVal, bagCount, dryWeightKg, marketPriceInr)
            }
            return
        }

        val rate = SecurityGuard.checkAndConsumeAiScanCooldown()
        if (!rate.allowed) {
            _snackbarMessage.value = "${strings.secScanCooldownPrefix} ${rate.remainingSeconds} ${strings.secScanCooldownSuffix}"
            return
        }

        onNavigateToHealthCard()
        viewModelScope.launch {
            _diagnosisState.value = DiagnosisUiState.Loading
            try {
                val result = aiService.analyzeRoomAndCrop(
                    bitmap = bitmap,
                    batchName = resolvedBatch,
                    variety = form.variety,
                    stage = form.stage,
                    tempCelsius = tempVal,
                    humidityPercent = humVal,
                    goodAirflow = form.goodAirflow,
                    symptoms = form.selectedSymptoms,
                    bagCount = bagCount,
                    dryWeightKg = dryWeightKg,
                    marketPriceInr = marketPriceInr,
                    language = language.value,
                    stateContext = IndianState.fromKey(farmPrefs.value.selectedStateKey)
                )
                languagePrefs.incrementWeeklyScanCount()
                val effectiveTemp = result.meterOcrReading.detectedTempC ?: tempVal
                val effectiveHum = result.meterOcrReading.detectedHumidityPct ?: humVal

                if (result.meterOcrReading.detectedTempC != null || result.meterOcrReading.detectedHumidityPct != null) {
                    _cropForm.update { cur ->
                        cur.copy(
                            temperatureInput = result.meterOcrReading.detectedTempC?.let { String.format(Locale.US, "%.1f", it) }
                                ?: cur.temperatureInput,
                            humidityInput = result.meterOcrReading.detectedHumidityPct?.let { String.format(Locale.US, "%.0f", it) }
                                ?: cur.humidityInput
                        )
                    }
                }

                val thumbPath = ImageUtils.saveThumbnail(getApplication(), bitmap, "crop")
                val entity = BatchCheckEntity(
                    checkType = CheckType.ROOM_CROP_CHECK.name,
                    batchName = resolvedBatch,
                    varietyKey = form.variety.name,
                    substrateKey = "",
                    tempCelsius = effectiveTemp,
                    humidityPercent = effectiveHum,
                    healthScore = result.readinessOrHealthScore,
                    statusBadge = result.statusBadge,
                    stageDetected = result.stageDetected,
                    issueDetected = result.pestAndDiseaseShield.issueDetected,
                    assessmentSummary = result.diagnosisAndYieldImpact,
                    estimatedYieldKg = result.profitAndHarvestAdvisor.estimatedYieldKg,
                    estimatedRevenueInr = result.profitAndHarvestAdvisor.estimatedRevenueInr,
                    quarantineRequired = result.pestAndDiseaseShield.quarantineRequired,
                    thumbnailPath = thumbPath,
                    fullResultJson = result.toJsonString()
                )
                val insertedId = repository.saveCheck(entity)
                persistAutoScheduledMilestones(resolvedBatch, result)
                _checkedChecklistIndices.value = emptySet()
                _diagnosisState.value = DiagnosisUiState.Success(
                    ActiveHealthCardContext(
                        checkId = insertedId,
                        batchName = resolvedBatch,
                        variety = form.variety,
                        checkType = CheckType.ROOM_CROP_CHECK,
                        measuredTempC = effectiveTemp,
                        measuredHumidityPct = effectiveHum,
                        thumbnailPath = thumbPath,
                        result = result
                    )
                )
                markCloudChangeForSync()
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Crop analysis timed out", e)
                _diagnosisState.value = DiagnosisUiState.Error(
                    message = "Analysis timed out. Please check your connection and retry.",
                    lastAttemptType = CheckType.ROOM_CROP_CHECK
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                Log.w(TAG, "Network dropped mid-request; queuing offline", e)
                queueCropOffline(bitmap, resolvedBatch, form, tempVal, humVal, bagCount, dryWeightKg, marketPriceInr)
                _diagnosisState.value = DiagnosisUiState.Idle
            } catch (e: Exception) {
                Log.e(TAG, "Crop analysis failed", e)
                _diagnosisState.value = DiagnosisUiState.Error(
                    message = e.localizedMessage ?: "Crop analysis failed.",
                    lastAttemptType = CheckType.ROOM_CROP_CHECK
                )
            }
        }
    }

    fun syncQueuedItems() {
        if (_isSyncingQueue.value || !isOnline.value) return
        viewModelScope.launch {
            val snapshot = repository.getAllQueuedSnapshot()
            if (snapshot.isEmpty()) return@launch
            _isSyncingQueue.value = true
            var syncedCount = 0
            try {
                for (item in snapshot) {
                    val bitmap = ImageUtils.loadBitmapFromPath(item.photoFilePath)
                    if (bitmap == null) {
                        repository.removeQueued(item.id)
                        continue
                    }
                    val variety = MushroomVariety.fromName(item.varietyKey)
                    val lang = AppLanguage.entries.firstOrNull { it.name == item.languageKey } ?: AppLanguage.ENGLISH
                    val stateCtx = IndianState.fromKey(farmPrefs.value.selectedStateKey)
                    val result = if (item.checkType == CheckType.SUBSTRATE_PREP.name) {
                        aiService.analyzeSubstrate(
                            bitmap = bitmap,
                            batchName = item.batchName,
                            variety = variety,
                            substrateType = SubstrateType.fromName(item.substrateKey),
                            pasteurizationMethod = PasteurizationMethod.fromName(item.pasteurizationMethodKey),
                            moistureTest = MoistureTest.entries.firstOrNull { it.name == item.moistureTestKey }
                                ?: MoistureTest.DAMP_NO_DRIPS,
                            pasteurizationDay = item.pasteurizationDay,
                            bagCount = item.bagCount,
                            dryWeightKg = item.dryWeightKg,
                            marketPriceInr = item.marketPriceInr,
                            language = lang,
                            stateContext = stateCtx
                        )
                    } else {
                        val symptoms = item.symptomsCsv.split(",")
                            .mapNotNull { key -> CropSymptom.entries.firstOrNull { it.name == key.trim() } }
                            .toSet()
                        val stage = CropStage.entries.firstOrNull { it.name == item.stageKey } ?: CropStage.ACTIVE_FRUITING
                        aiService.analyzeRoomAndCrop(
                            bitmap = bitmap,
                            batchName = item.batchName,
                            variety = variety,
                            stage = stage,
                            tempCelsius = item.tempCelsius ?: 26.0,
                            humidityPercent = item.humidityPercent ?: 85.0,
                            goodAirflow = item.goodAirflow,
                            symptoms = symptoms,
                            bagCount = item.bagCount,
                            dryWeightKg = item.dryWeightKg,
                            marketPriceInr = item.marketPriceInr,
                            language = lang,
                            stateContext = stateCtx
                        )
                    }

                    val thumbPath = ImageUtils.saveThumbnail(getApplication(), bitmap, "sync")
                    val effectiveTemp = result.meterOcrReading.detectedTempC ?: item.tempCelsius
                    val effectiveHum = result.meterOcrReading.detectedHumidityPct ?: item.humidityPercent

                    val savedId = repository.saveCheck(
                        BatchCheckEntity(
                            checkType = item.checkType,
                            batchName = item.batchName,
                            varietyKey = item.varietyKey,
                            substrateKey = item.substrateKey,
                            tempCelsius = effectiveTemp,
                            humidityPercent = effectiveHum,
                            healthScore = result.readinessOrHealthScore,
                            statusBadge = result.statusBadge,
                            stageDetected = result.stageDetected,
                            issueDetected = result.pestAndDiseaseShield.issueDetected,
                            assessmentSummary = result.diagnosisAndYieldImpact,
                            estimatedYieldKg = result.profitAndHarvestAdvisor.estimatedYieldKg,
                            estimatedRevenueInr = result.profitAndHarvestAdvisor.estimatedRevenueInr,
                            quarantineRequired = result.pestAndDiseaseShield.quarantineRequired,
                            thumbnailPath = thumbPath,
                            fullResultJson = result.toJsonString()
                        )
                    )
                    persistAutoScheduledMilestones(item.batchName, result)

                    _diagnosisState.value = DiagnosisUiState.Success(
                        ActiveHealthCardContext(
                            checkId = savedId,
                            batchName = item.batchName,
                            variety = variety,
                            checkType = if (item.checkType == CheckType.SUBSTRATE_PREP.name) {
                                CheckType.SUBSTRATE_PREP
                            } else {
                                CheckType.ROOM_CROP_CHECK
                            },
                            measuredTempC = effectiveTemp,
                            measuredHumidityPct = effectiveHum,
                            thumbnailPath = thumbPath,
                            result = result
                        )
                    )
                    repository.removeQueued(item.id)
                    runCatching { File(item.photoFilePath).delete() }
                    syncedCount += 1
                }
                if (syncedCount > 0) {
                    _snackbarMessage.value = stringsFor(language.value).syncedQueueSuccessMsg
                    markCloudChangeForSync()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Queue sync paused on error", e)
            } finally {
                _isSyncingQueue.value = false
            }
        }
    }

    fun toggleChecklistItem(index: Int) {
        val currentState = _diagnosisState.value
        val nextSet = if (index in _checkedChecklistIndices.value) {
            _checkedChecklistIndices.value - index
        } else {
            _checkedChecklistIndices.value + index
        }
        _checkedChecklistIndices.value = nextSet

        if (currentState is DiagnosisUiState.Success) {
            viewModelScope.launch {
                repository.updateChecklistState(currentState.card.checkId, nextSet)
            }
        }
    }

    fun openHistoryItemInHealthCard(entity: BatchCheckEntity, onNavigateToHealthCard: () -> Unit) {
        speechHelper.stop()
        val parsed = runCatching { DiagnosisResult.fromJsonString(entity.fullResultJson) }.getOrNull()
        if (parsed == null) {
            _snackbarMessage.value = "Unable to open saved diagnosis record."
            return
        }
        val checkedSet = entity.checkedIndicesCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .toSet()
        _checkedChecklistIndices.value = checkedSet
        _diagnosisState.value = DiagnosisUiState.Success(
            ActiveHealthCardContext(
                checkId = entity.id,
                batchName = entity.batchName,
                variety = MushroomVariety.fromName(entity.varietyKey),
                checkType = if (entity.checkType == CheckType.SUBSTRATE_PREP.name) {
                    CheckType.SUBSTRATE_PREP
                } else {
                    CheckType.ROOM_CROP_CHECK
                },
                measuredTempC = entity.tempCelsius,
                measuredHumidityPct = entity.humidityPercent,
                thumbnailPath = entity.thumbnailPath,
                result = parsed
            )
        )
        onNavigateToHealthCard()
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.deleteCheck(id)
            markCloudChangeForSync()
        }
    }

    fun upsertLedgerBatch(batch: BatchLedgerEntity) {
        viewModelScope.launch {
            val clean = batch.copy(
                batchName = SecurityGuard.sanitizeTextInput(batch.batchName, maxLength = 120).ifBlank { "Batch" }
            )
            repository.upsertLedgerBatch(clean)
            markCloudChangeForSync()
        }
    }

    fun deleteLedgerBatch(id: Long) {
        viewModelScope.launch {
            repository.deleteLedgerBatch(id)
            markCloudChangeForSync()
        }
    }

    // --- Milestones & Flush Cycle Tracker ---
    fun toggleMilestoneCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch {
            repository.setMilestoneCompleted(id, completed)
            markCloudChangeForSync()
        }
    }

    fun deleteMilestone(id: Long) {
        viewModelScope.launch {
            repository.deleteMilestone(id)
            markCloudChangeForSync()
        }
    }

    fun addCustomMilestone(title: String, instruction: String, dueInHours: Int, isRecurringDaily: Boolean) {
        viewModelScope.launch {
            val cleanTitle = SecurityGuard.sanitizeTextInput(title, maxLength = 120).ifBlank { "Shed Reminder" }
            val cleanInstr = SecurityGuard.sanitizeTextInput(instruction, maxLength = 240)
            repository.upsertMilestone(
                MilestoneAlertEntity(
                    title = cleanTitle,
                    instruction = cleanInstr,
                    dueAtMillis = System.currentTimeMillis() + dueInHours.coerceAtLeast(0) * 3_600_000L,
                    isRecurringDaily = isRecurringDaily,
                    sourceBatchName = "Custom Shed Alert"
                )
            )
            markCloudChangeForSync()
        }
    }

    fun createFlushBatch(batchCode: String, batchName: String, variety: MushroomVariety) {
        viewModelScope.launch {
            val cleanCode = SecurityGuard.sanitizeTextInput(batchCode, maxLength = 40).ifBlank { "MC-F1" }
            val cleanName = SecurityGuard.sanitizeTextInput(batchName, maxLength = 120).ifBlank { cleanCode }
            repository.upsertFlushBatch(
                FlushBatchEntity(
                    batchCode = cleanCode,
                    batchName = cleanName,
                    varietyKey = variety.name,
                    spawnDateMillis = System.currentTimeMillis(),
                    currentFlushNumber = 1
                )
            )
            markCloudChangeForSync()
        }
    }

    fun logFlushHarvest(batch: FlushBatchEntity, flushNumber: Int, weightKg: Double) {
        viewModelScope.launch {
            val strings = stringsFor(language.value)
            val updated = when (flushNumber) {
                1 -> batch.copy(
                    flush1WeightKg = weightKg,
                    currentFlushNumber = 2,
                    lastHarvestMillis = System.currentTimeMillis(),
                    statusNote = strings.flush1RestAlert
                )
                2 -> batch.copy(
                    flush2WeightKg = weightKg,
                    currentFlushNumber = 3,
                    lastHarvestMillis = System.currentTimeMillis(),
                    statusNote = strings.flush2PrepAlert
                )
                else -> batch.copy(
                    flush3WeightKg = weightKg,
                    currentFlushNumber = 3,
                    lastHarvestMillis = System.currentTimeMillis(),
                    statusNote = strings.flush3CompleteAlert
                )
            }
            repository.upsertFlushBatch(updated)
            if (flushNumber < 3) {
                repository.upsertMilestone(
                    MilestoneAlertEntity(
                        title = "${batch.batchCode}: Expect Flush ${flushNumber + 1}",
                        instruction = if (flushNumber == 1) strings.flush1RestAlert else strings.flush2PrepAlert,
                        dueAtMillis = System.currentTimeMillis() + 7L * 24L * 3_600_000L,
                        sourceBatchName = batch.batchCode
                    )
                )
            }
            markCloudChangeForSync()
        }
    }

    fun deleteFlushBatch(id: Long) {
        viewModelScope.launch {
            repository.deleteFlushBatch(id)
            markCloudChangeForSync()
        }
    }

    // --- Krishi News & Live Grounded Updates ---
    fun refreshLiveKrishiNews() {
        if (_isRefreshingNews.value || !isOnline.value) return
        viewModelScope.launch {
            _isRefreshingNews.value = true
            try {
                val state = IndianState.fromKey(farmPrefs.value.selectedStateKey)
                val res = aiService.fetchLiveKrishiNews(language.value, state)
                _groundingSources.value = res.webSources
                if (res.items.isNotEmpty()) {
                    val entities = res.items.map { item ->
                        KrishiNewsEntity(
                            title = item.title,
                            categoryKey = item.category.name,
                            summary = item.summary,
                            dateLabel = item.dateLabel,
                            sourceName = item.sourceName,
                            sourceUrl = item.sourceUrl,
                            stateKey = state.name,
                            isLiveSearchResult = true
                        )
                    }
                    repository.replaceLiveNews(entities)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Live Krishi news fetch failed", e)
                _snackbarMessage.value = e.localizedMessage ?: "Unable to fetch live updates right now."
            } finally {
                _isRefreshingNews.value = false
            }
        }
    }

    fun toggleBookmarkNews(item: KrishiNewsEntity) {
        viewModelScope.launch {
            val nextBookmarked = !item.isBookmarked
            repository.setNewsBookmarked(item.id, nextBookmarked)
            if (nextBookmarked) {
                repository.upsertMilestone(
                    MilestoneAlertEntity(
                        title = "Krishi Reminder: ${item.title}",
                        instruction = item.summary,
                        dueAtMillis = System.currentTimeMillis() + 24L * 3_600_000L,
                        sourceBatchName = item.sourceName
                    )
                )
            }
        }
    }

    // --- Harvest-to-Market Bridge, Seller Procurement & Buyer Cart ---
    fun listHarvestOnMarket(
        card: ActiveHealthCardContext,
        weightKg: Double,
        pricePerKg: Double,
        qualityGrade: String,
        district: WbDistrict,
        pinCode: String,
        packType: ListingPackType,
        state: IndianState = IndianState.stateForPin(pinCode),
        isPhotoVerified: Boolean = false,
        verifiedPhotoPath: String = "",
        isVideoVerified: Boolean = false,
        verifiedVideoPath: String = "",
        onNavigateToMarket: () -> Unit
    ) {
        val strings = stringsFor(language.value)
        val cleanPin = SecurityGuard.sanitizePinCodeInput(pinCode).ifBlank { state.defaultPin }
        if (!SecurityGuard.isValidIndianPinCode(cleanPin)) {
            _snackbarMessage.value = strings.secInvalidWbPinMsg
            return
        }
        if (!isPhotoVerified) {
            _snackbarMessage.value = strings.photoRequiredErrorMsg
            return
        }
        if (!isVideoVerified) {
            _snackbarMessage.value = strings.videoRequiredListingErrorMsg
            return
        }
        val cleanBatchName = SecurityGuard.sanitizeTextInput(card.batchName, maxLength = 120).ifBlank { "Harvest Batch" }
        val cleanGrade = SecurityGuard.sanitizeTextInput(qualityGrade, maxLength = 40).ifBlank { "Grade A" }
        viewModelScope.launch {
            val batchNum = (marketListings.value.size + 1).toString().padStart(2, '0')
            val code = "MC-BATCH-$batchNum"
            repository.upsertMarketListing(
                MarketListingEntity(
                    batchCode = code,
                    batchName = cleanBatchName,
                    varietyKey = card.variety.name,
                    weightKg = weightKg,
                    pricePerKgInr = pricePerKg,
                    healthScore = card.result.readinessOrHealthScore,
                    qualityGrade = cleanGrade,
                    districtKey = district.name,
                    pinCode = cleanPin,
                    packTypeKey = packType.name,
                    farmerPlanKey = farmPrefs.value.subscriptionPlan.name,
                    stateKey = state.name,
                    isPhotoVerified = isPhotoVerified,
                    verifiedPhotoPath = verifiedPhotoPath,
                    isVideoVerified = isVideoVerified,
                    verifiedVideoPath = verifiedVideoPath,
                    videoExpiresAtMillis = VideoVerificationEngine.computeExpiryAfterDeliveryMillis()
                )
            )
            _snackbarMessage.value = strings.harvestListedSuccessMsg
            markCloudChangeForSync()
            onNavigateToMarket()
        }
    }

    fun deleteMarketListing(id: Long) {
        viewModelScope.launch {
            repository.deleteMarketListing(id)
            markCloudChangeForSync()
        }
    }

    fun acceptFarmerBatch(listing: MarketListingEntity) {
        viewModelScope.launch {
            repository.updateListingAccepted(listing.id, true, "Accepted for Retail")
            val variety = MushroomVariety.fromName(listing.varietyKey)
            val district = WbDistrict.entries.firstOrNull { it.name == listing.districtKey } ?: WbDistrict.HOWRAH
            val isFresh = listing.packTypeKey == ListingPackType.FRESH_PUNNET.name
            val cat = if (isFresh) RetailSkuCategory.FRESH_PUNNETS else RetailSkuCategory.DRIED_POWDER
            val retailPrice = if (isFresh) (listing.pricePerKgInr * 0.25).coerceAtLeast(50.0) else listing.pricePerKgInr
            repository.upsertRetailSku(
                RetailSkuEntity(
                    titleEn = "Fresh ${variety.apiName.substringBefore(" (")} (${listing.qualityGrade})",
                    titleBn = "তাজা ${variety.label(stringsFor(AppLanguage.BENGALI))} (${listing.qualityGrade})",
                    titleHi = "ताज़ा ${variety.label(stringsFor(AppLanguage.HINDI))} (${listing.qualityGrade})",
                    categoryKey = cat.name,
                    varietyKey = variety.name,
                    packWeightLabel = if (isFresh) "200g Punnet" else "1 kg Bulk",
                    priceInr = retailPrice,
                    inStock = true,
                    stockUnits = listing.weightKg.toInt().coerceAtLeast(10),
                    originDistrict = district.displayEn,
                    originPinCode = listing.pinCode,
                    stateKey = listing.stateKey,
                    farmerBatchCode = listing.batchCode,
                    harvestDateLabel = "Harvested Today",
                    aiHealthScore = listing.healthScore,
                    isFreshPerishable = isFresh,
                    isPhotoVerified = listing.isPhotoVerified,
                    isVideoVerified = listing.isVideoVerified,
                    verifiedVideoPath = listing.verifiedVideoPath,
                    videoExpiresAtMillis = listing.videoExpiresAtMillis
                )
            )
            _snackbarMessage.value = "Accepted ${listing.batchCode} & stocked on Storefront!"
            markCloudChangeForSync()
        }
    }

    fun updateSkuInventory(id: Long, priceInr: Double, inStock: Boolean, stockUnits: Int) {
        viewModelScope.launch {
            repository.updateSkuInventory(id, priceInr, inStock, stockUnits)
        }
    }

    fun addRetailSku(sku: RetailSkuEntity) {
        val strings = stringsFor(language.value)
        if (!sku.isPhotoVerified) {
            _snackbarMessage.value = strings.photoRequiredErrorMsg
            return
        }
        if (!sku.isVideoVerified) {
            _snackbarMessage.value = strings.videoRequiredListingErrorMsg
            return
        }
        viewModelScope.launch {
            val clean = sku.copy(
                titleEn = SecurityGuard.sanitizeTextInput(sku.titleEn, maxLength = 120).ifBlank { "Mushroom Pack" },
                titleBn = SecurityGuard.sanitizeTextInput(sku.titleBn, maxLength = 120).ifBlank { "মাশরুম প্যাক" },
                titleHi = SecurityGuard.sanitizeTextInput(sku.titleHi, maxLength = 120).ifBlank { "मशरूम पैक" },
                originDistrict = SecurityGuard.sanitizeTextInput(sku.originDistrict, maxLength = 60),
                originPinCode = SecurityGuard.sanitizePinCodeInput(sku.originPinCode),
                videoExpiresAtMillis = VideoVerificationEngine.computeExpiryAfterDeliveryMillis()
            )
            repository.upsertRetailSku(clean)
        }
    }

    fun updateOrderStatus(id: Long, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(id, status.name)
            markCloudChangeForSync()
        }
    }

    fun addToCart(sku: RetailSkuEntity) {
        val title = when (language.value) {
            AppLanguage.BENGALI -> sku.titleBn
            AppLanguage.HINDI -> sku.titleHi.ifBlank { sku.titleEn }
            AppLanguage.ENGLISH -> sku.titleEn
        }
        val cat = RetailSkuCategory.entries.firstOrNull { it.name == sku.categoryKey } ?: RetailSkuCategory.FRESH_PUNNETS
        val unitWeightKg = CartItem.estimateUnitWeightKg(sku.packWeightLabel, cat)
        _cartItems.update { current ->
            val existing = current.firstOrNull { it.skuId == sku.id }
            if (existing != null) {
                current.map { if (it.skuId == sku.id) it.copy(quantity = it.quantity + 1) else it }
            } else {
                current + CartItem(
                    skuId = sku.id,
                    title = title,
                    category = cat,
                    priceInr = sku.priceInr,
                    quantity = 1,
                    farmerBatchId = sku.farmerBatchCode,
                    healthScore = sku.aiHealthScore,
                    isFreshPerishable = sku.isFreshPerishable,
                    unitWeightKg = unitWeightKg
                )
            }
        }
        _snackbarMessage.value = "$title added to cart"
    }

    fun updateCartItemQuantity(skuId: Long, newQty: Int) {
        _cartItems.update { current ->
            if (newQty <= 0) {
                current.filterNot { it.skuId == skuId }
            } else {
                current.map { if (it.skuId == skuId) it.copy(quantity = newQty) else it }
            }
        }
    }

    fun placeBuyerOrder(
        buyerName: String,
        buyerPhone: String,
        pinCode: String,
        paymentMethod: OrderPaymentMethod,
        isVideoVerified: Boolean = false,
        verifiedVideoPath: String = ""
    ) {
        val items = _cartItems.value
        if (items.isEmpty()) return
        val strings = stringsFor(language.value)
        val cleanName = SecurityGuard.sanitizeTextInput(buyerName, maxLength = 80).ifBlank { "Customer" }
        val cleanPhone = SecurityGuard.sanitizeTextInput(buyerPhone, maxLength = 20)
        val cleanPin = SecurityGuard.sanitizePinCodeInput(pinCode)
        if (!SecurityGuard.isValidIndianPinCode(cleanPin)) {
            _snackbarMessage.value = strings.secInvalidWbPinMsg
            return
        }
        viewModelScope.launch {
            val activeAcc = authAccountStore.getSnapshot().activeAccount
            val isHomeConsumer = activeAcc == null ||
                (activeAcc.role == UserRole.BUYER &&
                    BuyerType.fromKey(activeAcc.buyerTypeKey) == BuyerType.HOME_RETAIL &&
                    !activeAcc.isPhotoVerified)
            val totalWeightKg = CartItem.totalCartWeightKg(items)
            if (isHomeConsumer && totalWeightKg > 5.0) {
                _snackbarMessage.value = strings.homeBuyerLimitExceededMsg
                return@launch
            }
            val total = items.sumOf { it.priceInr * it.quantity }
            val requiresBulkVideo = totalWeightKg >= 10.0 ||
                (paymentMethod == OrderPaymentMethod.COD && total >= 1500.0)
            if (requiresBulkVideo && !isVideoVerified) {
                _snackbarMessage.value = strings.videoRequiredBulkBuyerErrorMsg
                return@launch
            }

            val qualifiesForProBundle = MonetizationEngine.qualifiesForFreeProBundle(items, total)
            val summary = items.joinToString(", ") { "${it.quantity}× ${it.title}" }
            val primaryItem = items.first()
            val ordCode = "MC-ORD-${(marketOrders.value.size + 101)}"
            val deliveryOtp = PinProximityEngine.generateOrderOtp()
            val state = IndianState.stateForPin(cleanPin)
            repository.upsertOrder(
                MarketOrderEntity(
                    orderCode = ordCode,
                    buyerName = cleanName,
                    buyerPhone = cleanPhone,
                    deliveryPinCode = cleanPin,
                    deliveryDistrict = "${state.hubCity}, ${state.displayEn}",
                    itemsSummary = summary,
                    totalAmountInr = total,
                    paymentMethodKey = paymentMethod.name,
                    statusKey = OrderStatus.PENDING.name,
                    batchCode = primaryItem.farmerBatchId,
                    harvestDateLabel = "Harvested Today",
                    aiHealthScore = primaryItem.healthScore,
                    includesFreshPerishable = items.any { it.isFreshPerishable },
                    deliveryOtp = deliveryOtp,
                    isOtpVerified = false,
                    isVideoVerified = isVideoVerified,
                    verifiedVideoPath = verifiedVideoPath,
                    videoExpiresAtMillis = if (isVideoVerified) {
                        VideoVerificationEngine.computeExpiryAfterDeliveryMillis()
                    } else {
                        0L
                    }
                )
            )
            _cartItems.value = emptyList()
            if (qualifiesForProBundle) {
                val expiry = languagePrefs.grantFreeProBundle30Days()
                _bundleUnlockedExpiryMillis.value = expiry
                _snackbarMessage.value = strings.bundleUnlockedTitle
            } else {
                _snackbarMessage.value = strings.orderPlacedMsg
            }
            markCloudChangeForSync()
        }
    }

    fun verifyAndDeliverOrder(orderId: Long, enteredOtp: String): Boolean {
        val strings = stringsFor(language.value)
        val order = marketOrders.value.firstOrNull { it.id == orderId } ?: return false
        val ok = PinProximityEngine.verifyOrderOtp(order.deliveryOtp, enteredOtp)
        if (ok) {
            viewModelScope.launch {
                VideoVerificationEngine.purgeVideoFiles(listOf(order.verifiedVideoPath))
                repository.markOrderOtpVerifiedAndDelivered(orderId)
                _snackbarMessage.value = strings.otpSuccessMsg
                markCloudChangeForSync()
            }
            return true
        } else {
            _snackbarMessage.value = strings.otpWrongMsg
            return false
        }
    }

    // --- Network Member & Video Note Methods ---
    fun toggleNetworkConnect(member: NetworkMemberEntity) {
        viewModelScope.launch {
            val next = !member.isConnected
            repository.setNetworkMemberConnected(member.id, next)
            val strings = stringsFor(language.value)
            _snackbarMessage.value = if (next) "${member.displayName}: ${strings.connectedBadge}" else "Disconnected"
        }
    }

    fun flagNetworkMemberSuspicious(member: NetworkMemberEntity) {
        viewModelScope.launch {
            val next = !member.isReportedSuspicious
            repository.setNetworkMemberSuspicious(member.id, next)
            val strings = stringsFor(language.value)
            if (next) _snackbarMessage.value = strings.reportSubmittedMsg
        }
    }

    fun flagListingSuspicious(listing: MarketListingEntity) {
        viewModelScope.launch {
            val next = !listing.isReportedSuspicious
            repository.flagListingSuspicious(listing.id, next)
            val strings = stringsFor(language.value)
            if (next) _snackbarMessage.value = strings.reportSubmittedMsg
        }
    }

    fun openVideoConnect(targetMemberName: String? = null) {
        _videoCallTargetMember.value = targetMemberName
        val cleanRoomId = (targetMemberName ?: "General").replace(Regex("[^a-zA-Z0-9]"), "")
        val timestamp = System.currentTimeMillis() % 100000
        _activeJitsiRoomUrl.value = "https://meet.jit.si/MushCraft-Trade-$cleanRoomId-$timestamp"
        _showVideoConnectModal.value = true
    }

    fun closeVideoConnect() {
        _showVideoConnectModal.value = false
    }

    fun generateNewJitsiRoom(partnerName: String?) {
        val clean = (partnerName ?: "General").replace(Regex("[^a-zA-Z0-9]"), "")
        val timestamp = System.currentTimeMillis() % 100000
        _activeJitsiRoomUrl.value = "https://meet.jit.si/MushCraft-Trade-$clean-$timestamp"
    }

    fun saveRecordedVideoNote(
        uri: Uri,
        caption: String,
        targetMemberName: String? = null,
        attachedListingCode: String? = null
    ) {
        viewModelScope.launch {
            val savedPath = ImageUtils.saveVideoNoteFromUri(getApplication(), uri)
            if (savedPath != null) {
                val author = authAccountStore.getSnapshot().activeAccount?.fullName ?: "Grower"
                repository.upsertVideoNote(
                    VideoNoteEntity(
                        title = "15s Inspection • ${targetMemberName ?: "Farm Harvest"}",
                        caption = caption.ifBlank { "Crop hygiene & harvest verification" },
                        authorName = author,
                        targetMemberName = targetMemberName ?: "",
                        videoFilePath = savedPath,
                        durationSec = 15,
                        attachedListingCode = attachedListingCode ?: ""
                    )
                )
                _snackbarMessage.value = stringsFor(language.value).videoNoteSavedMsg
            }
        }
    }

    fun deleteVideoNote(id: Long) {
        viewModelScope.launch {
            repository.deleteVideoNote(id)
        }
    }

    // --- Authentication, Biometric Quick-Login & Cloud Backup Engine ---
    fun openAuthModal() {
        _showAuthModal.value = true
    }

    fun closeAuthModal() {
        _showAuthModal.value = false
    }

    fun continueAsGuestDemo() {
        viewModelScope.launch {
            authAccountStore.setGuestDemoActive(true)
            _showAuthModal.value = false
        }
    }

    fun switchOrSignOutAccount(credentialManager: CredentialManager) {
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "ClearCredentialState warning", e)
                } finally {
                    Firebase.auth.signOut()
                    authAccountStore.signOutLocalSession()
                    _showAuthModal.value = true
                }
            }
        }
    }

    fun loginWithMobile(
        mobileRaw: String,
        password: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val strings = stringsFor(language.value)
            val lockoutSec = SecurityGuard.getLoginLockoutRemainingSeconds()
            if (lockoutSec > 0) {
                onError("${strings.secLoginLockedPrefix} $lockoutSec ${strings.secLoginLockedSuffix}")
                return@launch
            }
            val normalized = AuthSecurityUtils.normalizeIndianMobile(mobileRaw)
            if (normalized == null) {
                onError(strings.authInvalidMobileMsg)
                return@launch
            }
            val account = authAccountStore.getSnapshot().accounts.firstOrNull { it.mobileNumber == normalized }
            if (account == null) {
                val fail = SecurityGuard.recordFailedLoginAttempt()
                if (fail.lockedOut) {
                    onError("${strings.secLoginLockedPrefix} ${fail.remainingSeconds} ${strings.secLoginLockedSuffix}")
                } else {
                    onError("${strings.authAccountNotFoundMsg} (${fail.attemptsRemaining} ${strings.secAttemptsRemainingSuffix})")
                }
                return@launch
            }
            if (!AuthSecurityUtils.verifyPassword(password, account.passwordSalt, account.passwordHash)) {
                val fail = SecurityGuard.recordFailedLoginAttempt()
                if (fail.lockedOut) {
                    onError("${strings.secLoginLockedPrefix} ${fail.remainingSeconds} ${strings.secLoginLockedSuffix}")
                } else {
                    onError("${strings.authWrongCredentialsMsg} (${fail.attemptsRemaining} ${strings.secAttemptsRemainingSuffix})")
                }
                return@launch
            }
            SecurityGuard.resetLoginAttempts()
            authAccountStore.setActiveMobile(normalized)
            languagePrefs.setActiveRole(account.role)
            _snackbarMessage.value = strings.authLoginSuccessMsg
            onSuccess()
            markCloudChangeForSync()
        }
    }

    fun registerAccount(
        fullName: String,
        mobileRaw: String,
        password: String,
        role: UserRole,
        district: WbDistrict,
        pinCode: String,
        state: IndianState = IndianState.stateForPin(pinCode),
        buyerType: BuyerType = BuyerType.HOME_RETAIL,
        isPhotoVerified: Boolean = false,
        verifiedPhotoPath: String = "",
        onError: (String) -> Unit,
        onSuccess: (registeredMobile: String) -> Unit
    ) {
        viewModelScope.launch {
            val strings = stringsFor(language.value)
            val cleanName = SecurityGuard.sanitizeTextInput(fullName, maxLength = 80)
            if (cleanName.isBlank()) {
                onError(strings.authMissingNameMsg)
                return@launch
            }
            val cleanPin = SecurityGuard.sanitizePinCodeInput(pinCode).ifBlank { state.defaultPin }
            if (!SecurityGuard.isValidIndianPinCode(cleanPin)) {
                onError(strings.secInvalidWbPinMsg)
                return@launch
            }
            val normalized = AuthSecurityUtils.normalizeIndianMobile(mobileRaw)
            if (normalized == null) {
                onError(strings.authInvalidMobileMsg)
                return@launch
            }
            if (password.length < 6) {
                onError(strings.authShortPasswordMsg)
                return@launch
            }
            val requiresPhoto = role == UserRole.FARMER ||
                role == UserRole.SELLER ||
                (role == UserRole.BUYER && buyerType == BuyerType.WHOLESALE_HOTEL)
            if (requiresPhoto && !isPhotoVerified) {
                onError(strings.photoRequiredErrorMsg)
                return@launch
            }

            val salt = AuthSecurityUtils.generateSaltHex()
            val hash = AuthSecurityUtils.hashPassword(password, salt)
            val account = LocalUserAccount(
                mobileNumber = normalized,
                fullName = cleanName,
                role = role,
                district = district,
                pinCode = cleanPin,
                passwordHash = hash,
                passwordSalt = salt,
                biometricEnabled = false,
                stateKey = state.name,
                buyerTypeKey = if (role == UserRole.BUYER) buyerType.name else BuyerType.WHOLESALE_HOTEL.name,
                isPhotoVerified = isPhotoVerified,
                verifiedPhotoPath = verifiedPhotoPath
            )
            SecurityGuard.resetLoginAttempts()
            authAccountStore.upsertAndActivateAccount(account)
            languagePrefs.setActiveRole(role)
            languagePrefs.setSelectedStateKey(state.name)
            _snackbarMessage.value = strings.authRegisterSuccessMsg
            onSuccess(normalized)
            markCloudChangeForSync()
        }
    }

    fun resetPassword(
        mobileRaw: String,
        newPassword: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val strings = stringsFor(language.value)
            val normalized = AuthSecurityUtils.normalizeIndianMobile(mobileRaw)
            if (normalized == null) {
                onError(strings.authInvalidMobileMsg)
                return@launch
            }
            if (newPassword.length < 6) {
                onError(strings.authShortPasswordMsg)
                return@launch
            }
            val account = authAccountStore.getSnapshot().accounts.firstOrNull { it.mobileNumber == normalized }
            if (account == null) {
                onError(strings.authAccountNotFoundMsg)
                return@launch
            }
            val salt = AuthSecurityUtils.generateSaltHex()
            val hash = AuthSecurityUtils.hashPassword(newPassword, salt)
            SecurityGuard.resetLoginAttempts()
            authAccountStore.updatePassword(normalized, hash, salt)
            languagePrefs.setActiveRole(account.role)
            _snackbarMessage.value = strings.authPasswordResetSuccessMsg
            onSuccess()
            markCloudChangeForSync()
        }
    }

    fun unlockWithBiometric(mobileNumber: String) {
        viewModelScope.launch {
            val account = authAccountStore.getSnapshot().accounts.firstOrNull { it.mobileNumber == mobileNumber }
                ?: return@launch
            SecurityGuard.resetLoginAttempts()
            authAccountStore.setActiveMobile(mobileNumber)
            languagePrefs.setActiveRole(account.role)
            _snackbarMessage.value = stringsFor(language.value).authLoginSuccessMsg
        }
    }

    fun toggleBiometricOptIn(mobileNumber: String, enabled: Boolean) {
        viewModelScope.launch {
            authAccountStore.setBiometricEnabled(mobileNumber, enabled)
            markCloudChangeForSync()
        }
    }

    fun onFirebaseGoogleAuthChanged() {
        viewModelScope.launch {
            if (Firebase.auth.currentUser != null) {
                authAccountStore.setGuestDemoActive(false)
                if (isOnline.value) {
                    backupToCloudNow(silent = true)
                }
            }
        }
    }

    fun signOutAll(credentialManager: CredentialManager) {
        switchOrSignOutAccount(credentialManager)
    }

    private fun markCloudChangeForSync() {
        viewModelScope.launch {
            authAccountStore.markCloudSyncStatus(lastBackupEpochMs = 0L, pendingSync = true)
            if (isOnline.value && Firebase.auth.currentUser != null) {
                backupToCloudNow(silent = true)
            }
        }
    }

    fun backupToCloudNow(silent: Boolean = false) {
        val strings = stringsFor(language.value)
        if (!isOnline.value) {
            viewModelScope.launch {
                authAccountStore.markCloudSyncStatus(lastBackupEpochMs = 0L, pendingSync = true)
            }
            if (!silent) {
                _snackbarMessage.value = strings.cloudOfflineQueuedStatus
            }
            return
        }
        if (Firebase.auth.currentUser == null) {
            if (!silent) {
                _snackbarMessage.value = strings.cloudSignInRequiredMsg
                _showAuthModal.value = true
            }
            return
        }
        if (_isSyncingCloud.value) return
        viewModelScope.launch {
            _isSyncingCloud.value = true
            try {
                val session = authAccountStore.getSnapshot()
                val res = cloudBackupRepository.syncAllToCloud(
                    profile = session.activeAccount,
                    prefs = farmPrefs.value,
                    batchChecks = batchHistory.value,
                    ledgerBatches = ledgerBatches.value,
                    flushBatches = flushBatches.value,
                    milestones = milestones.value,
                    marketListings = marketListings.value,
                    marketOrders = marketOrders.value
                )
                res.onSuccess { ts ->
                    authAccountStore.markCloudSyncStatus(lastBackupEpochMs = ts, pendingSync = false)
                    if (!silent) {
                        _snackbarMessage.value = strings.cloudBackupSuccessMsg
                    }
                }.onFailure { err ->
                    authAccountStore.markCloudSyncStatus(lastBackupEpochMs = 0L, pendingSync = true)
                    if (!silent) {
                        _snackbarMessage.value = err.localizedMessage ?: "Cloud sync failed."
                    }
                }
            } finally {
                _isSyncingCloud.value = false
            }
        }
    }

    fun restoreFromCloudNow() {
        val strings = stringsFor(language.value)
        if (Firebase.auth.currentUser == null) {
            _snackbarMessage.value = strings.cloudSignInRequiredMsg
            _showAuthModal.value = true
            return
        }
        if (!isOnline.value) {
            _snackbarMessage.value = strings.cloudOfflineQueuedStatus
            return
        }
        if (_isSyncingCloud.value) return
        viewModelScope.launch {
            _isSyncingCloud.value = true
            try {
                val res = cloudBackupRepository.restoreFromCloud()
                res.onSuccess { restored ->
                    restored.profile?.let { p ->
                        val role = UserRole.entries.firstOrNull { it.name == p.workspaceMode } ?: UserRole.FARMER
                        val district = WbDistrict.entries.firstOrNull { it.name == p.districtKey } ?: WbDistrict.HOWRAH
                        val resolvedState = IndianState.fromKey(p.districtKey).takeIf { it != IndianState.WEST_BENGAL }
                            ?: IndianState.stateForPin(p.pinCode)
                        if (p.mobileNumber.isNotBlank()) {
                            authAccountStore.upsertAndActivateAccount(
                                LocalUserAccount(
                                    mobileNumber = p.mobileNumber,
                                    fullName = p.fullName.ifBlank { "MushCraft Grower" },
                                    role = role,
                                    district = district,
                                    pinCode = p.pinCode.ifBlank { resolvedState.defaultPin },
                                    passwordHash = p.passwordHash,
                                    passwordSalt = p.passwordSalt,
                                    biometricEnabled = p.biometricOptIn,
                                    stateKey = resolvedState.name
                                )
                            )
                        }
                        languagePrefs.restoreFromBackupPrefs(
                            FarmPrefSnapshot(
                                language = language.value,
                                activeRole = role,
                                subscriptionPlan = SubscriptionPlan.fromName(p.subscriptionPlan),
                                demoProEnabled = p.subscriptionPlan != SubscriptionPlan.FREE.name,
                                proExpiryDateMillis = p.proExpiryDateMillis,
                                farmLat = p.farmLat,
                                farmLng = p.farmLng,
                                farmLocationLabel = p.farmLocationLabel,
                                selectedStateKey = resolvedState.name
                            )
                        )
                    }
                    restored.batchChecks.forEach { repository.saveCheck(it) }
                    restored.ledgerBatches.forEach { repository.upsertLedgerBatch(it) }
                    restored.flushBatches.forEach { repository.upsertFlushBatch(it) }
                    restored.milestones.forEach { repository.upsertMilestone(it) }
                    restored.marketListings.forEach { repository.upsertMarketListing(it) }
                    restored.marketOrders.forEach { repository.upsertOrder(it) }
                    authAccountStore.markCloudSyncStatus(
                        lastBackupEpochMs = restored.syncedAtMillis,
                        pendingSync = false
                    )
                    _snackbarMessage.value = strings.cloudRestoreSuccessMsg
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Cloud restore failed."
                }
            } finally {
                _isSyncingCloud.value = false
            }
        }
    }

    fun exportBackupJsonToUri(uri: Uri) {
        viewModelScope.launch {
            val strings = stringsFor(language.value)
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val session = authAccountStore.getSnapshot()
                    val json = BackupJsonSerializer.serializeToJson(
                        FullBackupSnapshot(
                            exportedAtMillis = System.currentTimeMillis(),
                            profile = session.activeAccount,
                            prefs = farmPrefs.value,
                            batchChecks = batchHistory.value,
                            ledgerBatches = ledgerBatches.value,
                            flushBatches = flushBatches.value,
                            milestones = milestones.value,
                            marketListings = marketListings.value,
                            marketOrders = marketOrders.value
                        )
                    )
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Unable to open output stream")
                }
            }
            result.onSuccess {
                _snackbarMessage.value = strings.cloudExportSuccessMsg
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Backup export failed."
            }
        }
    }

    fun importBackupJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            val strings = stringsFor(language.value)
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = getApplication<Application>().contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to open backup file")
                    BackupJsonSerializer.deserializeFromJson(raw)
                }
            }
            result.onSuccess { snap ->
                snap.profile?.let { authAccountStore.upsertAndActivateAccount(it) }
                languagePrefs.restoreFromBackupPrefs(snap.prefs)
                snap.batchChecks.forEach { repository.saveCheck(it) }
                snap.ledgerBatches.forEach { repository.upsertLedgerBatch(it) }
                snap.flushBatches.forEach { repository.upsertFlushBatch(it) }
                snap.milestones.forEach { repository.upsertMilestone(it) }
                snap.marketListings.forEach { repository.upsertMarketListing(it) }
                snap.marketOrders.forEach { repository.upsertOrder(it) }
                _snackbarMessage.value = strings.cloudImportSuccessMsg
                markCloudChangeForSync()
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Backup import failed."
            }
        }
    }
}
