package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Agriculture
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.configureAppCheck
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import com.example.model.BuyerType
import com.example.model.CheckType
import com.example.model.IndianState
import com.example.model.UserRole
import com.example.ui.MushroomFarmViewModel
import com.example.ui.components.AuthModal
import com.example.ui.components.BundleProUnlockedDialog
import com.example.ui.components.CloudSyncStatusPill
import com.example.ui.components.LanguageToggleSwitch
import com.example.ui.components.OfflineGuidesDialog
import com.example.ui.components.ProHeaderBadge
import com.example.ui.components.RoleSwitcherBar
import com.example.ui.components.SubscriptionModal
import com.example.ui.components.VideoConnectModal
import com.example.ui.components.toPartnerDirectoryEntry
import com.example.ui.screens.BatchHistoryScreen
import com.example.ui.screens.BuyerOrdersScreen
import com.example.ui.screens.BuyerShopScreen
import com.example.ui.screens.FarmerMarketScreen
import com.example.ui.screens.HealthActionCardScreen
import com.example.ui.screens.KrishiNewsScreen
import com.example.ui.screens.NetworkDirectoryScreen
import com.example.ui.screens.RoomCropCheckScreen
import com.example.ui.screens.SellerDispatchScreen
import com.example.ui.screens.SellerInventoryScreen
import com.example.ui.screens.SellerProcurementScreen
import com.example.ui.screens.ShedDashboardScreen
import com.example.ui.screens.SubstratePrepScreen
import com.example.ui.theme.HarvestGold
import com.example.ui.theme.HarvestGoldContainer
import com.example.ui.theme.LeafOptimal
import com.example.ui.theme.MushroomFarmTheme
import com.example.util.GoogleCredentialHelper
import com.example.util.MonetizationEngine

// Farmer Routes
const val ROUTE_DASHBOARD = "shed_dashboard"
const val ROUTE_SUBSTRATE_PREP = "substrate_prep"
const val ROUTE_ROOM_CROP = "room_crop"
const val ROUTE_HEALTH_CARD = "health_card"
const val ROUTE_FARMER_MARKET = "farmer_market"
const val ROUTE_KRISHI_NEWS = "krishi_news"
const val ROUTE_PROFIT_LEDGER = "profit_ledger"

// Seller Routes
const val ROUTE_SELLER_PROCUREMENT = "seller_procurement"
const val ROUTE_SELLER_INVENTORY = "seller_inventory"
const val ROUTE_SELLER_DISPATCH = "seller_dispatch"

// Buyer Routes
const val ROUTE_BUYER_SHOP = "buyer_shop"
const val ROUTE_BUYER_ORDERS = "buyer_orders"

// Pan-India Network Directory Route
const val ROUTE_NETWORK = "network"

private data class FarmNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // STEP 1: Configure App Check with launch intent before UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: MushroomFarmViewModel = viewModel()
            val language by viewModel.language.collectAsStateWithLifecycle()

            MushroomFarmTheme(isBengali = language == AppLanguage.BENGALI) {
                MushroomFarmAppShell(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushroomFarmAppShell(
    viewModel: MushroomFarmViewModel
) {
    val language by viewModel.language.collectAsStateWithLifecycle()
    val farmPrefs by viewModel.farmPrefs.collectAsStateWithLifecycle()
    val strings = remember(language) { stringsFor(language) }
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val queuedItems by viewModel.queuedItems.collectAsStateWithLifecycle()
    val isSyncingQueue by viewModel.isSyncingQueue.collectAsStateWithLifecycle()
    val selectedSeason by viewModel.selectedSeason.collectAsStateWithLifecycle()
    val substrateForm by viewModel.substrateForm.collectAsStateWithLifecycle()
    val cropForm by viewModel.cropForm.collectAsStateWithLifecycle()
    val diagnosisState by viewModel.diagnosisState.collectAsStateWithLifecycle()
    val checkedIndices by viewModel.checkedChecklistIndices.collectAsStateWithLifecycle()
    val historyRecords by viewModel.batchHistory.collectAsStateWithLifecycle()
    val ledgerBatches by viewModel.ledgerBatches.collectAsStateWithLifecycle()
    val flushBatches by viewModel.flushBatches.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    val marketListings by viewModel.marketListings.collectAsStateWithLifecycle()
    val retailSkus by viewModel.retailSkus.collectAsStateWithLifecycle()
    val marketOrders by viewModel.marketOrders.collectAsStateWithLifecycle()
    val krishiNews by viewModel.krishiNews.collectAsStateWithLifecycle()
    val groundingSources by viewModel.groundingSources.collectAsStateWithLifecycle()
    val isRefreshingNews by viewModel.isRefreshingNews.collectAsStateWithLifecycle()
    val weatherReport by viewModel.weatherReport.collectAsStateWithLifecycle()
    val isWeatherLoading by viewModel.isWeatherLoading.collectAsStateWithLifecycle()
    val distanceMeters by viewModel.distanceFromFarmMeters.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val showProModal by viewModel.showProModal.collectAsStateWithLifecycle()
    val bundleUnlockedExpiryMillis by viewModel.bundleUnlockedExpiryMillis.collectAsStateWithLifecycle()
    val authSession by viewModel.authSessionState.collectAsStateWithLifecycle()
    val showAuthModal by viewModel.showAuthModal.collectAsStateWithLifecycle()
    val showVideoConnect by viewModel.showVideoConnectModal.collectAsStateWithLifecycle()
    val activeJitsiUrl by viewModel.activeJitsiRoomUrl.collectAsStateWithLifecycle()
    val videoTarget by viewModel.videoCallTargetMember.collectAsStateWithLifecycle()
    val videoNotes by viewModel.videoNotes.collectAsStateWithLifecycle()
    val networkMembers by viewModel.networkMembers.collectAsStateWithLifecycle()

    val currentUserPin = authSession.activeAccount?.pinCode
        ?: IndianState.fromKey(farmPrefs.selectedStateKey).defaultPin
    val partnerEntries = remember(networkMembers) {
        networkMembers.map { it.toPartnerDirectoryEntry() }
    }
    val isHomeRetailBuyer = remember(authSession.activeAccount) {
        val acc = authSession.activeAccount
        acc == null || (acc.role == UserRole.BUYER &&
            BuyerType.fromKey(acc.buyerTypeKey) == BuyerType.HOME_RETAIL &&
            !acc.isPhotoVerified)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        GoogleCredentialHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = viewModel::onFirebaseGoogleAuthChanged,
            onUnauthenticated = {}
        )
    }

    var showOfflineGuides by remember { mutableStateOf(false) }
    var showProfileMenu by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (showOfflineGuides) {
        OfflineGuidesDialog(
            strings = strings,
            onDismiss = { showOfflineGuides = false }
        )
    }

    bundleUnlockedExpiryMillis?.let { expiryMs ->
        BundleProUnlockedDialog(
            expiryMillis = expiryMs,
            strings = strings,
            onDismiss = viewModel::dismissBundleUnlockedDialog
        )
    }

    if (showProModal) {
        SubscriptionModal(
            currentPlan = farmPrefs.subscriptionPlan,
            demoProEnabled = farmPrefs.demoProEnabled,
            strings = strings,
            onSelectPlan = viewModel::selectSubscriptionPlan,
            onToggleDemoPro = viewModel::toggleDemoPro,
            onDismiss = viewModel::closeProModal,
            proExpiryDateMillis = farmPrefs.proExpiryDateMillis
        )
    }

    if (showAuthModal) {
        AuthModal(
            sessionState = authSession,
            activeRole = farmPrefs.activeRole,
            isOnline = isOnline,
            language = language,
            strings = strings,
            onLoginWithMobile = viewModel::loginWithMobile,
            onRegisterAccount = viewModel::registerAccount,
            onResetPassword = viewModel::resetPassword,
            onBiometricUnlockSuccess = viewModel::unlockWithBiometric,
            onToggleBiometric = viewModel::toggleBiometricOptIn,
            onContinueAsGuest = viewModel::continueAsGuestDemo,
            onGoogleAuthLinked = viewModel::onFirebaseGoogleAuthChanged,
            onSignOut = viewModel::signOutAll,
            onBackupNow = { viewModel.backupToCloudNow() },
            onRestoreCloud = viewModel::restoreFromCloudNow,
            onExportBackupJson = viewModel::exportBackupJsonToUri,
            onImportBackupJson = viewModel::importBackupJsonFromUri,
            onErrorMsg = viewModel::postMessage,
            onDismiss = viewModel::closeAuthModal
        )
    }

    if (showVideoConnect) {
        VideoConnectModal(
            activeRoomUrl = activeJitsiUrl,
            targetPartnerName = videoTarget,
            videoNotes = videoNotes,
            strings = strings,
            onGenerateNewRoom = viewModel::generateNewJitsiRoom,
            onSaveVideoNote = viewModel::saveRecordedVideoNote,
            onDeleteVideoNote = viewModel::deleteVideoNote,
            onMessage = viewModel::postMessage,
            onDismiss = viewModel::closeVideoConnect
        )
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val activeRole = farmPrefs.activeRole
    val tabs = remember(activeRole, strings) {
        when (activeRole) {
            UserRole.FARMER -> listOf(
                FarmNavTab(
                    route = ROUTE_DASHBOARD,
                    label = strings.tabDashboard,
                    selectedIcon = Icons.Filled.Dashboard,
                    unselectedIcon = Icons.Outlined.Dashboard,
                    testTag = "nav_tab_dashboard"
                ),
                FarmNavTab(
                    route = ROUTE_SUBSTRATE_PREP,
                    label = strings.tabSubstratePrep,
                    selectedIcon = Icons.Filled.Agriculture,
                    unselectedIcon = Icons.Outlined.Agriculture,
                    testTag = "nav_tab_substrate"
                ),
                FarmNavTab(
                    route = ROUTE_ROOM_CROP,
                    label = strings.tabRoomCrop,
                    selectedIcon = Icons.Filled.Thermostat,
                    unselectedIcon = Icons.Outlined.Thermostat,
                    testTag = "nav_tab_room_crop"
                ),
                FarmNavTab(
                    route = ROUTE_HEALTH_CARD,
                    label = strings.tabHealthCard,
                    selectedIcon = Icons.Filled.Favorite,
                    unselectedIcon = Icons.Outlined.FavoriteBorder,
                    testTag = "nav_tab_health_card"
                ),
                FarmNavTab(
                    route = ROUTE_FARMER_MARKET,
                    label = strings.tabMarket,
                    selectedIcon = Icons.Filled.Storefront,
                    unselectedIcon = Icons.Outlined.Storefront,
                    testTag = "nav_tab_market"
                ),
                FarmNavTab(
                    route = ROUTE_NETWORK,
                    label = strings.tabNetwork,
                    selectedIcon = Icons.Filled.People,
                    unselectedIcon = Icons.Outlined.People,
                    testTag = "nav_tab_network"
                ),
                FarmNavTab(
                    route = ROUTE_KRISHI_NEWS,
                    label = strings.tabNews,
                    selectedIcon = Icons.Filled.Newspaper,
                    unselectedIcon = Icons.Outlined.Newspaper,
                    testTag = "nav_tab_news"
                )
            )
            UserRole.SELLER -> listOf(
                FarmNavTab(
                    route = ROUTE_SELLER_PROCUREMENT,
                    label = strings.tabSellerProcurement,
                    selectedIcon = Icons.Filled.Storefront,
                    unselectedIcon = Icons.Outlined.Storefront,
                    testTag = "nav_tab_seller_procure"
                ),
                FarmNavTab(
                    route = ROUTE_SELLER_INVENTORY,
                    label = strings.tabSellerInventory,
                    selectedIcon = Icons.Filled.Inventory2,
                    unselectedIcon = Icons.Outlined.Inventory2,
                    testTag = "nav_tab_seller_stock"
                ),
                FarmNavTab(
                    route = ROUTE_SELLER_DISPATCH,
                    label = strings.tabSellerDispatch,
                    selectedIcon = Icons.Filled.LocalShipping,
                    unselectedIcon = Icons.Outlined.LocalShipping,
                    testTag = "nav_tab_seller_dispatch"
                ),
                FarmNavTab(
                    route = ROUTE_NETWORK,
                    label = strings.tabNetwork,
                    selectedIcon = Icons.Filled.People,
                    unselectedIcon = Icons.Outlined.People,
                    testTag = "nav_tab_network"
                ),
                FarmNavTab(
                    route = ROUTE_KRISHI_NEWS,
                    label = strings.tabNews,
                    selectedIcon = Icons.Filled.Newspaper,
                    unselectedIcon = Icons.Outlined.Newspaper,
                    testTag = "nav_tab_news"
                )
            )
            UserRole.BUYER -> listOf(
                FarmNavTab(
                    route = ROUTE_BUYER_SHOP,
                    label = strings.tabBuyerShop,
                    selectedIcon = Icons.Filled.ShoppingBag,
                    unselectedIcon = Icons.Outlined.ShoppingBag,
                    testTag = "nav_tab_buyer_shop"
                ),
                FarmNavTab(
                    route = ROUTE_BUYER_ORDERS,
                    label = strings.tabBuyerOrders,
                    selectedIcon = Icons.Filled.LocalShipping,
                    unselectedIcon = Icons.Outlined.LocalShipping,
                    testTag = "nav_tab_buyer_orders"
                ),
                FarmNavTab(
                    route = ROUTE_NETWORK,
                    label = strings.tabNetwork,
                    selectedIcon = Icons.Filled.People,
                    unselectedIcon = Icons.Outlined.People,
                    testTag = "nav_tab_network"
                ),
                FarmNavTab(
                    route = ROUTE_KRISHI_NEWS,
                    label = strings.tabNews,
                    selectedIcon = Icons.Filled.Newspaper,
                    unselectedIcon = Icons.Outlined.Newspaper,
                    testTag = "nav_tab_news"
                )
            )
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(activeRole) {
        val roleStart = when (activeRole) {
            UserRole.FARMER -> ROUTE_DASHBOARD
            UserRole.SELLER -> ROUTE_SELLER_PROCUREMENT
            UserRole.BUYER -> ROUTE_BUYER_SHOP
        }
        val allowedRoutes = tabs.map { it.route } + ROUTE_PROFIT_LEDGER
        if (currentRoute !in allowedRoutes) {
            navigateToTab(roleStart)
        }
    }

    val remainingFreeScans = MonetizationEngine.remainingFreeScans(
        plan = farmPrefs.subscriptionPlan,
        weeklyScanCount = farmPrefs.weeklyScanCount,
        weekStartEpochMs = farmPrefs.weekStartEpochMs
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useDesktopSidebar = maxWidth >= 720.dp
        val useNavigationRail = maxWidth >= 600.dp && !useDesktopSidebar

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_mushroom_logo_clean),
                                    contentDescription = strings.appTitle,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                )
                                Column {
                                    Text(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = strings.appSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            ProHeaderBadge(
                                currentPlan = farmPrefs.subscriptionPlan,
                                strings = strings,
                                onClick = viewModel::openProModal,
                                proExpiryDateMillis = farmPrefs.proExpiryDateMillis,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                            Box {
                                IconButton(
                                    onClick = { showProfileMenu = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_account_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = strings.authAccountBtnLabel,
                                        tint = if (authSession.isSignedInLocally || authSession.isCloudLinked) {
                                            LeafOptimal
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                                DropdownMenu(
                                    expanded = showProfileMenu,
                                    onDismissRequest = { showProfileMenu = false },
                                    modifier = Modifier.testTag("topbar_profile_menu")
                                ) {
                                    val profileHeader = authSession.activeAccount?.fullName
                                        ?: authSession.googleUserEmail
                                        ?: strings.authGuestBadgeLabel
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = profileHeader,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = strings.secBadgeTitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LeafOptimal
                                                )
                                            }
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.VerifiedUser,
                                                contentDescription = null,
                                                tint = LeafOptimal
                                            )
                                        },
                                        onClick = {
                                            showProfileMenu = false
                                            viewModel.openAuthModal()
                                        }
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(strings.authManageAccountMenu) },
                                        leadingIcon = {
                                            Icon(Icons.Default.AccountCircle, contentDescription = null)
                                        },
                                        onClick = {
                                            showProfileMenu = false
                                            viewModel.openAuthModal()
                                        },
                                        modifier = Modifier.testTag("topbar_menu_manage_account")
                                    )
                                    DropdownMenuItem(
                                        text = { Text(strings.authSignOutSwitchMenu) },
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                        },
                                        onClick = {
                                            showProfileMenu = false
                                            viewModel.switchOrSignOutAccount(credentialManager)
                                        },
                                        modifier = Modifier.testTag("topbar_menu_signout_switch")
                                    )
                                }
                            }
                            IconButton(
                                onClick = viewModel::readTopBarAlertAloud,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_read_aloud_button")
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                                    contentDescription = if (isSpeaking) strings.stopReadingBtn else strings.readAlertAloudBtn,
                                    tint = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { viewModel.openVideoConnect(null) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topbar_video_connect_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = strings.videoConnectBtn,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = { showOfflineGuides = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("offline_guides_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = strings.offlineGuidesBtn,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            LanguageToggleSwitch(
                                currentLanguage = language,
                                onSelectLanguage = viewModel::toggleLanguage,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                    )

                    // 3-in-1 Role Switcher Pill
                    RoleSwitcherBar(
                        activeRole = activeRole,
                        strings = strings,
                        onSelectRole = { nextRole ->
                            viewModel.selectRole(nextRole)
                            val dest = when (nextRole) {
                                UserRole.FARMER -> ROUTE_DASHBOARD
                                UserRole.SELLER -> ROUTE_SELLER_PROCUREMENT
                                UserRole.BUYER -> ROUTE_BUYER_SHOP
                            }
                            navigateToTab(dest)
                        }
                    )

                    // Offline Queue Indicator Banner
                    AnimatedVisibility(visible = !isOnline || queuedItems.isNotEmpty() || isSyncingQueue) {
                        Surface(
                            color = if (!isOnline) HarvestGoldContainer else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("offline_queue_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isSyncingQueue) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (!isOnline) Icons.Default.CloudOff else Icons.Default.CloudSync,
                                            contentDescription = null,
                                            tint = if (!isOnline) HarvestGold else LeafOptimal,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    val bannerText = when {
                                        isSyncingQueue -> strings.syncingQueueMsg
                                        !isOnline && queuedItems.isNotEmpty() ->
                                            "${strings.offlineBannerOffline} • ${queuedItems.size} ${strings.offlineQueuedCountSuffix}"
                                        !isOnline -> strings.offlineBannerOffline
                                        else -> "${queuedItems.size} ${strings.offlineQueuedCountSuffix}"
                                    }
                                    Text(
                                        text = bannerText,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isOnline && queuedItems.isNotEmpty() && !isSyncingQueue) {
                                    TextButton(
                                        onClick = viewModel::syncQueuedItems,
                                        modifier = Modifier.testTag("sync_queue_now_btn")
                                    ) {
                                        Text(strings.syncNowBtn)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useDesktopSidebar && !useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useDesktopSidebar) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .width(232.dp)
                            .fillMaxHeight()
                            .testTag("desktop_left_sidebar")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when (activeRole) {
                                    UserRole.FARMER -> strings.roleFarmer
                                    UserRole.SELLER -> strings.roleSeller
                                    UserRole.BUYER -> strings.roleBuyer
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                            tabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationDrawerItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag(tab.testTag)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            CloudSyncStatusPill(
                                sessionState = authSession,
                                isOnline = isOnline,
                                strings = strings,
                                onClick = viewModel::openAuthModal,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                onClick = viewModel::openProModal,
                                shape = MaterialTheme.shapes.medium,
                                color = HarvestGoldContainer,
                                border = BorderStroke(1.dp, HarvestGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sidebar_pro_promo_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = null,
                                        tint = HarvestGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.bundlePromoBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HarvestGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    VerticalDivider()
                } else if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            ShedDashboardScreen(
                                historyRecords = historyRecords,
                                ledgerBatches = ledgerBatches,
                                flushBatches = flushBatches,
                                milestones = milestones,
                                selectedSeason = selectedSeason,
                                farmLat = farmPrefs.farmLat,
                                farmLng = farmPrefs.farmLng,
                                farmLocationLabel = farmPrefs.farmLocationLabel,
                                distanceFromFarmMeters = distanceMeters,
                                simulateFarmEntry = farmPrefs.simulateFarmEntry,
                                weatherReport = weatherReport,
                                isWeatherLoading = isWeatherLoading,
                                strings = strings,
                                onSelectSeason = viewModel::selectSeason,
                                onOpenCheckRecord = { entity ->
                                    viewModel.openHistoryItemInHealthCard(entity) {
                                        navigateToTab(ROUTE_HEALTH_CARD)
                                    }
                                },
                                onGoToSubstrate = { navigateToTab(ROUTE_SUBSTRATE_PREP) },
                                onGoToCropScan = { navigateToTab(ROUTE_ROOM_CROP) },
                                onGoToLedger = { navigateToTab(ROUTE_PROFIT_LEDGER) },
                                onSaveFarmGps = viewModel::saveFarmGps,
                                onCheckBiosecurityEntry = viewModel::checkBiosecurityEntry,
                                onToggleSimulateEntry = viewModel::toggleSimulateFarmEntry,
                                onReadBiosecurityAloud = viewModel::readBiosecurityRulesAloud,
                                onRefreshWeather = viewModel::refreshWeatherShield,
                                onToggleMilestoneCompleted = viewModel::toggleMilestoneCompleted,
                                onDeleteMilestone = viewModel::deleteMilestone,
                                onAddCustomMilestone = viewModel::addCustomMilestone,
                                onCreateFlushBatch = viewModel::createFlushBatch,
                                onLogFlushHarvest = viewModel::logFlushHarvest,
                                onDeleteFlushBatch = viewModel::deleteFlushBatch,
                                onPermissionMessage = viewModel::postMessage,
                                authSession = authSession,
                                isOnline = isOnline,
                                onBackupNow = { viewModel.backupToCloudNow() },
                                onRestoreCloud = viewModel::restoreFromCloudNow,
                                onExportBackupJson = viewModel::exportBackupJsonToUri,
                                onImportBackupJson = viewModel::importBackupJsonFromUri
                            )
                        }

                        composable(ROUTE_SUBSTRATE_PREP) {
                            SubstratePrepScreen(
                                state = substrateForm,
                                soakEndEpochMs = farmPrefs.soakEndEpochMs,
                                strings = strings,
                                onBatchNameChange = viewModel::updateSubstrateBatchName,
                                onVarietyChange = viewModel::updateSubstrateVariety,
                                onSubstrateTypeChange = viewModel::updateSubstrateType,
                                onPasteurizationMethodChange = viewModel::updatePasteurizationMethod,
                                onMoistureTestChange = viewModel::updateMoistureTest,
                                onPasteurizationDayChange = viewModel::updatePasteurizationDay,
                                onEconomicsChange = viewModel::updateSubstrateEconomics,
                                onStartSoakTimer = viewModel::startSoakTimer,
                                onPauseSoakTimer = viewModel::pauseSoakTimer,
                                onResetSoakTimer = viewModel::resetSoakTimer,
                                onPhotoUriReady = viewModel::setSubstratePhotoFromUri,
                                onPermissionDenied = viewModel::postMessage,
                                onAnalyzeClick = {
                                    viewModel.analyzeSubstrate { navigateToTab(ROUTE_HEALTH_CARD) }
                                },
                                onOrderSupplyKit = {
                                    viewModel.selectRole(UserRole.BUYER)
                                    navigateToTab(ROUTE_BUYER_SHOP)
                                }
                            )
                        }

                        composable(ROUTE_ROOM_CROP) {
                            RoomCropCheckScreen(
                                state = cropForm,
                                currentPlan = farmPrefs.subscriptionPlan,
                                remainingFreeScans = remainingFreeScans,
                                strings = strings,
                                onOpenProModal = viewModel::openProModal,
                                onBatchNameChange = viewModel::updateCropBatchName,
                                onVarietyChange = viewModel::updateCropVariety,
                                onStageChange = viewModel::updateCropStage,
                                onTempChange = viewModel::updateTemperatureInput,
                                onHumidityChange = viewModel::updateHumidityInput,
                                onScanMeterUri = viewModel::scanThermoHygrometerUri,
                                onAirflowChange = viewModel::updateAirflow,
                                onToggleSymptom = viewModel::toggleSymptom,
                                onEconomicsChange = viewModel::updateCropEconomics,
                                onCropPhotoUriReady = viewModel::setCropPhotoFromUri,
                                onPermissionDenied = viewModel::postMessage,
                                onAnalyzeClick = {
                                    viewModel.analyzeCropAndRoom { navigateToTab(ROUTE_HEALTH_CARD) }
                                }
                            )
                        }

                        composable(ROUTE_HEALTH_CARD) {
                            HealthActionCardScreen(
                                diagnosisState = diagnosisState,
                                checkedIndices = checkedIndices,
                                isSpeaking = isSpeaking,
                                currentPlan = farmPrefs.subscriptionPlan,
                                language = language,
                                strings = strings,
                                onToggleSpeak = viewModel::toggleSpeakDiagnosis,
                                onToggleChecklistItem = viewModel::toggleChecklistItem,
                                onRetryCheck = { lastType ->
                                    if (lastType == CheckType.SUBSTRATE_PREP) {
                                        viewModel.analyzeSubstrate { navigateToTab(ROUTE_HEALTH_CARD) }
                                    } else {
                                        viewModel.analyzeCropAndRoom { navigateToTab(ROUTE_HEALTH_CARD) }
                                    }
                                },
                                onNavigateToSubstrate = { navigateToTab(ROUTE_SUBSTRATE_PREP) },
                                onNavigateToRoomCrop = { navigateToTab(ROUTE_ROOM_CROP) },
                                onListHarvestToMarket = { card, weightKg, pricePerKg, grade, district, pin, packType, state, isPhotoVerified, verifiedPhotoPath, isVideoVerified, verifiedVideoPath ->
                                    viewModel.listHarvestOnMarket(
                                        card = card,
                                        weightKg = weightKg,
                                        pricePerKg = pricePerKg,
                                        qualityGrade = grade,
                                        district = district,
                                        pinCode = pin,
                                        packType = packType,
                                        state = state,
                                        isPhotoVerified = isPhotoVerified,
                                        verifiedPhotoPath = verifiedPhotoPath,
                                        isVideoVerified = isVideoVerified,
                                        verifiedVideoPath = verifiedVideoPath,
                                        onNavigateToMarket = { navigateToTab(ROUTE_FARMER_MARKET) }
                                    )
                                },
                                onOpenProModal = viewModel::openProModal,
                                networkPartners = partnerEntries,
                                onSelectPartnerMessage = viewModel::postMessage
                            )
                        }

                        composable(ROUTE_FARMER_MARKET) {
                            FarmerMarketScreen(
                                listings = marketListings,
                                skus = retailSkus,
                                cartItems = cartItems,
                                currentPlan = farmPrefs.subscriptionPlan,
                                language = language,
                                strings = strings,
                                onDeleteListing = viewModel::deleteMarketListing,
                                onOpenProModal = viewModel::openProModal,
                                onAddToCart = viewModel::addToCart,
                                onUpdateCartQty = viewModel::updateCartItemQuantity,
                                onPlaceOrder = viewModel::placeBuyerOrder,
                                onMessage = viewModel::postMessage,
                                onStartFarmingWithAi = {
                                    navigateToTab(ROUTE_SUBSTRATE_PREP)
                                },
                                networkPartners = partnerEntries,
                                userPinCode = currentUserPin,
                                isHomeRetailBuyer = isHomeRetailBuyer
                            )
                        }

                        composable(ROUTE_NETWORK) {
                            val userPin = authSession.activeAccount?.pinCode
                                ?: IndianState.fromKey(farmPrefs.selectedStateKey).defaultPin
                            NetworkDirectoryScreen(
                                members = networkMembers,
                                userPinCode = userPin,
                                language = language,
                                strings = strings,
                                onToggleConnect = viewModel::toggleNetworkConnect,
                                onOpenVideoConnect = viewModel::openVideoConnect,
                                onFlagSuspicious = viewModel::flagNetworkMemberSuspicious,
                                onMessage = viewModel::postMessage
                            )
                        }

                        composable(ROUTE_KRISHI_NEWS) {
                            KrishiNewsScreen(
                                newsItems = krishiNews,
                                groundingSources = groundingSources,
                                isRefreshing = isRefreshingNews,
                                strings = strings,
                                userStateKey = farmPrefs.selectedStateKey,
                                onRefreshLiveNews = viewModel::refreshLiveKrishiNews,
                                onToggleBookmark = viewModel::toggleBookmarkNews
                            )
                        }

                        composable(ROUTE_PROFIT_LEDGER) {
                            BackHandler {
                                navigateToTab(ROUTE_DASHBOARD)
                            }
                            BatchHistoryScreen(
                                records = historyRecords,
                                ledgerBatches = ledgerBatches,
                                strings = strings,
                                onOpenRecord = { entity ->
                                    viewModel.openHistoryItemInHealthCard(entity) {
                                        navigateToTab(ROUTE_HEALTH_CARD)
                                    }
                                },
                                onDeleteRecord = viewModel::deleteHistoryItem,
                                onSaveLedgerBatch = viewModel::upsertLedgerBatch,
                                onDeleteLedgerBatch = viewModel::deleteLedgerBatch,
                                onMessage = viewModel::postMessage
                            )
                        }

                        // Seller Routes
                        composable(ROUTE_SELLER_PROCUREMENT) {
                            SellerProcurementScreen(
                                listings = marketListings,
                                currentPlan = farmPrefs.subscriptionPlan,
                                language = language,
                                strings = strings,
                                onAcceptBatch = viewModel::acceptFarmerBatch,
                                onOpenProModal = viewModel::openProModal,
                                networkPartners = partnerEntries,
                                userPinCode = currentUserPin,
                                onMessage = viewModel::postMessage
                            )
                        }

                        composable(ROUTE_SELLER_INVENTORY) {
                            SellerInventoryScreen(
                                skus = retailSkus,
                                language = language,
                                strings = strings,
                                onUpdateSkuInventory = viewModel::updateSkuInventory,
                                onAddRetailSku = viewModel::addRetailSku
                            )
                        }

                        composable(ROUTE_SELLER_DISPATCH) {
                            SellerDispatchScreen(
                                orders = marketOrders,
                                strings = strings,
                                onUpdateOrderStatus = viewModel::updateOrderStatus,
                                onVerifyDeliveryOtp = viewModel::verifyAndDeliverOrder,
                                onMessage = viewModel::postMessage
                            )
                        }

                        // Buyer Routes
                        composable(ROUTE_BUYER_SHOP) {
                            BuyerShopScreen(
                                skus = retailSkus,
                                cartItems = cartItems,
                                currentPlan = farmPrefs.subscriptionPlan,
                                language = language,
                                strings = strings,
                                onAddToCart = viewModel::addToCart,
                                onUpdateCartQty = viewModel::updateCartItemQuantity,
                                onPlaceOrder = viewModel::placeBuyerOrder,
                                onOpenProModal = viewModel::openProModal,
                                onStartFarmingWithAi = {
                                    viewModel.selectRole(UserRole.FARMER)
                                    navigateToTab(ROUTE_SUBSTRATE_PREP)
                                },
                                onMessage = viewModel::postMessage,
                                networkPartners = partnerEntries,
                                userPinCode = currentUserPin,
                                isHomeRetailBuyer = isHomeRetailBuyer
                            )
                        }

                        composable(ROUTE_BUYER_ORDERS) {
                            BuyerOrdersScreen(
                                orders = marketOrders,
                                strings = strings,
                                onMessage = viewModel::postMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
