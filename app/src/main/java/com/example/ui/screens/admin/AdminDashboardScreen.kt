package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.core.util.Formatters
import com.example.domain.model.CustomerProfile
import com.example.domain.model.VerificationStatus
import com.example.ui.components.HridoyTextField
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.VerificationStatusBadge
import com.example.ui.theme.DarkNavy
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.DeepGreenDark
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmGoldContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    viewModel: AdminViewModel,
    onLoggedOut: () -> Unit
) {
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val language by viewModel.currentLanguage.collectAsStateWithLifecycle()
    val strings = AppStrings.forLanguage(language)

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
                                )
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
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (uiState.selectedTab) {
                            AdminNavTab.HOME -> AdminHomeTab(
                                customers = customers,
                                strings = strings,
                                language = language,
                                onToggleLanguage = viewModel::setLanguage,
                                onUpdateStatus = viewModel::updateCustomerStatus,
                                onViewAllCustomers = { viewModel.selectTab(AdminNavTab.CUSTOMERS) }
                            )
                            AdminNavTab.CUSTOMERS -> AdminCustomersTab(
                                customers = customers,
                                searchQuery = uiState.searchQuery,
                                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                                strings = strings,
                                onUpdateStatus = viewModel::updateCustomerStatus
                            )
                            AdminNavTab.ADD_MEMO -> AdminPhaseReadyTab(
                                title = strings.adminNavAddMemo,
                                subtitle = strings.adminMemoGeneratorReady,
                                icon = Icons.Rounded.NoteAdd
                            )
                            AdminNavTab.REPORTS -> AdminPhaseReadyTab(
                                title = strings.adminNavReports,
                                subtitle = strings.adminReportsReady,
                                icon = Icons.Rounded.Assessment
                            )
                            AdminNavTab.SETTINGS -> AdminSettingsTab(
                                strings = strings,
                                language = language,
                                passwordChangedBanner = uiState.passwordChangedBanner,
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

@Composable
private fun AdminHomeTab(
    customers: List<CustomerProfile>,
    strings: LocalizedStrings,
    language: AppLanguage,
    onToggleLanguage: (AppLanguage) -> Unit,
    onUpdateStatus: (String, VerificationStatus) -> Unit,
    onViewAllCustomers: () -> Unit
) {
    val totalCount = customers.size
    val verifiedCount = customers.count { it.verificationStatus == VerificationStatus.VERIFIED }
    val pendingCount = customers.count {
        it.verificationStatus == VerificationStatus.PENDING_VERIFICATION ||
            it.verificationStatus == VerificationStatus.CORRECTION_REQUIRED
    }
    val totalDue = customers.sumOf { it.totalDue }
    val monthlyWork = customers.sumOf { it.currentMonthWorkAmount }
    val totalPaid = customers.sumOf { it.totalPaid }

    Column(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Admin Command Header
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
                    Column {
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
                            text = strings.appTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = Formatters.formatDhakaDate(System.currentTimeMillis()),
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.78f)
                        )
                    }
                    LanguageToggleChip(
                        currentLanguage = language,
                        onToggleLanguage = onToggleLanguage,
                        onDarkSurface = true
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AdminHeroStat(strings.adminOutstandingDue, Formatters.formatTaka(totalDue), Modifier.weight(1f))
                    AdminHeroStat(strings.adminMonthlyWork, Formatters.formatTaka(monthlyWork), Modifier.weight(1f))
                    AdminHeroStat(strings.adminMonthlyCollection, Formatters.formatTaka(totalPaid), Modifier.weight(1f))
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminKpiTile(strings.adminTotalCustomers, "$totalCount", DeepGreen, Modifier.weight(1f))
                AdminKpiTile(strings.adminVerifiedCustomers, "$verifiedCount", EmeraldGreenDark, Modifier.weight(1f))
                AdminKpiTile(strings.adminIncompleteProfiles, "$pendingCount", Color(0xFFD97706), Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.adminNewRegistrations,
                    style = MaterialTheme.typography.titleMedium
                )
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
                        onUpdateStatus = onUpdateStatus
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AdminCustomersTab(
    customers: List<CustomerProfile>,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    strings: LocalizedStrings,
    onUpdateStatus: (String, VerificationStatus) -> Unit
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
        Text(
            text = strings.adminNavCustomers,
            style = MaterialTheme.typography.headlineSmall
        )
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
    onUpdateStatus: (String, VerificationStatus) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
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
private fun AdminPhaseReadyTab(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, contentDescription = null, tint = DeepGreen, modifier = Modifier.size(40.dp))
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AdminSettingsTab(
    strings: LocalizedStrings,
    language: AppLanguage,
    passwordChangedBanner: Boolean,
    onToggleLanguage: (AppLanguage) -> Unit,
    onOpenChangePassword: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = strings.adminNavSettings, style = MaterialTheme.typography.headlineSmall)
            LanguageToggleChip(currentLanguage = language, onToggleLanguage = onToggleLanguage)
        }

        AnimatedVisibility(visible = passwordChangedBanner) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = OnEmeraldContainer)
                    Text(strings.passwordResetSuccess, color = OnEmeraldContainer)
                }
            }
        }

        Button(
            onClick = onOpenChangePassword,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.adminChangePassword)
        }

        OutlinedButton(
            onClick = onLogoutClick,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, DueRed.copy(alpha = 0.65f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = DueRed),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.logoutButton)
        }
    }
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
                fontSize = 22.sp,
                color = accent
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
