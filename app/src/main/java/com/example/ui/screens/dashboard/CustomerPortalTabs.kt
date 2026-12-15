package com.example.ui.screens.dashboard

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.core.notifications.PushNotificationStatusCard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.export.PdfReportGenerator
import com.example.core.export.ShareHelper
import com.example.core.i18n.LocalizedStrings
import com.example.core.util.Formatters
import com.example.domain.model.AppNotification
import com.example.domain.model.CustomerProfile
import com.example.domain.model.MemoRecord
import com.example.domain.model.MemoStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentRequestRecord
import com.example.domain.model.PaymentRequestStatus
import com.example.domain.model.ShopSettings
import com.example.domain.model.SupportCategory
import com.example.domain.model.SupportStatus
import com.example.domain.model.SupportTicketRecord
import com.example.domain.model.VerificationStatus
import com.example.ui.components.VerificationStatusBadge
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnDueRedContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnWarmGoldContainer
import com.example.ui.theme.WarmGoldContainer

@Composable
private fun VerificationRequiredCard(
    customer: CustomerProfile,
    strings: LocalizedStrings,
    onGoToProfile: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = WarmGoldContainer,
        border = BorderStroke(1.dp, DeepGreen.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = OnWarmGoldContainer)
                Text(strings.pendingVerificationBannerTitle, style = MaterialTheme.typography.titleMedium, color = OnWarmGoldContainer)
            }
            VerificationStatusBadge(status = customer.verificationStatus, strings = strings)
            Text(
                text = strings.pendingVerificationBannerBody,
                style = MaterialTheme.typography.bodyMedium,
                color = OnWarmGoldContainer
            )
            OutlinedButton(onClick = onGoToProfile, shape = RoundedCornerShape(12.dp)) {
                Text(strings.navProfile)
            }
        }
    }
}

@Composable
fun CustomerMemosTab(
    customer: CustomerProfile,
    memos: List<MemoRecord>,
    payments: List<PaymentRecord>,
    paymentRequests: List<PaymentRequestRecord>,
    settings: ShopSettings,
    uiState: DashboardUiState,
    strings: LocalizedStrings,
    viewModel: CustomerDashboardViewModel,
    onGoToProfile: () -> Unit
) {
    val context = LocalContext.current
    var showPaymentRequestDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .widthIn(max = 660.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.memosTabTitle, style = MaterialTheme.typography.headlineSmall)
            if (customer.verificationStatus == VerificationStatus.VERIFIED) {
                Button(
                    onClick = { showPaymentRequestDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("customer_submit_payment_btn")
                ) {
                    Icon(Icons.Rounded.Payments, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Pay Due")
                }
            }
        }

        if (customer.verificationStatus != VerificationStatus.VERIFIED) {
            VerificationRequiredCard(customer = customer, strings = strings, onGoToProfile = onGoToProfile)
            return@Column
        }

        if (Formatters.isNearMonthEnd()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WarmGoldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, null, tint = OnWarmGoldContainer)
                    Text(
                        text = "Month-end reminder: Download your monthly memo package before the 2nd of next month.",
                        style = MaterialTheme.typography.bodySmall,
                        color = OnWarmGoldContainer
                    )
                }
            }
        }

        // Month selector + Monthly Package download
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(onClick = { viewModel.onMemoMonthChanged(Formatters.previousYearMonth(uiState.selectedMemoMonth)) }) {
                Text("Prev")
            }
            Text(
                text = Formatters.formatYearMonthDisplay(uiState.selectedMemoMonth),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = { viewModel.onMemoMonthChanged(Formatters.currentDhakaYearMonth()) }) {
                Text("Current")
            }
        }

        val monthMemos = memos.filter { it.yearMonth == uiState.selectedMemoMonth && it.status != MemoStatus.CANCELLED }
        val isPackageExpired = Formatters.isCustomerDownloadExpired(uiState.selectedMemoMonth)

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isPackageExpired) DueRedContainer.copy(alpha = 0.4f) else EmeraldContainer.copy(alpha = 0.4f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Monthly Memo Package (${monthMemos.size} memos • A4 Landscape 2-per-page)",
                    style = MaterialTheme.typography.titleSmall
                )
                if (isPackageExpired) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LockClock, null, tint = DueRed, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Customer monthly memo download expired after the 2nd of the following month. Monthly Work Summary PDF remains available.",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnDueRedContainer
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            if (monthMemos.isEmpty()) {
                                viewModel.showStatus("No memos recorded for ${Formatters.formatYearMonthDisplay(uiState.selectedMemoMonth)}.")
                            } else {
                                val pkgPdf = PdfReportGenerator.generateMonthlyPackagePdf(
                                    context,
                                    uiState.selectedMemoMonth,
                                    monthMemos,
                                    settings
                                )
                                ShareHelper.saveToDownloads(context, pkgPdf)
                                    .onSuccess { saved ->
                                        viewModel.showStatus("Saved to ${saved.locationLabel}")
                                    }
                                    .onFailure { err ->
                                        viewModel.showStatus(err.localizedMessage ?: "Download failed.")
                                    }
                            }
                        },
                        enabled = monthMemos.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Download, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download Monthly Package PDF")
                    }
                }
            }
        }

        OutlinedTextField(
            value = uiState.memoSearchQuery,
            onValueChange = viewModel::onMemoSearchChanged,
            label = { Text("Search memo # or service") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("customer_memos_search_input")
        )

        val filteredMemos = memos.filter { m ->
            val q = uiState.memoSearchQuery.trim().lowercase()
            q.isEmpty() || m.memoNumber.contains(q) || m.yearMonth.contains(q) ||
                m.items.any { it.serviceName.lowercase().contains(q) }
        }

        if (filteredMemos.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.ReceiptLong, null, tint = DeepGreen)
                    Column {
                        Text(strings.noMemosYetTitle, style = MaterialTheme.typography.titleSmall)
                        Text(strings.memosTabEmptyHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            filteredMemos.forEach { memo ->
                val memoExpired = Formatters.isCustomerDownloadExpired(memo.yearMonth)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("Memo #${memo.memoNumber}", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = DeepGreen)
                                Text(Formatters.formatDhakaDateTime(memo.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when (memo.status) {
                                    MemoStatus.PAID -> EmeraldContainer
                                    MemoStatus.PARTIAL_PAID -> WarmGoldContainer
                                    MemoStatus.UNPAID, MemoStatus.CANCELLED -> DueRedContainer
                                }
                            ) {
                                Text(
                                    text = memo.status.name.replace("_", " "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (memo.status) {
                                        MemoStatus.PAID -> OnEmeraldContainer
                                        MemoStatus.UNPAID, MemoStatus.CANCELLED -> OnDueRedContainer
                                        MemoStatus.PARTIAL_PAID -> DeepGreen
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        memo.items.forEach { item ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${item.serviceName} × ${item.quantity}", style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatTaka(item.lineTotal), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total: ${Formatters.formatTaka(memo.grandTotal)}", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                            Text("Paid: ${Formatters.formatTaka(memo.paidAmount)}", fontFamily = JetBrainsMonoFamily, color = EmeraldGreenDark)
                            Text("Due: ${Formatters.formatTaka(memo.dueAmount)}", fontFamily = JetBrainsMonoFamily, color = if (memo.dueAmount > 0) DueRed else DeepGreen)
                        }

                        if (memoExpired) {
                            Text(
                                text = "Download expired after month-end grace window.",
                                style = MaterialTheme.typography.labelSmall,
                                color = DueRed
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val pdf = PdfReportGenerator.generateMemoPdf(context, memo, settings)
                                        ShareHelper.saveToDownloads(context, pdf)
                                            .onSuccess { saved ->
                                                viewModel.showStatus("Saved to ${saved.locationLabel}")
                                            }
                                            .onFailure { err ->
                                                viewModel.showStatus(err.localizedMessage ?: "Download failed.")
                                            }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                                    modifier = Modifier.testTag("customer_memo_download_${memo.memoNumber}")
                                ) {
                                    Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Download")
                                }
                                OutlinedButton(onClick = {
                                    val pdf = PdfReportGenerator.generateMemoPdf(context, memo, settings)
                                    ShareHelper.shareFile(context, pdf, "application/pdf", "Share Memo #${memo.memoNumber}")
                                }) {
                                    Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share")
                                }
                                OutlinedButton(onClick = {
                                    val pdf = PdfReportGenerator.generateMemoPdf(context, memo, settings)
                                    PdfReportGenerator.printPdfFile(context, pdf, "Memo_${memo.memoNumber}")
                                }) {
                                    Icon(Icons.Rounded.Print, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Print")
                                }
                                OutlinedButton(onClick = {
                                    val pdf = PdfReportGenerator.generateMemoPdf(context, memo, settings)
                                    ShareHelper.shareToWhatsAppOrChooser(
                                        context,
                                        pdf,
                                        "application/pdf",
                                        "Memo #${memo.memoNumber} (${settings.shopName}) • Total: ${Formatters.formatTaka(memo.grandTotal)}, Due: ${Formatters.formatTaka(memo.dueAmount)}"
                                    )
                                }) {
                                    Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("WhatsApp")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Submitted Payment Requests & Receipts
        if (paymentRequests.isNotEmpty()) {
            Text("My Payment Requests (${paymentRequests.size})", style = MaterialTheme.typography.titleMedium)
            paymentRequests.forEach { req ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${Formatters.formatTaka(req.amount)} • ${req.method.name}", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                            Text(
                                text = req.status.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = when (req.status) {
                                    PaymentRequestStatus.APPROVED -> EmeraldGreenDark
                                    PaymentRequestStatus.REJECTED -> DueRed
                                    PaymentRequestStatus.PENDING -> DeepGreen
                                }
                            )
                        }
                        Text("TxID: ${req.transactionRef} • ${Formatters.formatDhakaDateTime(req.createdAtMillis)}", style = MaterialTheme.typography.bodySmall)
                        if (!req.rejectionReason.isNullOrBlank()) {
                            Text("Reason: ${req.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = DueRed)
                        }
                    }
                }
            }
        }

        if (payments.isNotEmpty()) {
            Text("Verified Payments & Receipts (${payments.size})", style = MaterialTheme.typography.titleMedium)
            payments.forEach { p ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${Formatters.formatTaka(p.amount)} (${p.method.name})", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                            Text(Formatters.formatDhakaDateTime(p.createdAtMillis), style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(onClick = {
                            val pdf = PdfReportGenerator.generatePaymentReceiptPdf(context, p, settings)
                            ShareHelper.saveToDownloads(context, pdf)
                                .onSuccess { saved ->
                                    viewModel.showStatus("Saved to ${saved.locationLabel}")
                                }
                                .onFailure { err ->
                                    viewModel.showStatus(err.localizedMessage ?: "Download failed.")
                                }
                        }) {
                            Icon(Icons.Rounded.Download, null, tint = DeepGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Download PDF", color = DeepGreen)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showPaymentRequestDialog) {
        var amountText by remember { mutableStateOf(if (customer.totalDue > 0) customer.totalDue.toString() else "") }
        var method by remember { mutableStateOf(PaymentMethod.BKASH) }
        var txRef by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var screenshotUri by remember { mutableStateOf<String?>(null) }

        val screenshotPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                }
                screenshotUri = uri.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showPaymentRequestDialog = false },
            title = { Text("Submit Payment Request") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Send bKash/Nagad/Cash details. Once Admin approves, FIFO settles oldest unpaid memos automatically.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount Paid (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.name) })
                        }
                    }
                    OutlinedTextField(
                        value = txRef,
                        onValueChange = { txRef = it },
                        label = { Text("Transaction ID / Cash Ref *") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (Optional)") },
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = { screenshotPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (screenshotUri == null) "Attach Screenshot (Optional)" else "Screenshot Attached ✓")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0 && txRef.isNotBlank()) {
                            viewModel.submitPaymentRequest(customer.id, amt, method, txRef, screenshotUri, note) {
                                showPaymentRequestDialog = false
                            }
                        } else {
                            viewModel.showStatus("Enter a valid amount and transaction reference.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentRequestDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun CustomerNotificationsTab(
    customer: CustomerProfile,
    notifications: List<AppNotification>,
    strings: LocalizedStrings,
    viewModel: CustomerDashboardViewModel
) {
    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.notificationsTabTitle, style = MaterialTheme.typography.headlineSmall)
            if (notifications.any { !it.isRead }) {
                TextButton(onClick = { viewModel.markAllNotificationsRead(customer.id) }) {
                    Text("Mark all read", color = DeepGreen)
                }
            }
        }

        PushNotificationStatusCard(isAdmin = false)

        if (notifications.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.Notifications, null, tint = DeepGreen, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(strings.notificationsEmptyTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(strings.notificationsEmptyHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            notifications.forEach { n ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (n.isRead) MaterialTheme.colorScheme.surface else EmeraldContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (!n.isRead) viewModel.markNotificationRead(n.id) }
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (!n.isRead) {
                                Text("NEW", style = MaterialTheme.typography.labelSmall, color = DeepGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(n.body, style = MaterialTheme.typography.bodySmall)
                        Text(Formatters.formatDhakaDateTime(n.createdAtMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerSupportTab(
    customer: CustomerProfile,
    tickets: List<SupportTicketRecord>,
    strings: LocalizedStrings,
    viewModel: CustomerDashboardViewModel,
    onGoToProfile: () -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var replyTarget by remember { mutableStateOf<SupportTicketRecord?>(null) }
    var replyMessage by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(strings.supportTabTitle, style = MaterialTheme.typography.headlineSmall)
            if (customer.verificationStatus == VerificationStatus.VERIFIED) {
                Button(
                    onClick = { showCreateDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("customer_new_ticket_btn")
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Ticket")
                }
            }
        }

        if (customer.verificationStatus != VerificationStatus.VERIFIED) {
            VerificationRequiredCard(customer = customer, strings = strings, onGoToProfile = onGoToProfile)
            return@Column
        }

        if (tickets.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.SupportAgent, null, tint = DeepGreen, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(strings.supportEmptyTitle, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Open a ticket for memo corrections, payment inquiries, or account help.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            tickets.forEach { t ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(
                                text = t.status.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (t.status == SupportStatus.RESOLVED) EmeraldGreenDark else DeepGreen
                            )
                        }
                        Text("${t.category.name.replace("_", " ")} • ${Formatters.formatDhakaDateTime(t.updatedAtMillis)}", style = MaterialTheme.typography.labelSmall)
                        t.messages.forEach { msg ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (msg.senderRole == "ADMIN") EmeraldContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp)) {
                                    Text(msg.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    Text(msg.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        if (t.status != SupportStatus.RESOLVED) {
                            OutlinedButton(onClick = { replyTarget = t; replyMessage = "" }) {
                                Text("Add Follow-up")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var category by remember { mutableStateOf(SupportCategory.GENERAL) }
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create Support Ticket") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SupportCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.name.replace("_", " ")) }
                            )
                        }
                    }
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, singleLine = true)
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Message *") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.isNotBlank() && message.isNotBlank()) {
                            viewModel.createSupportTicket(customer.id, category, subject, message) {
                                showCreateDialog = false
                            }
                        } else {
                            viewModel.showStatus("Enter subject and message.")
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)
                ) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    replyTarget?.let { ticket ->
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("Reply: ${ticket.subject}") },
            text = {
                OutlinedTextField(value = replyMessage, onValueChange = { replyMessage = it }, label = { Text("Your message") }, minLines = 2)
            },
            confirmButton = {
                Button(onClick = {
                    if (replyMessage.isNotBlank()) {
                        viewModel.replySupportTicket(ticket.id, customer.fullName, replyMessage)
                        replyTarget = null
                    }
                }) { Text("Send") }
            },
            dismissButton = {
                TextButton(onClick = { replyTarget = null }) { Text("Cancel") }
            }
        )
    }
}
