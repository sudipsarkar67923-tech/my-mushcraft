package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AuthSessionState
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.model.BuyerType
import com.example.model.IndianState
import com.example.model.UserRole
import com.example.model.WbDistrict
import com.example.ui.theme.AlertUrgent
import com.example.ui.theme.AlertUrgentContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.LeafOptimalContainer
import com.example.util.AuthSecurityUtils
import com.example.util.BiometricAuthHelper
import com.example.util.GoogleCredentialHelper
import com.example.util.ImageUtils
import com.example.util.PhotoTrustVerifier
import com.example.util.PinProximityEngine
import com.example.util.SecurityGuard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class AuthTabMode {
    REGISTER,
    LOGIN,
    FORGOT_PASSWORD
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AuthModal(
    sessionState: AuthSessionState,
    activeRole: UserRole,
    isOnline: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    onLoginWithMobile: (mobileRaw: String, password: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
    onRegisterAccount: (
        fullName: String,
        mobileRaw: String,
        password: String,
        role: UserRole,
        district: WbDistrict,
        pinCode: String,
        state: IndianState,
        buyerType: BuyerType,
        isPhotoVerified: Boolean,
        verifiedPhotoPath: String,
        onError: (String) -> Unit,
        onSuccess: (registeredMobile: String) -> Unit
    ) -> Unit,
    onResetPassword: (mobileRaw: String, newPassword: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit,
    onBiometricUnlockSuccess: (mobileNumber: String) -> Unit,
    onToggleBiometric: (mobileNumber: String, enabled: Boolean) -> Unit,
    onContinueAsGuest: () -> Unit,
    onGoogleAuthLinked: () -> Unit,
    onSignOut: (CredentialManager) -> Unit,
    onBackupNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onExportBackupJson: (Uri) -> Unit,
    onImportBackupJson: (Uri) -> Unit,
    onErrorMsg: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val securityStatus by SecurityGuard.status.collectAsStateWithLifecycle()

    var tabMode by remember {
        mutableStateOf(
            if (sessionState.biometricQuickAccount != null || sessionState.accounts.isNotEmpty()) {
                AuthTabMode.LOGIN
            } else {
                AuthTabMode.REGISTER
            }
        )
    }
    var pendingBiometricOnboardingMobile by remember { mutableStateOf<String?>(null) }

    var selectedRole by remember(activeRole) { mutableStateOf(activeRole) }
    var buyerType by remember { mutableStateOf(BuyerType.WHOLESALE_HOTEL) }
    var fullName by remember { mutableStateOf(sessionState.activeAccount?.fullName ?: "") }
    var mobileInput by remember {
        mutableStateOf(
            sessionState.biometricQuickAccount?.mobileNumber?.removePrefix("+91")
                ?: sessionState.activeAccount?.mobileNumber?.removePrefix("+91")
                ?: ""
        )
    }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var selectedState by remember {
        mutableStateOf(
            sessionState.activeAccount?.let { IndianState.fromKey(it.stateKey) }
                ?: IndianState.WEST_BENGAL
        )
    }
    var selectedDistrict by remember {
        mutableStateOf(sessionState.activeAccount?.district ?: WbDistrict.HOWRAH)
    }
    var pinCodeInput by remember {
        mutableStateOf(sessionState.activeAccount?.pinCode ?: selectedState.defaultPin)
    }
    var stateExpanded by remember { mutableStateOf(false) }
    var districtExpanded by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var isGoogleLoading by remember { mutableStateOf(false) }

    // Mandatory Role Photo Verification state
    var pendingRegPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var isRegPhotoVerifying by remember { mutableStateOf(false) }
    var isRegPhotoVerified by remember { mutableStateOf(false) }
    var regVerifiedPhotoPath by remember { mutableStateOf("") }
    var regPhotoStatusMsg by remember { mutableStateOf<String?>(null) }

    val regPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingRegPhotoUri
        if (success && uri != null) {
            scope.launch {
                isRegPhotoVerifying = true
                regPhotoStatusMsg = null
                localError = null
                val bmp = ImageUtils.decodeAndResizeTo800(context, uri)
                if (bmp == null) {
                    isRegPhotoVerifying = false
                    isRegPhotoVerified = false
                    regPhotoStatusMsg = strings.photoRequiredErrorMsg
                    return@launch
                }
                val isWholesale = selectedRole == UserRole.BUYER && buyerType == BuyerType.WHOLESALE_HOTEL
                val res = PhotoTrustVerifier.verifyPhotoAuthenticity(
                    bitmap = bmp,
                    role = selectedRole,
                    isWholesaleBuyer = isWholesale,
                    language = language
                )
                if (res.isAuthenticRealPhoto) {
                    regVerifiedPhotoPath = ImageUtils.saveThumbnail(context, bmp, "reg_v").orEmpty()
                    isRegPhotoVerified = true
                    regPhotoStatusMsg = "${strings.photoVerifiedRealBadge} (${res.detectedSubject})"
                } else {
                    isRegPhotoVerified = false
                    regPhotoStatusMsg = res.rejectionReason.ifBlank { strings.photoRequiredErrorMsg }
                }
                isRegPhotoVerifying = false
            }
        }
    }

    val regCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = ImageUtils.createTempCameraUri(context)
            pendingRegPhotoUri = uri
            regPhotoLauncher.launch(uri)
        } else {
            regPhotoStatusMsg = strings.cameraPermissionNeeded
        }
    }

    var lockoutSecondsLeft by remember {
        mutableIntStateOf(SecurityGuard.getLoginLockoutRemainingSeconds())
    }
    LaunchedEffect(securityStatus.loginLockoutUntilMs) {
        while (true) {
            val rem = SecurityGuard.getLoginLockoutRemainingSeconds()
            lockoutSecondsLeft = rem
            if (rem <= 0) break
            delay(1000L)
        }
    }

    val biometricSupported = remember(context) {
        BiometricAuthHelper.isBiometricOrDeviceLockAvailable(context)
    }

    val isWelcomeMode = sessionState.activeAccount == null && pendingBiometricOnboardingMobile == null

    AlertDialog(
        onDismissRequest = {
            if (sessionState.hasEnteredWorkspace || pendingBiometricOnboardingMobile != null) {
                pendingBiometricOnboardingMobile = null
                onDismiss()
            } else {
                onContinueAsGuest()
            }
        },
        modifier = Modifier.testTag("auth_modal_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isWelcomeMode) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_mushroom_logo_clean),
                        contentDescription = strings.authWelcomeTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Column {
                    Text(
                        text = if (isWelcomeMode) strings.authWelcomeTitle else strings.authModalTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isWelcomeMode) strings.authWelcomeSubtitle else strings.authModalSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Step 3 Onboarding Prompt immediately after registration
                val onboardingMobile = pendingBiometricOnboardingMobile
                if (onboardingMobile != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = LeafOptimalContainer),
                        border = BorderStroke(1.5.dp, LeafOptimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_biometric_onboarding_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = strings.authBioOnboardTitle,
                                tint = LeafOptimal,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = strings.authBioOnboardTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = LeafOptimal
                            )
                            Text(
                                text = strings.authBioOnboardSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!localError.isNullOrBlank()) {
                                Text(
                                    text = localError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Button(
                                onClick = {
                                    if (!biometricSupported) {
                                        localError = strings.authBiometricNotReadyMsg
                                    } else {
                                        BiometricAuthHelper.authenticate(
                                            context = context,
                                            title = strings.authBiometricPromptTitle,
                                            subtitle = "${strings.authBiometricPromptSubtitle} (${AuthSecurityUtils.formatDisplayMobile(onboardingMobile)})",
                                            cancelLabel = strings.cancel,
                                            notReadyMessage = strings.authBiometricNotReadyMsg,
                                            failedMessage = strings.authBiometricFailedMsg,
                                            onSuccess = {
                                                onToggleBiometric(onboardingMobile, true)
                                                pendingBiometricOnboardingMobile = null
                                                onDismiss()
                                            },
                                            onError = { err ->
                                                localError = err
                                            }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("auth_bio_enable_now_btn")
                            ) {
                                Icon(Icons.Default.Fingerprint, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.authBioEnableNowBtn)
                            }
                            OutlinedButton(
                                onClick = {
                                    pendingBiometricOnboardingMobile = null
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("auth_bio_skip_btn")
                            ) {
                                Text(strings.authBioSkipBtn)
                            }
                        }
                    }
                } else {
                    val activeAcc = sessionState.activeAccount
                    if (activeAcc != null) {
                        // Logged-in Profile Card
                        Card(
                            colors = CardDefaults.cardColors(containerColor = LeafOptimalContainer),
                            border = BorderStroke(1.dp, LeafOptimal)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = activeAcc.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${AuthSecurityUtils.formatDisplayMobile(activeAcc.mobileNumber)} • ${
                                                when (activeAcc.role) {
                                                    UserRole.FARMER -> strings.roleFarmer
                                                    UserRole.SELLER -> strings.roleSeller
                                                    UserRole.BUYER -> strings.roleBuyer
                                                }
                                            }",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = JetBrainsMonoFamily,
                                            color = LeafOptimal
                                        )
                                        Text(
                                            text = "${IndianState.fromKey(activeAcc.stateKey).label(language)} • ${if (language == AppLanguage.BENGALI) activeAcc.district.displayBn else activeAcc.district.displayEn} (${activeAcc.pinCode})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (activeAcc.isPhotoVerified) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = MaterialTheme.colorScheme.surface
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = LeafOptimal, modifier = Modifier.size(13.dp))
                                                    Text(
                                                        text = strings.photoVerifiedRealBadge,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = LeafOptimal,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = LeafOptimal
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = null,
                                            tint = LeafOptimal
                                        )
                                        Text(
                                            text = strings.authBiometricToggleLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Switch(
                                        checked = activeAcc.biometricEnabled,
                                        onCheckedChange = { enabled ->
                                            if (enabled && !biometricSupported) {
                                                localError = strings.authBiometricNotReadyMsg
                                            } else {
                                                onToggleBiometric(activeAcc.mobileNumber, enabled)
                                            }
                                        },
                                        modifier = Modifier.testTag("auth_biometric_toggle")
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        GoogleCredentialHelper.signOut(credentialManager, scope) {
                                            onSignOut(credentialManager)
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("auth_signout_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(strings.authSignOutSwitchMenu)
                                }
                            }
                        }
                    } else {
                        // First-Time Onboarding & Login Welcome Card: 2-tab switch
                        if (tabMode != AuthTabMode.FORGOT_PASSWORD) {
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SegmentedButton(
                                    selected = tabMode == AuthTabMode.REGISTER,
                                    onClick = {
                                        tabMode = AuthTabMode.REGISTER
                                        localError = null
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("auth_register_tab")
                                ) {
                                    Text(
                                        text = strings.authRegisterTab,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                SegmentedButton(
                                    selected = tabMode == AuthTabMode.LOGIN,
                                    onClick = {
                                        tabMode = AuthTabMode.LOGIN
                                        localError = null
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("auth_login_tab")
                                ) {
                                    Text(
                                        text = strings.authLoginTab,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TextButton(
                                    onClick = {
                                        tabMode = AuthTabMode.LOGIN
                                        localError = null
                                    },
                                    modifier = Modifier.testTag("auth_back_to_login_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = strings.authBackToLoginBtn,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(strings.authBackToLoginBtn)
                                }
                            }
                        }

                        if (tabMode == AuthTabMode.LOGIN) {
                            // Prominent 1-Tap Biometric Quick Unlock when previously saved
                            val quickBioAcc = sessionState.biometricQuickAccount
                            if (quickBioAcc != null) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = LeafOptimalContainer),
                                    border = BorderStroke(1.5.dp, LeafOptimal),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = strings.authQuickUnlockBadge,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LeafOptimal,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Button(
                                            onClick = {
                                                BiometricAuthHelper.authenticate(
                                                    context = context,
                                                    title = strings.authBiometricPromptTitle,
                                                    subtitle = "${strings.authBiometricPromptSubtitle} (${AuthSecurityUtils.formatDisplayMobile(quickBioAcc.mobileNumber)})",
                                                    cancelLabel = strings.cancel,
                                                    notReadyMessage = strings.authBiometricNotReadyMsg,
                                                    failedMessage = strings.authBiometricFailedMsg,
                                                    onSuccess = {
                                                        onBiometricUnlockSuccess(quickBioAcc.mobileNumber)
                                                        onDismiss()
                                                    },
                                                    onError = { msg -> localError = msg }
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = LeafOptimal),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .testTag("auth_biometric_login_btn")
                                        ) {
                                            Icon(Icons.Default.Fingerprint, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${strings.authBiometricLoginBtn} (${quickBioAcc.fullName})",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = strings.authOrMobileLoginLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (tabMode == AuthTabMode.REGISTER) {
                            // Step 1: Role Selector Cards
                            Text(
                                text = strings.authStep1RoleTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RoleSelectCard(
                                    label = strings.roleFarmer,
                                    icon = Icons.Default.Agriculture,
                                    selected = selectedRole == UserRole.FARMER,
                                    onClick = {
                                        selectedRole = UserRole.FARMER
                                        isRegPhotoVerified = false
                                        regPhotoStatusMsg = null
                                    },
                                    testTag = "auth_role_farmer"
                                )
                                RoleSelectCard(
                                    label = strings.roleSeller,
                                    icon = Icons.Default.Storefront,
                                    selected = selectedRole == UserRole.SELLER,
                                    onClick = {
                                        selectedRole = UserRole.SELLER
                                        isRegPhotoVerified = false
                                        regPhotoStatusMsg = null
                                    },
                                    testTag = "auth_role_seller"
                                )
                                RoleSelectCard(
                                    label = strings.roleBuyer,
                                    icon = Icons.Default.ShoppingBag,
                                    selected = selectedRole == UserRole.BUYER,
                                    onClick = {
                                        selectedRole = UserRole.BUYER
                                        isRegPhotoVerified = false
                                        regPhotoStatusMsg = null
                                    },
                                    testTag = "auth_role_buyer"
                                )
                            }

                            if (selectedRole == UserRole.BUYER) {
                                Text(
                                    text = strings.buyerTypeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = buyerType == BuyerType.WHOLESALE_HOTEL,
                                        onClick = {
                                            buyerType = BuyerType.WHOLESALE_HOTEL
                                            isRegPhotoVerified = false
                                            regPhotoStatusMsg = null
                                        },
                                        label = { Text(strings.buyerTypeWholesaleLabel) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("auth_buyer_wholesale_chip")
                                    )
                                    FilterChip(
                                        selected = buyerType == BuyerType.HOME_RETAIL,
                                        onClick = {
                                            buyerType = BuyerType.HOME_RETAIL
                                            regPhotoStatusMsg = null
                                        },
                                        label = { Text(strings.buyerTypeHomeRetailLabel) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("auth_buyer_home_chip")
                                    )
                                }
                                if (buyerType == BuyerType.HOME_RETAIL) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = LeafOptimalContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = strings.homeBuyerLimitBanner,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LeafOptimal,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider()

                            // Step 2: Farm & Account Details
                            Text(
                                text = strings.authStep2DetailsTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it; localError = null },
                                label = { Text(strings.authFullNameLabel) },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_fullname_input")
                            )

                            ExposedDropdownMenuBox(
                                expanded = stateExpanded,
                                onExpandedChange = { stateExpanded = !stateExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedState.label(language),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.stateLabel) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .testTag("auth_state_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = stateExpanded,
                                    onDismissRequest = { stateExpanded = false }
                                ) {
                                    IndianState.entries.forEach { st ->
                                        DropdownMenuItem(
                                            text = { Text(st.label(language)) },
                                            onClick = {
                                                selectedState = st
                                                pinCodeInput = st.defaultPin
                                                selectedDistrict = WbDistrict.districtForPin(st.defaultPin)
                                                stateExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            ExposedDropdownMenuBox(
                                expanded = districtExpanded,
                                onExpandedChange = { districtExpanded = !districtExpanded }
                            ) {
                                OutlinedTextField(
                                    value = if (language == AppLanguage.BENGALI) selectedDistrict.displayBn else selectedDistrict.displayEn,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(strings.authDistrictLabel) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = districtExpanded) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                )
                                ExposedDropdownMenu(
                                    expanded = districtExpanded,
                                    onDismissRequest = { districtExpanded = false }
                                ) {
                                    WbDistrict.entries.forEach { d ->
                                        DropdownMenuItem(
                                            text = { Text(if (language == AppLanguage.BENGALI) d.displayBn else d.displayEn) },
                                            onClick = {
                                                selectedDistrict = d
                                                pinCodeInput = d.defaultPin
                                                selectedState = IndianState.stateForPin(d.defaultPin)
                                                districtExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = pinCodeInput,
                                onValueChange = { next ->
                                    val sanitized = SecurityGuard.sanitizePinCodeInput(next)
                                    pinCodeInput = sanitized
                                    localError = null
                                    if (sanitized.length == 6 && PinProximityEngine.isValidIndianPin(sanitized)) {
                                        selectedState = IndianState.stateForPin(sanitized)
                                        selectedDistrict = WbDistrict.districtForPin(sanitized)
                                    }
                                },
                                label = { Text(strings.authPinCodeLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_pincode_input")
                            )

                            val requiresRegPhoto = selectedRole == UserRole.FARMER ||
                                selectedRole == UserRole.SELLER ||
                                (selectedRole == UserRole.BUYER && buyerType == BuyerType.WHOLESALE_HOTEL)
                            if (requiresRegPhoto) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isRegPhotoVerified) LeafOptimalContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, if (isRegPhotoVerified) LeafOptimal else MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                                    PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    val uri = ImageUtils.createTempCameraUri(context)
                                                    pendingRegPhotoUri = uri
                                                    regPhotoLauncher.launch(uri)
                                                } else {
                                                    regCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                                }
                                            },
                                            enabled = !isRegPhotoVerifying,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("auth_capture_verify_photo_btn")
                                        ) {
                                            if (isRegPhotoVerifying) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(strings.photoVerifyingMsg)
                                            } else {
                                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (isRegPhotoVerified) strings.photoVerifiedRealBadge else strings.captureMandatoryPhotoBtn,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        regPhotoStatusMsg?.let { status ->
                                            Text(
                                                text = status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isRegPhotoVerified) LeafOptimal else AlertUrgent,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // +91 Mobile & Password fields (shared across Register, Login, Reset Password)
                        OutlinedTextField(
                            value = mobileInput,
                            onValueChange = { next ->
                                mobileInput = next.filter { it.isDigit() || it == '+' }.take(13)
                                localError = null
                            },
                            label = { Text(strings.authMobileLabel) },
                            placeholder = { Text(strings.authMobileHint) },
                            prefix = { Text("+91 ", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_mobile_input")
                        )

                        OutlinedTextField(
                            value = passwordInput,
                            onValueChange = { passwordInput = it; localError = null },
                            label = {
                                Text(
                                    if (tabMode == AuthTabMode.FORGOT_PASSWORD) {
                                        strings.authNewPasswordLabel
                                    } else {
                                        strings.authPasswordLabel
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    if (tabMode == AuthTabMode.FORGOT_PASSWORD) Icons.Default.Key else Icons.Default.Lock,
                                    contentDescription = null
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = { showPassword = !showPassword },
                                    modifier = Modifier.testTag("auth_password_eye_btn")
                                ) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password visibility"
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input")
                        )

                        if (tabMode == AuthTabMode.LOGIN) {
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                TextButton(
                                    onClick = { tabMode = AuthTabMode.FORGOT_PASSWORD; localError = null },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.testTag("auth_forgot_tab")
                                ) {
                                    Text(strings.authForgotPasswordBtn, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        if (lockoutSecondsLeft > 0 && tabMode == AuthTabMode.LOGIN) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${strings.secLoginLockedPrefix} $lockoutSecondsLeft ${strings.secLoginLockedSuffix}",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else if (!localError.isNullOrBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = localError.orEmpty(),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                when (tabMode) {
                                    AuthTabMode.LOGIN -> {
                                        onLoginWithMobile(
                                            mobileInput,
                                            passwordInput,
                                            { err -> localError = err },
                                            {
                                                passwordInput = ""
                                                onDismiss()
                                            }
                                        )
                                    }
                                    AuthTabMode.REGISTER -> {
                                        onRegisterAccount(
                                            fullName,
                                            mobileInput,
                                            passwordInput,
                                            selectedRole,
                                            selectedDistrict,
                                            pinCodeInput,
                                            selectedState,
                                            buyerType,
                                            isRegPhotoVerified,
                                            regVerifiedPhotoPath,
                                            { err -> localError = err },
                                            { registeredMobile ->
                                                passwordInput = ""
                                                localError = null
                                                pendingBiometricOnboardingMobile = registeredMobile
                                            }
                                        )
                                    }
                                    AuthTabMode.FORGOT_PASSWORD -> {
                                        onResetPassword(
                                            mobileInput,
                                            passwordInput,
                                            { err -> localError = err },
                                            {
                                                passwordInput = ""
                                                tabMode = AuthTabMode.LOGIN
                                            }
                                        )
                                    }
                                }
                            },
                            enabled = !(tabMode == AuthTabMode.LOGIN && lockoutSecondsLeft > 0),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("auth_submit_btn")
                        ) {
                            Text(
                                text = when (tabMode) {
                                    AuthTabMode.LOGIN -> strings.authLoginBtn
                                    AuthTabMode.REGISTER -> strings.authRegisterBtn
                                    AuthTabMode.FORGOT_PASSWORD -> strings.authResetPasswordBtn
                                }
                            )
                        }
                    }

                    HorizontalDivider()

                    // Google Sign-In via Jetpack Credential Manager (Required for Firestore Cloud Backup)
                    if (sessionState.isCloudLinked) {
                        Surface(
                            color = LeafOptimalContainer,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, LeafOptimal)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = LeafOptimal)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.authGoogleConnectedBadge,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = LeafOptimal,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (!sessionState.googleUserEmail.isNullOrBlank()) {
                                        Text(
                                            text = sessionState.googleUserEmail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                isGoogleLoading = true
                                localError = null
                                GoogleCredentialHelper.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isGoogleLoading = false
                                        onGoogleAuthLinked()
                                    },
                                    onAuthError = { msg ->
                                        isGoogleLoading = false
                                        localError = msg
                                        onErrorMsg(msg)
                                    },
                                    onAuthCancelled = {
                                        isGoogleLoading = false
                                    }
                                )
                            },
                            enabled = !isGoogleLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("auth_google_signin_btn")
                        ) {
                            if (isGoogleLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(strings.authGoogleSyncBtn)
                        }
                    }

                    // Cloud Backup & Security Trust Badge Panel
                    CloudBackupPanel(
                        sessionState = sessionState,
                        isOnline = isOnline,
                        strings = strings,
                        onBackupNow = onBackupNow,
                        onRestoreCloud = onRestoreCloud,
                        onExportBackupJson = onExportBackupJson,
                        onImportBackupJson = onImportBackupJson
                    )

                    if (isWelcomeMode) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(
                                onClick = onContinueAsGuest,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("auth_continue_guest_btn")
                            ) {
                                Text(
                                    text = strings.authContinueGuestLink,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (pendingBiometricOnboardingMobile == null) {
                TextButton(
                    onClick = {
                        if (sessionState.hasEnteredWorkspace) {
                            onDismiss()
                        } else {
                            onContinueAsGuest()
                        }
                    }
                ) {
                    Text(if (sessionState.hasEnteredWorkspace) strings.close else strings.authContinueGuestLink)
                }
            }
        }
    )
}

@Composable
private fun RoleSelectCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) LeafOptimalContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) LeafOptimal else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) LeafOptimal else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) LeafOptimal else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = LeafOptimal,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
