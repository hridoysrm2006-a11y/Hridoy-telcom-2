package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalizedStrings
import com.example.core.notifications.PushNotificationStatusCard
import com.example.core.notifications.RequestPushPermissionEffect
import com.example.core.util.Formatters
import com.example.domain.model.AppNotification
import com.example.domain.model.CustomerProfile
import com.example.domain.model.FridayWinnerRecord
import com.example.domain.model.MemoRecord
import com.example.domain.model.MemoStatus
import com.example.domain.model.PaymentRequestRecord
import com.example.domain.model.PaymentRequestStatus
import com.example.domain.model.ShopSettings
import com.example.domain.model.SupportStatus
import com.example.domain.model.SupportTicketRecord
import com.example.domain.model.VerificationStatus
import com.example.ui.components.CustomerRankingBadge
import com.example.ui.components.HridoyTextField
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.VerificationStatusBadge
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.DeepGreenDark
import com.example.ui.theme.DueRed
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmGoldContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onLoggedOut: () -> Unit
) {
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val memos by viewModel.memos.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val paymentRequests by viewModel.paymentRequests.collectAsStateWithLifecycle()
    val supportTickets by viewModel.supportTickets.collectAsStateWithLifecycle()
    val fridayWinners by viewModel.fridayWinners.collectAsStateWithLifecycle()
    val adminNotifications by viewModel.adminNotifications.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val monthlyArchives by viewModel.monthlyArchives.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val strings = AppStrings.forLanguage(language)

    var showQrScanner by remember { mutableStateOf(false) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    RequestPushPermissionEffect()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BackHandler(enabled = uiState.selectedTab != AdminNavTab.HOME) {
        viewModel.selectTab(AdminNavTab.HOME)
    }

    val navItems = listOf(
        AdminNavItem(AdminNavTab.HOME, strings.adminNavHome, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
        AdminNavItem(AdminNavTab.CUSTOMERS, strings.adminNavCustomers, Icons.Rounded.Group, Icons.Outlined.Group),
        AdminNavItem(AdminNavTab.ADD_MEMO, strings.adminNavAddMemo, Icons.Rounded.NoteAdd, Icons.Outlined.NoteAdd),
        AdminNavItem(AdminNavTab.REPORTS, strings.adminNavReports, Icons.Rounded.Assessment, Icons.Outlined.Assessment),
        AdminNavItem(AdminNavTab.SETTINGS, strings.adminNavSettings, Icons.Rounded.Settings, Icons.Outlined.Settings)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = uiState.selectedTab == item.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DeepGreen,
                                    selectedTextColor = DeepGreen,
                                    indicatorColor = EmeraldContainer
                                ),
                                modifier = Modifier.testTag("admin_nav_${item.tab.name.lowercase()}")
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
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(modifier = Modifier.height(16.dp))
                        navItems.forEach { item ->
                            val selected = uiState.selectedTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkNavy)
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .imePadding(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (uiState.selectedTab) {
                            AdminNavTab.HOME -> AdminHomeTab(
                                customers = customers,
                                memos = memos,
                                paymentRequests = paymentRequests,
                                supportTickets = supportTickets,
                                fridayWinners = fridayWinners,
                                adminNotifications = adminNotifications,
                                settings = settings,
                                strings = strings,
                                language = language,
                                isRefreshing = uiState.isRefreshing,
                                onRefreshHome = viewModel::refreshHome,
                                onToggleLanguage = viewModel::setLanguage,
                                onUpdateStatus = viewModel::updateCustomerStatus,
                                onOpenCustomerDetail = { viewModel.selectCustomer(it) },
                                onViewAllCustomers = { viewModel.selectTab(AdminNavTab.CUSTOMERS) },
                                onOpenAddMemo = { viewModel.selectTab(AdminNavTab.ADD_MEMO) },
                                onOpenReports = { viewModel.selectTab(AdminNavTab.REPORTS) },
                                onOpenQrScanner = { showQrScanner = true },
                                onRunFridayDraw = viewModel::runFridayDraw,
                                onOpenNotifications = { showNotificationsSheet = true }
                            )
                            AdminNavTab.CUSTOMERS -> AdminCustomersTab(
                                customers = customers,
                                searchQuery = uiState.searchQuery,
                                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                                strings = strings,
                                onUpdateStatus = viewModel::updateCustomerStatus,
                                onSelectCustomer = { viewModel.selectCustomer(it) },
                                onOpenAddCustomer = { showAddCustomerDialog = true },
                                onOpenQrScanner = { showQrScanner = true }
                            )
                            AdminNavTab.ADD_MEMO -> AdminMemoGeneratorTab(
                                viewModel = viewModel,
                                customers = customers,
                                services = services,
                                memos = memos,
                                fridayWinners = fridayWinners,
                                settings = settings,
                                uiState = uiState
                            )
                            AdminNavTab.REPORTS -> AdminReportsAndOperationsTab(
                                viewModel = viewModel,
                                memos = memos,
                                payments = payments,
                                paymentRequests = paymentRequests,
                                supportTickets = supportTickets,
                                fridayWinners = fridayWinners,
                                auditLogs = auditLogs,
                                archives = monthlyArchives,
                                settings = settings,
                                selectedMonth = uiState.selectedMonth
                            )
                            AdminNavTab.SETTINGS -> AdminFullSettingsTab(
                                viewModel = viewModel,
                                strings = strings,
                                language = language,
                                services = services,
                                customers = customers,
                                settings = settings,
                                uiState = uiState,
                                onToggleLanguage = viewModel::setLanguage,
                                onOpenChangePassword = viewModel::openChangePasswordSheet,
                                onLogoutClick = viewModel::requestLogout
                            )
                        }
                    }
                }
            }
        }
    }

    val selectedCustomer = remember(uiState.selectedCustomerId, customers) {
        customers.firstOrNull { it.id == uiState.selectedCustomerId }
    }
    if (selectedCustomer != null) {
        AdminCustomerDetailModal(
            customer = selectedCustomer,
            customerMemos = memos.filter { it.customerId == selectedCustomer.id },
            customerPayments = payments.filter { it.customerId == selectedCustomer.id },
            settings = settings,
            strings = strings,
            viewModel = viewModel,
            onDismiss = { viewModel.selectCustomer(null) }
        )
    }

    if (showQrScanner) {
        AdminQrScannerDialog(
            onTokenScanned = { token ->
                showQrScanner = false
                viewModel.openCustomerByQrToken(token) {
                    viewModel.showStatus("No customer found for QR token.")
                }
            },
            onDismiss = { showQrScanner = false }
        )
    }

    if (showAddCustomerDialog) {
        AdminAddCustomerDialog(
            onCreate = { fullName, mobile, pass, addr, comp, email, autoVerify ->
                viewModel.adminCreateCustomer(fullName, mobile, pass, addr, comp, email, autoVerify) {
                    showAddCustomerDialog = false
                }
            },
            onDismiss = { showAddCustomerDialog = false }
        )
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Admin Notifications (${adminNotifications.size})", style = MaterialTheme.typography.titleLarge)
                    if (adminNotifications.any { !it.isRead }) {
                        TextButton(onClick = { viewModel.markAllAdminNotificationsRead() }) {
                            Text("Mark all read", color = DeepGreen)
                        }
                    }
                }
                PushNotificationStatusCard(isAdmin = true)
                if (adminNotifications.isEmpty()) {
                    Text("No alerts yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    adminNotifications.forEach { n ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (n.isRead) MaterialTheme.colorScheme.surface else EmeraldContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(n.body, style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatDhakaDateTime(n.createdAtMillis), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showChangePasswordSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeChangePasswordSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.adminChangePassword,
                    style = MaterialTheme.typography.titleLarge
                )
                HridoyTextField(
                    value = uiState.newPassword,
                    onValueChange = viewModel::onNewPasswordChanged,
                    label = strings.newPasswordLabel,
                    placeholder = strings.passwordHint,
                    leadingIcon = Icons.Rounded.Lock,
                    testTag = "admin_sheet_new_password",
                    errorText = when (uiState.passwordError) {
                        AdminPasswordError.TOO_SHORT -> strings.errorPasswordTooShort
                        AdminPasswordError.SAME_AS_INITIAL -> strings.errorPasswordSameAsInitial
                        else -> null
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next)
                )
                HridoyTextField(
                    value = uiState.confirmPassword,
                    onValueChange = viewModel::onConfirmPasswordChanged,
                    label = strings.confirmNewPasswordLabel,
                    placeholder = strings.passwordHint,
                    leadingIcon = Icons.Rounded.Lock,
                    testTag = "admin_sheet_confirm_password",
                    errorText = when (uiState.passwordError) {
                        AdminPasswordError.MISMATCH -> strings.errorPasswordMismatch
                        else -> null
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = viewModel::closeChangePasswordSheet,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = { viewModel.submitAdminPasswordChange {} },
                        enabled = !uiState.isChangingPassword,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                        modifier = Modifier.weight(1.3f).height(48.dp)
                    ) {
                        Text(strings.updatePasswordButton)
                    }
                }
            }
        }
    }

    if (uiState.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = viewModel::cancelLogout,
            title = { Text(strings.logoutConfirmTitle) },
            text = { Text(strings.logoutConfirmMessage) },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmLogout(onLoggedOut) },
                    colors = ButtonDefaults.buttonColors(containerColor = DueRed)
                ) {
                    Text(strings.confirmLogout)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelLogout) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminHomeTab(
    customers: List<CustomerProfile>,
    memos: List<MemoRecord>,
    paymentRequests: List<PaymentRequestRecord>,
    supportTickets: List<SupportTicketRecord>,
    fridayWinners: List<FridayWinnerRecord>,
    adminNotifications: List<AppNotification>,
    settings: ShopSettings,
    strings: LocalizedStrings,
    language: AppLanguage,
    isRefreshing: Boolean,
    onRefreshHome: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onUpdateStatus: (String, VerificationStatus) -> Unit,
    onOpenCustomerDetail: (String) -> Unit,
    onViewAllCustomers: () -> Unit,
    onOpenAddMemo: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onRunFridayDraw: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val currentMonth = Formatters.currentDhakaYearMonth()
    val prevMonth = Formatters.previousYearMonth(currentMonth)
    val todayKey = Formatters.currentDhakaDateKey()

    val validMemos = memos.filter { it.status != MemoStatus.CANCELLED }
    val monthMemos = validMemos.filter { it.yearMonth == currentMonth }
    val todayMemos = validMemos.filter { Formatters.currentDhakaDateKey(it.createdAtMillis) == todayKey }

    val totalCount = customers.size
    val verifiedCount = customers.count { it.verificationStatus == VerificationStatus.VERIFIED }
    val pendingCount = customers.count {
        it.verificationStatus == VerificationStatus.PENDING_VERIFICATION ||
            it.verificationStatus == VerificationStatus.CORRECTION_REQUIRED
    }
    val paidMemoCount = validMemos.count { it.status == MemoStatus.PAID }
    val openDueMemoCount = validMemos.count { it.status == MemoStatus.PARTIAL_PAID || it.status == MemoStatus.UNPAID }
    val totalDue = validMemos.sumOf { it.dueAmount }
    val monthlyWork = monthMemos.sumOf { it.grandTotal }
    val monthlyCollection = monthMemos.sumOf { it.paidAmount }
    val todayWork = todayMemos.sumOf { it.grandTotal }
    val priorDue = validMemos.filter { it.yearMonth <= prevMonth }.sumOf { it.dueAmount }

    val unreadAlerts = adminNotifications.count { !it.isRead }
    val pendingRequestsCount = paymentRequests.count { it.status == PaymentRequestStatus.PENDING }
    val openSupportCount = supportTickets.count { it.status != SupportStatus.RESOLVED }
    val todayWinner = fridayWinners.firstOrNull { it.fridayDateKey == todayKey }
    val highDueCustomers = customers.filter { it.totalDue >= settings.highDueThreshold }
    val pullRefreshState = rememberPullToRefreshState()

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefreshHome,
        state = pullRefreshState,
        contentAlignment = Alignment.TopCenter,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                containerColor = PureWhite,
                color = DeepGreen,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_home_pull_refresh")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(DarkNavy, DeepGreenDark, DeepGreen)))
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = EmeraldContainer.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = strings.adminBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = settings.shopName,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${Formatters.formatDhakaDate(System.currentTimeMillis())} • ${strings.dhakaTimezoneBadge}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.78f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onOpenQrScanner, modifier = Modifier.testTag("admin_home_qr_button")) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = "Scan Customer QR", tint = PureWhite)
                        }
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("admin_notifications_button")) {
                            BadgedBox(
                                badge = {
                                    if (unreadAlerts > 0) {
                                        Badge { Text("$unreadAlerts") }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Admin Alerts", tint = PureWhite)
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        LanguageToggleChip(
                            currentLanguage = language,
                            onToggleLanguage = onToggleLanguage,
                            onDarkSurface = true
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminHeroStat(strings.adminOutstandingDue, Formatters.formatTaka(totalDue), Modifier.weight(1f))
                    AdminHeroStat(strings.adminMonthlyWork, Formatters.formatTaka(monthlyWork), Modifier.weight(1f))
                    AdminHeroStat(strings.adminMonthlyCollection, Formatters.formatTaka(monthlyCollection), Modifier.weight(1f))
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiTile(strings.adminTotalCustomers, "$totalCount", DeepGreen, Modifier.weight(1f))
                AdminKpiTile(strings.adminVerifiedCustomers, "$verifiedCount", EmeraldGreenDark, Modifier.weight(1f))
                AdminKpiTile(strings.adminIncompleteProfiles, "$pendingCount", Color(0xFFD97706), Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiTile(strings.adminTotalMemos, "${validMemos.size}", DeepGreen, Modifier.weight(1f))
                AdminKpiTile("Paid Memos", "$paidMemoCount", EmeraldGreenDark, Modifier.weight(1f))
                AdminKpiTile("Due Memos", "$openDueMemoCount", DueRed, Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AdminKpiTile("Today Work", Formatters.formatTaka(todayWork), DeepGreen, Modifier.weight(1f))
                AdminKpiTile("Prior Month Due", Formatters.formatTaka(priorDue), DueRed, Modifier.weight(1f))
            }

            // Quick Action Bar
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onOpenAddMemo, colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)) {
                    Icon(Icons.Rounded.NoteAdd, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Memo")
                }
                OutlinedButton(onClick = onOpenQrScanner) {
                    Icon(Icons.Rounded.QrCodeScanner, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Scan QR Card")
                }
                OutlinedButton(onClick = onRunFridayDraw) {
                    Icon(Icons.Rounded.Casino, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (todayWinner != null) "Friday Winner: ${todayWinner.customerCode}" else "Friday Lucky Draw")
                }
                if (pendingRequestsCount > 0 || openSupportCount > 0) {
                    OutlinedButton(onClick = onOpenReports) {
                        Text("Queues (${pendingRequestsCount + openSupportCount})")
                    }
                }
            }

            if (todayWinner != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarmGoldContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Friday Lucky Customer ($todayKey)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${todayWinner.customerName} (${todayWinner.customerCode}) — 50% off first work up to ৳100",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (highDueCustomers.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, DueRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("High Due Customers (${highDueCustomers.size})", style = MaterialTheme.typography.titleSmall, color = DueRed)
                        highDueCustomers.take(3).forEach { hc ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onOpenCustomerDetail(hc.id) },
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${hc.fullName} (${hc.customerCode})", style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatTaka(hc.totalDue), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = DueRed)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.adminNewRegistrations, style = MaterialTheme.typography.titleMedium)
                if (customers.isNotEmpty()) {
                    TextButton(onClick = onViewAllCustomers) {
                        Text(strings.adminNavCustomers, color = DeepGreen)
                    }
                }
            }

            if (customers.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.adminNoCustomersYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                customers.take(5).forEach { customer ->
                    AdminCustomerCard(
                        customer = customer,
                        strings = strings,
                        onOpenDetail = { onOpenCustomerDetail(customer.id) },
                        onUpdateStatus = onUpdateStatus
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
        }
    }
}

@Composable
private fun AdminCustomersTab(
    customers: List<CustomerProfile>,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    strings: LocalizedStrings,
    onUpdateStatus: (String, VerificationStatus) -> Unit,
    onSelectCustomer: (String) -> Unit,
    onOpenAddCustomer: () -> Unit,
    onOpenQrScanner: () -> Unit
) {
    val filtered = customers.filter { c ->
        val q = searchQuery.trim().lowercase()
        q.isEmpty() || c.fullName.lowercase().contains(q) ||
            c.mobileNumber.contains(q) || c.customerCode.lowercase().contains(q)
    }

    Column(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = strings.adminNavCustomers, style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onOpenQrScanner) {
                    Icon(Icons.Rounded.QrCodeScanner, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Scan QR")
                }
                Button(
                    onClick = onOpenAddCustomer,
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)
                ) {
                    Icon(Icons.Rounded.PersonAdd, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        HridoyTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            label = strings.adminNavCustomers,
            placeholder = strings.adminSearchCustomersHint,
            leadingIcon = Icons.Rounded.Search,
            testTag = "admin_search_customers_input"
        )
        if (filtered.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.adminNoCustomersYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(24.dp)
                )
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filtered, key = { it.id }) { customer ->
                    AdminCustomerCard(
                        customer = customer,
                        strings = strings,
                        onOpenDetail = { onSelectCustomer(customer.id) },
                        onUpdateStatus = onUpdateStatus
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminCustomerCard(
    customer: CustomerProfile,
    strings: LocalizedStrings,
    onOpenDetail: () -> Unit,
    onUpdateStatus: (String, VerificationStatus) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenDetail() }
            .testTag("admin_customer_card_${customer.customerCode}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = customer.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${customer.customerCode} • ${customer.mobileNumber}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                VerificationStatusBadge(status = customer.verificationStatus, strings = strings)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CustomerRankingBadge(ranking = customer.ranking, strings = strings)
                Text(
                    text = "Due: ${Formatters.formatTaka(customer.totalDue)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = if (customer.totalDue > 0) DueRed else EmeraldGreenDark
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (customer.verificationStatus != VerificationStatus.VERIFIED) {
                    Button(
                        onClick = { onUpdateStatus(customer.id, VerificationStatus.VERIFIED) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminVerifyButton, maxLines = 1)
                    }
                }
                if (customer.verificationStatus == VerificationStatus.PENDING_VERIFICATION) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(customer.id, VerificationStatus.CORRECTION_REQUIRED) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ErrorOutline, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminCorrectionButton, maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val next = if (customer.verificationStatus == VerificationStatus.BLOCKED) {
                            VerificationStatus.VERIFIED
                        } else {
                            VerificationStatus.BLOCKED
                        }
                        onUpdateStatus(customer.id, next)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (customer.verificationStatus == VerificationStatus.BLOCKED) DeepGreen else DueRed
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Block, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (customer.verificationStatus == VerificationStatus.BLOCKED) strings.adminUnblockButton else strings.adminBlockButton,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminAddCustomerDialog(
    onCreate: (String, String, String, String, String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var mobile by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var company by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var autoVerify by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Customer Account") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, singleLine = true)
                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = it },
                    label = { Text("Mobile (01XXXXXXXXX) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Initial Password (6+ chars) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true
                )
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address *") }, singleLine = true)
                OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company (Optional)") }, singleLine = true)
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (Optional)") }, singleLine = true)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = autoVerify, onCheckedChange = { autoVerify = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Verify immediately", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (fullName.isNotBlank() && Formatters.isValidBangladeshMobile(mobile) && password.length >= 6 && address.isNotBlank()) {
                        onCreate(fullName, mobile, password, address, company, email, autoVerify)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AdminHeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite.copy(alpha = 0.12f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = PureWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AdminKpiTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = accent,
                maxLines = 1
            )
        }
    }
}

private data class AdminNavItem(
    val tab: AdminNavTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)
