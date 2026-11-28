package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Webhook
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.OrderRepository
import com.example.ui.auth.BiometricPreferences
import com.example.ui.auth.UserRole
import com.example.ui.components.BackendApiSheet
import com.example.ui.components.InvoiceDigitalDialog
import com.example.ui.components.OrderPayToastOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DatabaseMonitoringScreen
import com.example.ui.screens.InputOfflineScreen
import com.example.ui.screens.WebhookSimulatorScreen
import com.example.ui.screens.signOutFromOrderPay
import com.example.ui.theme.CoralError
import com.example.ui.theme.CoralSoft
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private data class NavDestination(
    val tab: OrderPayTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private fun destinationsForRole(role: UserRole): List<NavDestination> = when (role) {
    UserRole.ADMIN -> listOf(
        NavDestination(
            tab = OrderPayTab.INPUT_OFFLINE,
            label = "Input Order",
            selectedIcon = Icons.Filled.AddShoppingCart,
            unselectedIcon = Icons.Outlined.AddShoppingCart,
            testTag = "nav_tab_input_offline"
        ),
        NavDestination(
            tab = OrderPayTab.DATABASE,
            label = "Monitoring",
            selectedIcon = Icons.Filled.Inventory2,
            unselectedIcon = Icons.Outlined.Inventory2,
            testTag = "nav_tab_database"
        ),
        NavDestination(
            tab = OrderPayTab.WEBHOOK_SIM,
            label = "Webhook Sim",
            selectedIcon = Icons.Filled.Webhook,
            unselectedIcon = Icons.Outlined.Webhook,
            testTag = "nav_tab_webhook"
        )
    )
    UserRole.PANITIA -> listOf(
        NavDestination(
            tab = OrderPayTab.INPUT_OFFLINE,
            label = "Input Panitia",
            selectedIcon = Icons.Filled.AddShoppingCart,
            unselectedIcon = Icons.Outlined.AddShoppingCart,
            testTag = "nav_tab_input_offline"
        ),
        NavDestination(
            tab = OrderPayTab.DATABASE,
            label = "Monitoring",
            selectedIcon = Icons.Filled.Inventory2,
            unselectedIcon = Icons.Outlined.Inventory2,
            testTag = "nav_tab_database"
        )
    )
    UserRole.WALI_SANTRI -> listOf(
        NavDestination(
            tab = OrderPayTab.DATABASE,
            label = "Tagihan Santri",
            selectedIcon = Icons.Filled.Inventory2,
            unselectedIcon = Icons.Outlined.Inventory2,
            testTag = "nav_tab_database"
        ),
        NavDestination(
            tab = OrderPayTab.INPUT_OFFLINE,
            label = "Pesan Mandiri",
            selectedIcon = Icons.Filled.AddShoppingCart,
            unselectedIcon = Icons.Outlined.AddShoppingCart,
            testTag = "nav_tab_input_offline"
        )
    )
}

@Composable
fun OrderPayRoot() {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var selectedRole by remember { mutableStateOf(BiometricPreferences.getSelectedRole(context)) }
    var isBiometricUnlocked by remember {
        mutableStateOf(
            Firebase.auth.currentUser != null && !BiometricPreferences.isBiometricLockEnabled(context)
        )
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            currentUser = user
            if (user == null) {
                isBiometricUnlocked = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val signedInUser = currentUser
    if (signedInUser == null || !isBiometricUnlocked) {
        AuthScreen(
            signedInUser = signedInUser,
            selectedRole = selectedRole,
            onSelectRole = { role -> selectedRole = role },
            onAuthenticatedAndUnlocked = { role ->
                selectedRole = role
                currentUser = Firebase.auth.currentUser
                isBiometricUnlocked = Firebase.auth.currentUser != null
            },
            onSwitchAccount = {
                currentUser = null
                isBiometricUnlocked = false
            }
        )
    } else {
        val uid = signedInUser.uid
        key(uid, selectedRole) {
            OrderPayApp(
                currentUserId = uid,
                userDisplayName = signedInUser.displayName ?: signedInUser.email ?: selectedRole.label,
                userRole = selectedRole,
                onLockBiometric = { isBiometricUnlocked = false },
                onSignedOut = {
                    currentUser = null
                    isBiometricUnlocked = false
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderPayApp(
    currentUserId: String,
    userDisplayName: String,
    userRole: UserRole,
    onLockBiometric: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: OrderPayViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                OrderPayViewModel(
                    repository = OrderRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val destinations = remember(userRole) { destinationsForRole(userRole) }
    val defaultTab = remember(userRole) {
        if (userRole == UserRole.WALI_SANTRI) OrderPayTab.DATABASE else OrderPayTab.INPUT_OFFLINE
    }

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val ordersStreamState by viewModel.ordersStreamState.collectAsStateWithLifecycle()
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val filteredOrders by viewModel.filteredOrders.collectAsStateWithLifecycle()
    val stats by viewModel.summaryStats.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val sourceFilter by viewModel.sourceFilter.collectAsStateWithLifecycle()
    val selectedInvoiceOrder by viewModel.selectedInvoiceOrder.collectAsStateWithLifecycle()
    val showApiSheet by viewModel.showApiSheet.collectAsStateWithLifecycle()
    val toastBanner by viewModel.toastBanner.collectAsStateWithLifecycle()
    val webhookPrefill by viewModel.webhookPrefill.collectAsStateWithLifecycle()
    val latestWebhookLog by viewModel.latestWebhookLog.collectAsStateWithLifecycle()
    val webhookLogs by viewModel.webhookLogs.collectAsStateWithLifecycle()

    LaunchedEffect(userRole) {
        val allowedTabs = destinations.map { it.tab }
        if (activeTab !in allowedTabs) {
            viewModel.selectTab(defaultTab)
        } else if (userRole == UserRole.WALI_SANTRI) {
            viewModel.selectTab(OrderPayTab.DATABASE)
        }
    }

    BackHandler(enabled = activeTab != defaultTab) {
        viewModel.selectTab(defaultTab)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(userRole.accentColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = userRole.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.app_name),
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Surface(
                                            color = userRole.accentColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = userRole.badgeLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.5.sp
                                                ),
                                                color = userRole.accentColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(EmeraldBright)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudDone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = userDisplayName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            if (userRole == UserRole.ADMIN) {
                                FilledTonalButton(
                                    onClick = { viewModel.setApiSheetVisible(true) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("open_api_code_sheet_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Code,
                                        contentDescription = stringResource(R.string.cd_api_spec_button),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.action_api_code),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            IconButton(
                                onClick = onLockBiometric,
                                modifier = Modifier.testTag("lock_biometric_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Fingerprint,
                                    contentDescription = stringResource(R.string.cd_biometric_lock),
                                    tint = userRole.accentColor
                                )
                            }
                            IconButton(
                                onClick = {
                                    signOutFromOrderPay(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut
                                    )
                                },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = stringResource(R.string.cd_sign_out),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            destinations.forEach { dest ->
                                val selected = activeTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        NavTabIcon(
                                            destination = dest,
                                            selected = selected,
                                            pendingCount = stats.pendingCount
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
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
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            destinations.forEach { dest ->
                                val selected = activeTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        NavTabIcon(
                                            destination = dest,
                                            selected = selected,
                                            pendingCount = stats.pendingCount
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (ordersStreamState is StreamUiState.Error) {
                                val errorMsg = (ordersStreamState as StreamUiState.Error).message
                                Surface(
                                    color = CoralSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, CoralError.copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ErrorOutline,
                                            contentDescription = null,
                                            tint = CoralError,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Firestore: $errorMsg",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CoralError
                                        )
                                    }
                                }
                            }

                            Crossfade(
                                targetState = activeTab,
                                label = "orderpay_tab_transition",
                                modifier = Modifier.weight(1f)
                            ) { tab ->
                                when (tab) {
                                    OrderPayTab.INPUT_OFFLINE -> InputOfflineScreen(
                                        recentOrders = allOrders,
                                        userRole = userRole,
                                        onSubmitOrder = { request, onSaved ->
                                            viewModel.submitOrder(request) { onSaved() }
                                        },
                                        onOpenInvoice = viewModel::openInvoice
                                    )

                                    OrderPayTab.DATABASE -> DatabaseMonitoringScreen(
                                        orders = filteredOrders,
                                        stats = stats,
                                        searchQuery = searchQuery,
                                        statusFilter = statusFilter,
                                        sourceFilter = sourceFilter,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onStatusFilterChange = viewModel::selectStatusFilter,
                                        onSourceFilterChange = viewModel::selectSourceFilter,
                                        onOpenInvoice = viewModel::openInvoice,
                                        onTestWebhook = { order ->
                                            if (userRole == UserRole.ADMIN) {
                                                viewModel.jumpToWebhookForOrder(order)
                                            } else {
                                                viewModel.openInvoice(order)
                                            }
                                        }
                                    )

                                    OrderPayTab.WEBHOOK_SIM -> WebhookSimulatorScreen(
                                        allOrders = allOrders,
                                        prefill = webhookPrefill,
                                        latestLog = latestWebhookLog,
                                        webhookLogs = webhookLogs,
                                        onUpdatePrefill = viewModel::updateWebhookPrefill,
                                        onTriggerBankMutation = viewModel::triggerBankMutationWebhook,
                                        onTriggerPaymentGateway = viewModel::triggerPaymentGatewayWebhook,
                                        onClearLogs = viewModel::clearWebhookLogs
                                    )
                                }
                            }
                        }
                    }
                }
            }

            OrderPayToastOverlay(
                toast = toastBanner,
                onDismiss = viewModel::dismissToast,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
            )
        }
    }

    selectedInvoiceOrder?.let { invoiceOrder ->
        InvoiceDigitalDialog(
            order = invoiceOrder,
            onDismiss = viewModel::dismissInvoice,
            onTestInWebhook = { order ->
                if (userRole == UserRole.ADMIN) {
                    viewModel.jumpToWebhookForOrder(order)
                } else {
                    viewModel.showToast(
                        "Akses Khusus Admin",
                        "Simulator webhook hanya tersedia di mode Admin. Tekan ikon sidik jari di atas untuk berpindah peran.",
                        ToastTone.INFO
                    )
                }
            },
            onDeleteOrder = viewModel::deleteOrder,
            onShowToast = viewModel::showToast
        )
    }

    if (showApiSheet) {
        BackendApiSheet(
            onDismiss = { viewModel.setApiSheetVisible(false) },
            onShowToast = viewModel::showToast
        )
    }
}

@Composable
private fun NavTabIcon(
    destination: NavDestination,
    selected: Boolean,
    pendingCount: Int
) {
    val icon = if (selected) destination.selectedIcon else destination.unselectedIcon
    if (destination.tab == OrderPayTab.DATABASE && pendingCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(pendingCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = null)
        }
    } else {
        Icon(imageVector = icon, contentDescription = null)
    }
}
