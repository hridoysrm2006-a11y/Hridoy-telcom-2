package com.example.ui.screens.dashboard

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Loyalty
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.export.PdfReportGenerator
import com.example.core.export.ShareHelper
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalizedStrings
import com.example.core.notifications.RequestPushPermissionEffect
import com.example.core.qr.QrHelper
import com.example.core.util.Formatters
import com.example.domain.model.CustomerProfile
import com.example.domain.model.FridayWinnerRecord
import com.example.domain.model.ShopSettings
import com.example.domain.model.VerificationStatus
import com.example.ui.components.CustomerRankingBadge
import com.example.ui.components.HridoyTextField
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.VerificationStatusBadge
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.DeepGreenContainer
import com.example.ui.theme.DeepGreenDark
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnDeepGreenContainer
import com.example.ui.theme.OnDueRedContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnWarmGoldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmGoldContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDashboardScreen(
    viewModel: CustomerDashboardViewModel,
    onLoggedOut: () -> Unit
) {
    val context = LocalContext.current
    val customer by viewModel.customer.collectAsStateWithLifecycle()
    val memos by viewModel.memos.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val paymentRequests by viewModel.paymentRequests.collectAsStateWithLifecycle()
    val tickets by viewModel.tickets.collectAsStateWithLifecycle()
    val loyaltyTransactions by viewModel.loyaltyTransactions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val fridayWinners by viewModel.fridayWinners.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val strings = AppStrings.forLanguage(language)

    RequestPushPermissionEffect()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    BackHandler(enabled = uiState.selectedTab != CustomerNavTab.HOME) {
        viewModel.selectTab(CustomerNavTab.HOME)
    }

    val activeCustomer = customer
    if (activeCustomer == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = DeepGreen)
        }
        return
    }

    val unreadCount = notifications.count { !it.isRead }
    val todayKey = Formatters.currentDhakaDateKey()
    val todayWinner = fridayWinners.firstOrNull {
        it.fridayDateKey == todayKey && it.customerId == activeCustomer.id && !it.discountRedeemed
    }

    val navItems = listOf(
        NavTabItem(CustomerNavTab.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
        NavTabItem(CustomerNavTab.MY_MEMOS, strings.navMyMemos, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
        NavTabItem(CustomerNavTab.NOTIFICATIONS, strings.navNotifications, Icons.Rounded.Notifications, Icons.Outlined.Notifications),
        NavTabItem(CustomerNavTab.SUPPORT, strings.navSupport, Icons.Rounded.SupportAgent, Icons.Outlined.SupportAgent),
        NavTabItem(CustomerNavTab.PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail) {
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
                                    if (item.tab == CustomerNavTab.NOTIFICATIONS && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    }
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
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_tab_${item.tab.name.lowercase()}")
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
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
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
                                label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DeepGreen,
                                    selectedTextColor = DeepGreen,
                                    indicatorColor = EmeraldContainer
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (uiState.selectedTab) {
                        CustomerNavTab.HOME -> CustomerHomeTab(
                            customer = activeCustomer,
                            todayWinner = todayWinner,
                            settings = settings,
                            strings = strings,
                            currentLanguage = language,
                            isRefreshing = uiState.isRefreshing,
                            onRefreshHome = viewModel::refreshHome,
                            onToggleLanguage = viewModel::setLanguage,
                            onOpenMonthlySummary = viewModel::openMonthlySummary,
                            onOpenDigitalCard = viewModel::openDigitalCard,
                            onOpenLoyaltyHistory = viewModel::openLoyaltyHistory,
                            onOpenMemos = { viewModel.selectTab(CustomerNavTab.MY_MEMOS) },
                            onNavigateToProfile = { viewModel.selectTab(CustomerNavTab.PROFILE) },
                            onSyncCloudNow = viewModel::syncCloudNow
                        )
                        CustomerNavTab.MY_MEMOS -> CustomerMemosTab(
                            customer = activeCustomer,
                            memos = memos,
                            payments = payments,
                            paymentRequests = paymentRequests,
                            settings = settings,
                            uiState = uiState,
                            strings = strings,
                            viewModel = viewModel,
                            onGoToProfile = { viewModel.selectTab(CustomerNavTab.PROFILE) }
                        )
                        CustomerNavTab.NOTIFICATIONS -> CustomerNotificationsTab(
                            customer = activeCustomer,
                            notifications = notifications,
                            strings = strings,
                            viewModel = viewModel
                        )
                        CustomerNavTab.SUPPORT -> CustomerSupportTab(
                            customer = activeCustomer,
                            tickets = tickets,
                            strings = strings,
                            viewModel = viewModel,
                            onGoToProfile = { viewModel.selectTab(CustomerNavTab.PROFILE) }
                        )
                        CustomerNavTab.PROFILE -> CustomerProfileTab(
                            customer = activeCustomer,
                            strings = strings,
                            currentLanguage = language,
                            profileSavedBanner = uiState.profileSavedBanner,
                            onToggleLanguage = viewModel::setLanguage,
                            onOpenEditProfile = { viewModel.openEditProfile(activeCustomer) },
                            onOpenDigitalCard = viewModel::openDigitalCard,
                            onOpenLoyaltyHistory = viewModel::openLoyaltyHistory,
                            onUpdatePhoto = { uri -> viewModel.updateProfilePhoto(activeCustomer, uri) },
                            onLogoutClick = viewModel::requestLogout
                        )
                    }
                }
            }
        }
    }

    // Monthly Work Summary Bottom Sheet (Strictly NO Paid/Due/Cash information)
    if (uiState.showMonthlySummarySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeMonthlySummary,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = strings.monthlyWorkSummaryTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = Formatters.formatDhakaMonthYear(),
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldGreenDark
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepGreenContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = OnDeepGreenContainer, modifier = Modifier.size(18.dp))
                        Text(strings.monthlySummaryPolicyNote, style = MaterialTheme.typography.bodySmall, color = OnDeepGreenContainer)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                if (activeCustomer.currentMonthServices.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(strings.noServicesThisMonth, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                } else {
                    activeCustomer.currentMonthServices.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${item.serviceName} × ${item.quantity}", style = MaterialTheme.typography.bodyMedium)
                            Text(Formatters.formatTaka(item.totalAmount), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.SemiBold, color = DeepGreen)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = DeepGreen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.totalWorkAmount, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                        Text(
                            text = Formatters.formatTaka(activeCustomer.currentMonthWorkAmount),
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = PureWhite
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        val file = PdfReportGenerator.generateMonthlyWorkSummaryPdf(
                            context = context,
                            customer = activeCustomer,
                            yearMonth = Formatters.currentDhakaYearMonth(),
                            services = activeCustomer.currentMonthServices,
                            totalWorkAmount = activeCustomer.currentMonthWorkAmount,
                            settings = settings
                        )
                        ShareHelper.shareFile(context, file, "application/pdf", "Monthly Work Summary PDF")
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download Work Summary PDF")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = viewModel::closeMonthlySummary,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.close)
                }
            }
        }
    }

    // Loyalty Points Ledger Modal
    if (uiState.showLoyaltyHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = viewModel::closeLoyaltyHistory,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${strings.loyaltyPoints}: ${activeCustomer.loyaltyPoints} pts", style = MaterialTheme.typography.titleLarge)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Earn 10 pts per ৳1,000 service work.", style = MaterialTheme.typography.bodySmall, color = OnEmeraldContainer)
                        Text(
                            text = if (settings.redemptionEnabled) {
                                "Redeem ${settings.loyaltyPointsPerRedemption} pts = ${Formatters.formatTaka(settings.loyaltyDiscountValue)} discount (Min ${settings.minRedemptionPoints} / Max ${settings.maxRedemptionPoints} pts)."
                            } else {
                                "Points redemption is currently paused by shop Admin."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = OnEmeraldContainer
                        )
                    }
                }
                if (loyaltyTransactions.isEmpty()) {
                    Text("No loyalty transactions yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    loyaltyTransactions.forEach { tx ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(tx.note, style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatDhakaDateTime(tx.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = if (tx.pointsDelta >= 0) "+${tx.pointsDelta} pts" else "${tx.pointsDelta} pts",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (tx.pointsDelta >= 0) EmeraldGreenDark else DueRed
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    // Digital Customer Card Modal (Real scannable ZXing QR Bitmap)
    if (uiState.showDigitalCardSheet) {
        val qrBitmap = remember(activeCustomer.qrToken) { QrHelper.generateQrBitmap(activeCustomer.qrToken, 512) }
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeDigitalCard,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(strings.digitalCustomerCard, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = DeepGreen,
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_brand_banner),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize().alpha(0.22f)
                        )
                        Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(settings.shopName, style = MaterialTheme.typography.titleMedium, color = PureWhite, fontWeight = FontWeight.Bold)
                                Text(activeCustomer.customerCode, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = EmeraldContainer)
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PureWhite,
                                    modifier = Modifier.size(104.dp)
                                ) {
                                    if (qrBitmap != null) {
                                        Image(
                                            bitmap = qrBitmap.asImageBitmap(),
                                            contentDescription = "Customer QR Card",
                                            modifier = Modifier.fillMaxSize().padding(6.dp)
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(activeCustomer.fullName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text(activeCustomer.mobileNumber, fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, color = PureWhite.copy(alpha = 0.85f))
                                    Text("${strings.registeredOn}: ${Formatters.formatDhakaDate(activeCustomer.createdAtMillis)}", style = MaterialTheme.typography.bodySmall, color = PureWhite.copy(alpha = 0.78f))
                                    Text("${strings.lifetimeWork}: ${Formatters.formatTaka(activeCustomer.lifetimeWorkAmount)}", style = MaterialTheme.typography.labelMedium, color = EmeraldContainer)
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CustomerRankingBadge(ranking = activeCustomer.ranking, strings = strings)
                                Text(strings.qrSecurityNote, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.72f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                OutlinedButton(
                    onClick = viewModel::closeDigitalCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.close)
                }
            }
        }
    }

    // Edit Profile Modal Sheet
    if (uiState.showEditProfileSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::closeEditProfile,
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
                Text(strings.editProfileDetails, style = MaterialTheme.typography.titleLarge)
                HridoyTextField(uiState.editFullName, viewModel::onEditFullNameChanged, strings.fullNameLabel, strings.fullNameHint, Icons.Rounded.Person, "edit_profile_name")
                HridoyTextField(uiState.editAddress, viewModel::onEditAddressChanged, strings.addressLabel, strings.addressHint, Icons.Rounded.LocationOn, "edit_profile_address")
                HridoyTextField(uiState.editCompanyName, viewModel::onEditCompanyChanged, strings.companyNameLabel, strings.companyNameHint, Icons.Rounded.Badge, "edit_profile_company")
                HridoyTextField(uiState.editEmail, viewModel::onEditEmailChanged, strings.emailLabel, strings.emailHint, Icons.Rounded.Email, "edit_profile_email")
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = viewModel::closeEditProfile, shape = RoundedCornerShape(14.dp), modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = { viewModel.saveProfileUpdates(activeCustomer.id) },
                        enabled = !uiState.isSavingProfile,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("save_profile_button")
                    ) {
                        Text(strings.saveChanges)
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
                Button(onClick = { viewModel.confirmLogout(onLoggedOut) }, colors = ButtonDefaults.buttonColors(containerColor = DueRed)) {
                    Text(strings.confirmLogout)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelLogout) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CustomerHomeTab(
    customer: CustomerProfile,
    todayWinner: FridayWinnerRecord?,
    settings: ShopSettings,
    strings: LocalizedStrings,
    currentLanguage: AppLanguage,
    isRefreshing: Boolean,
    onRefreshHome: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onOpenMonthlySummary: () -> Unit,
    onOpenDigitalCard: () -> Unit,
    onOpenLoyaltyHistory: () -> Unit,
    onOpenMemos: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onSyncCloudNow: () -> Unit
) {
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
            .testTag("customer_home_pull_refresh")
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                CustomerAvatar(customer.fullName, customer.photoUri, 48)
                Column {
                    Text(
                        text = "${strings.greetingPrefix} ${customer.fullName.substringBefore(" ")}",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(customer.customerCode, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = EmeraldGreenDark)
                        Surface(
                            shape = CircleShape,
                            color = EmeraldContainer.copy(alpha = 0.7f),
                            modifier = Modifier.clip(CircleShape).clickable { onSyncCloudNow() }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Rounded.CloudDone, null, tint = OnEmeraldContainer, modifier = Modifier.size(12.dp))
                                Text(strings.cloudSyncReady, style = MaterialTheme.typography.labelSmall, color = OnEmeraldContainer)
                            }
                        }
                    }
                }
            }
            LanguageToggleChip(currentLanguage = currentLanguage, onToggleLanguage = onToggleLanguage, onDarkSurface = false)
        }

        if (todayWinner != null && settings.fridayPromoEnabled) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmGoldContainer,
                border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Casino, null, tint = OnWarmGoldContainer, modifier = Modifier.size(28.dp))
                    Column {
                        Text("Friday Lucky Customer Winner!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = OnWarmGoldContainer)
                        Text("You won 50% off your first work today (up to ৳100) at ${settings.shopName}!", style = MaterialTheme.typography.bodySmall, color = OnWarmGoldContainer)
                    }
                }
            }
        }

        if (customer.verificationStatus != VerificationStatus.VERIFIED) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WarmGoldContainer,
                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth().clickable { onNavigateToProfile() }.testTag("verification_status_banner")
            ) {
                Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.HourglassTop, null, tint = OnWarmGoldContainer, modifier = Modifier.size(22.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.pendingVerificationBannerTitle, style = MaterialTheme.typography.titleSmall, color = OnWarmGoldContainer)
                            VerificationStatusBadge(customer.verificationStatus, strings)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(strings.pendingVerificationBannerBody, style = MaterialTheme.typography.bodySmall, color = OnWarmGoldContainer.copy(alpha = 0.9f))
                    }
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                VerificationStatusBadge(customer.verificationStatus, strings)
                CustomerRankingBadge(customer.ranking, strings)
            }
        }

        // Hero Financial Summary Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth().testTag("hero_financial_card")
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().background(Brush.linearGradient(colors = listOf(DeepGreenDark, DeepGreen, Color(0xFF0E6850))))
            ) {
                Image(painter = painterResource(id = R.drawable.img_brand_banner), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize().alpha(0.24f))
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = EmeraldContainer, modifier = Modifier.size(18.dp))
                            Text(strings.totalWorkAmount, style = MaterialTheme.typography.labelLarge, color = PureWhite.copy(alpha = 0.85f))
                        }
                        Surface(
                            shape = CircleShape,
                            color = PureWhite.copy(alpha = 0.14f),
                            modifier = Modifier.clip(CircleShape).clickable { onOpenDigitalCard() }.testTag("open_qr_card_button")
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.QrCode2, strings.viewQrCard, tint = PureWhite, modifier = Modifier.size(15.dp))
                                Text(strings.viewQrCard, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(Formatters.formatTaka(customer.totalWorkAmount), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 32.sp, color = PureWhite)
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Surface(shape = RoundedCornerShape(14.dp), color = PureWhite.copy(alpha = 0.14f), modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(strings.totalPaid, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.78f))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(Formatters.formatTaka(customer.totalPaid), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EmeraldContainer)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (customer.totalDue > 0) DueRedContainer.copy(alpha = 0.92f) else PureWhite.copy(alpha = 0.14f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(strings.totalDue, style = MaterialTheme.typography.labelSmall, color = if (customer.totalDue > 0) OnDueRedContainer else PureWhite.copy(alpha = 0.78f))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(Formatters.formatTaka(customer.totalDue), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (customer.totalDue > 0) DueRed else PureWhite)
                            }
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier.weight(1f).clickable { onOpenLoyaltyHistory() }.testTag("loyalty_card_button")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Loyalty, null, tint = EmeraldGreenDark, modifier = Modifier.size(18.dp))
                        Text(strings.loyaltyPoints, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${customer.loyaltyPoints} pts", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = DeepGreen)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${strings.loyaltyRateNote} • Tap history", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                        Text(strings.customerRanking, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    CustomerRankingBadge(customer.ranking, strings)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("${strings.lifetimeWork}: ${Formatters.formatTaka(customer.lifetimeWorkAmount)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Current Month Summary Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(strings.currentMonthSummary, style = MaterialTheme.typography.titleMedium)
                        Text(Formatters.formatDhakaMonthYear(), style = MaterialTheme.typography.bodySmall, color = EmeraldGreenDark)
                    }
                    TextButton(onClick = onOpenMonthlySummary, modifier = Modifier.testTag("view_monthly_summary_button")) {
                        Text(strings.viewMonthlySummary, color = DeepGreen, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(strings.workAmountThisMonth, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(Formatters.formatTaka(customer.currentMonthWorkAmount), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = DarkNavy)
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(strings.servicesCountLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${customer.currentMonthServiceCount}", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = DarkNavy)
                        }
                    }
                }
            }
        }

        // Latest Memo Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth().clickable { if (customer.latestMemo != null) onOpenMemos() }
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(strings.latestMemo, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(12.dp))

                val memo = customer.latestMemo
                if (memo == null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_memos),
                            contentDescription = strings.noMemosYetTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(82.dp).clip(RoundedCornerShape(14.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.noMemosYetTitle, style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(strings.noMemosYetSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("#${memo.memoNumber} (${memo.status.replace("_", " ")})", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = DeepGreen)
                            Text(Formatters.formatDhakaDate(memo.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(Formatters.formatTaka(memo.grandTotal), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = DarkNavy)
                            if (memo.dueAmount > 0) {
                                Text("Due: ${Formatters.formatTaka(memo.dueAmount)}", fontFamily = JetBrainsMonoFamily, fontSize = 12.sp, color = DueRed)
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun CustomerProfileTab(
    customer: CustomerProfile,
    strings: LocalizedStrings,
    currentLanguage: AppLanguage,
    profileSavedBanner: Boolean,
    onToggleLanguage: (AppLanguage) -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenDigitalCard: () -> Unit,
    onOpenLoyaltyHistory: () -> Unit,
    onUpdatePhoto: (String) -> Unit,
    onLogoutClick: () -> Unit
) {
    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
            }
            onUpdatePhoto(uri.toString())
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(strings.profileTabTitle, style = MaterialTheme.typography.headlineSmall)
            LanguageToggleChip(currentLanguage = currentLanguage, onToggleLanguage = onToggleLanguage)
        }

        AnimatedVisibility(visible = profileSavedBanner) {
            Surface(shape = RoundedCornerShape(14.dp), color = EmeraldContainer, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = OnEmeraldContainer)
                    Text(strings.profileUpdated, style = MaterialTheme.typography.bodyMedium, color = OnEmeraldContainer)
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier.size(88.dp).clip(CircleShape).clickable {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    CustomerAvatar(customer.fullName, customer.photoUri, 88)
                    Surface(shape = CircleShape, color = DeepGreen, border = BorderStroke(2.dp, PureWhite), modifier = Modifier.size(28.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AddAPhoto, strings.changePhoto, tint = PureWhite, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(customer.fullName, style = MaterialTheme.typography.titleLarge)
                Text("${strings.customerIdLabel}: ${customer.customerCode}", fontFamily = JetBrainsMonoFamily, fontSize = 13.sp, color = EmeraldGreenDark)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    VerificationStatusBadge(customer.verificationStatus, strings)
                    CustomerRankingBadge(customer.ranking, strings)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onOpenEditProfile,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.editProfileDetails, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onOpenDigitalCard,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.QrCode2, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.viewQrCard, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onOpenLoyaltyHistory,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Rounded.Loyalty, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("${strings.loyaltyPoints}: ${customer.loyaltyPoints} pts")
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ProfileInfoRow(Icons.Rounded.PhoneAndroid, strings.mobileNumberLabel.removeSuffix(" *"), customer.mobileNumber)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ProfileInfoRow(Icons.Rounded.LocationOn, strings.addressLabel.removeSuffix(" *"), customer.address)
                if (!customer.companyName.isNullOrBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ProfileInfoRow(Icons.Rounded.Badge, strings.companyNameLabel, customer.companyName)
                }
                if (!customer.email.isNullOrBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ProfileInfoRow(Icons.Rounded.Email, strings.emailLabel, customer.email)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ProfileInfoRow(Icons.Rounded.Security, strings.sessionSecurityTitle, "${strings.dhakaTimezoneBadge} • ${Formatters.formatDhakaDate(customer.createdAtMillis)}")
            }
        }

        OutlinedButton(
            onClick = onLogoutClick,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DueRed.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DueRed),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("logout_button")
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.logoutButton, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ProfileInfoRow(icon: ImageVector, label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = EmeraldGreenDark, modifier = Modifier.size(20.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun CustomerAvatar(fullName: String, photoUri: String?, sizeDp: Int) {
    Surface(
        shape = CircleShape,
        color = DeepGreenContainer,
        border = BorderStroke(1.5.dp, EmeraldGreen.copy(alpha = 0.55f)),
        modifier = Modifier.size(sizeDp.dp)
    ) {
        if (photoUri != null) {
            AsyncImage(model = photoUri, contentDescription = fullName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            val initials = fullName.trim().split(" ").filter { it.isNotEmpty() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifEmpty { "HT" }
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                Text(initials, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = OnDeepGreenContainer)
            }
        }
    }
}

private data class NavTabItem(
    val tab: CustomerNavTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)
