package com.example.ui.screens.admin

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.export.PdfReportGenerator
import com.example.core.export.ShareHelper
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalizedStrings
import com.example.core.qr.QrHelper
import com.example.core.util.Formatters
import com.example.domain.model.AuditLogRecord
import com.example.domain.model.CustomerProfile
import com.example.domain.model.CustomerRanking
import com.example.domain.model.FridayWinnerRecord
import com.example.domain.model.MemoRecord
import com.example.domain.model.MemoStatus
import com.example.domain.model.MonthlySummaryReport
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentRecord
import com.example.domain.model.PaymentRequestRecord
import com.example.domain.model.PaymentRequestStatus
import com.example.domain.model.QuickService
import com.example.domain.model.ShopSettings
import com.example.domain.model.SupportStatus
import com.example.domain.model.SupportTicketRecord
import com.example.domain.model.VerificationStatus
import com.example.ui.components.CustomerRankingBadge
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.VerificationStatusBadge
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmGoldContainer
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCustomerDetailModal(
    customer: CustomerProfile,
    customerMemos: List<MemoRecord>,
    customerPayments: List<PaymentRecord>,
    settings: ShopSettings,
    strings: LocalizedStrings,
    viewModel: AdminViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showPointsDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(customer.fullName, style = MaterialTheme.typography.titleLarge)
                    Text("${customer.customerCode} • ${customer.mobileNumber}", fontFamily = JetBrainsMonoFamily, color = EmeraldGreenDark)
                }
                VerificationStatusBadge(customer.verificationStatus, strings)
            }
            CustomerRankingBadge(customer.ranking, strings)

            Text("Address: ${customer.address}", style = MaterialTheme.typography.bodySmall)
            if (!customer.companyName.isNullOrBlank()) Text("Company: ${customer.companyName}", style = MaterialTheme.typography.bodySmall)
            Text("Registered: ${Formatters.formatDhakaDate(customer.createdAtMillis)}", style = MaterialTheme.typography.bodySmall)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Lifetime Work", style = MaterialTheme.typography.bodySmall)
                        Text(Formatters.formatTaka(customer.lifetimeWorkAmount), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Paid", style = MaterialTheme.typography.bodySmall)
                        Text(Formatters.formatTaka(customer.totalPaid), fontFamily = JetBrainsMonoFamily, color = EmeraldGreenDark)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Outstanding Due", style = MaterialTheme.typography.bodySmall)
                        Text(Formatters.formatTaka(customer.totalDue), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, color = DueRed)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Loyalty Points", style = MaterialTheme.typography.bodySmall)
                        Text("${customer.loyaltyPoints} pts", fontFamily = JetBrainsMonoFamily, color = DeepGreen)
                    }
                }
            }

            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { viewModel.startMemoForCustomer(customer.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Memo")
                }
                Button(
                    onClick = { showPaymentDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreenDark)
                ) {
                    Icon(Icons.Rounded.Payments, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Record Payment")
                }
                OutlinedButton(onClick = {
                    val msg = "Assalamu Alaikum ${customer.fullName}, your current outstanding balance at ${settings.shopName} is ${Formatters.formatTaka(customer.totalDue)}."
                    ShareHelper.openWhatsAppChat(context, customer.mobileNumber, msg)
                }) {
                    Text("WhatsApp Due")
                }
                OutlinedButton(onClick = { showPointsDialog = true }) {
                    Text("Adjust Points")
                }
                OutlinedButton(onClick = { showEditDialog = true }) {
                    Text("Edit Info")
                }
            }

            Text("Recent Memos (${customerMemos.size})", style = MaterialTheme.typography.titleSmall)
            customerMemos.take(5).forEach { m ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("#${m.memoNumber} (${m.status.name})", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall)
                    Text("Total ${Formatters.formatTaka(m.grandTotal)} • Due ${Formatters.formatTaka(m.dueAmount)}", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall)
                }
            }

            Text("Payment History (${customerPayments.size})", style = MaterialTheme.typography.titleSmall)
            customerPayments.take(5).forEach { p ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${Formatters.formatTaka(p.amount)} (${p.method.name})", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        val receipt = PdfReportGenerator.generatePaymentReceiptPdf(context, p, settings)
                        ShareHelper.shareToWhatsAppOrChooser(context, receipt, "application/pdf", "Payment Receipt ${Formatters.formatTaka(p.amount)}")
                    }) {
                        Text("Receipt PDF")
                    }
                }
            }
        }
    }

    if (showPaymentDialog) {
        var amountText by remember { mutableStateOf(if (customer.totalDue > 0) customer.totalDue.toString() else "") }
        var method by remember { mutableStateOf(PaymentMethod.CASH) }
        var refText by remember { mutableStateOf("") }
        var noteText by remember { mutableStateOf("") }
        var isAdjustment by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Record FIFO Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Allocates automatically to oldest unpaid invoices first (FIFO).", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("Amount (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PaymentMethod.entries.forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.name) })
                        }
                    }
                    OutlinedTextField(
                        value = refText,
                        onValueChange = { refText = it },
                        label = { Text("Transaction Ref (Optional)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = isAdjustment, onCheckedChange = { isAdjustment = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Auditable correction record", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull() ?: 0.0
                        if (amt > 0.0) {
                            viewModel.recordFifoPayment(customer.id, amt, method, refText, noteText, isAdjustment)
                            showPaymentDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)
                ) { Text("Record Payment") }
            },
            dismissButton = { TextButton(onClick = { showPaymentDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPointsDialog) {
        var deltaText by remember { mutableStateOf("10") }
        var noteText by remember { mutableStateOf("Admin bonus / adjustment") }
        AlertDialog(
            onDismissRequest = { showPointsDialog = false },
            title = { Text("Adjust Loyalty Points") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = deltaText, onValueChange = { deltaText = it }, label = { Text("Points (+/-)") })
                    OutlinedTextField(value = noteText, onValueChange = { noteText = it }, label = { Text("Reason") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val d = deltaText.toIntOrNull() ?: 0
                    if (d != 0) {
                        viewModel.adjustLoyaltyPoints(customer.id, d, noteText)
                        showPointsDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showPointsDialog = false }) { Text("Cancel") } }
        )
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(customer.fullName) }
        var addr by remember { mutableStateOf(customer.address) }
        var comp by remember { mutableStateOf(customer.companyName ?: "") }
        var mail by remember { mutableStateOf(customer.email ?: "") }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Customer Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") })
                    OutlinedTextField(value = addr, onValueChange = { addr = it }, label = { Text("Address") })
                    OutlinedTextField(value = comp, onValueChange = { comp = it }, label = { Text("Company") })
                    OutlinedTextField(value = mail, onValueChange = { mail = it }, label = { Text("Email") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adminEditCustomer(customer.id, name, addr, comp, mail)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminQrScannerDialog(
    onTokenScanned: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }

    var manualToken by remember { mutableStateOf("") }
    var scannedOnce by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.QrCodeScanner, null, tint = DeepGreen)
                Text("Scan Digital Customer Card")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasCameraPermission) {
                    val executor = remember { Executors.newSingleThreadExecutor() }
                    DisposableEffect(Unit) {
                        onDispose { executor.shutdown() }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(210.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                val previewView = PreviewView(ctx)
                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                cameraProviderFuture.addListener({
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analyzer = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .also { analysis ->
                                            analysis.setAnalyzer(executor) { imageProxy ->
                                                val decoded = QrHelper.decodeQrFromImageProxy(imageProxy)
                                                imageProxy.close()
                                                if (!decoded.isNullOrBlank() && !scannedOnce) {
                                                    scannedOnce = true
                                                    previewView.post { onTokenScanned(decoded) }
                                                }
                                            }
                                        }
                                    try {
                                        cameraProvider.unbindAll()
                                        cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            CameraSelector.DEFAULT_BACK_CAMERA,
                                            preview,
                                            analyzer
                                        )
                                    } catch (_: Exception) {
                                    }
                                }, ContextCompat.getMainExecutor(ctx))
                                previewView
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Camera to Scan QR")
                    }
                }

                OutlinedTextField(
                    value = manualToken,
                    onValueChange = { manualToken = it },
                    label = { Text("Or enter Card QR Token (HTC-...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (manualToken.isNotBlank()) onTokenScanned(manualToken.trim()) },
                enabled = manualToken.isNotBlank()
            ) { Text("Find Customer") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun AdminReportsAndOperationsTab(
    viewModel: AdminViewModel,
    memos: List<MemoRecord>,
    payments: List<PaymentRecord>,
    paymentRequests: List<PaymentRequestRecord>,
    supportTickets: List<SupportTicketRecord>,
    fridayWinners: List<FridayWinnerRecord>,
    auditLogs: List<AuditLogRecord>,
    archives: List<MonthlySummaryReport>,
    settings: ShopSettings,
    selectedMonth: String
) {
    val context = LocalContext.current
    var section by remember { mutableStateOf("ACCOUNTING") }
    var rejectTarget by remember { mutableStateOf<PaymentRequestRecord?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<SupportTicketRecord?>(null) }
    var replyText by remember { mutableStateOf("") }

    val validMemos = memos.filter { it.status != MemoStatus.CANCELLED }
    val monthMemos = validMemos.filter { it.yearMonth == selectedMonth }
    val prevMonth = Formatters.previousYearMonth(selectedMonth)
    val prevDue = validMemos.filter { it.yearMonth <= prevMonth }.sumOf { it.dueAmount }
    val archiveForMonth = archives.firstOrNull { it.yearMonth == selectedMonth }

    val report = MonthlySummaryReport(
        yearMonth = selectedMonth,
        workAmount = monthMemos.sumOf { it.grandTotal },
        memoCount = monthMemos.size,
        totalCollection = monthMemos.sumOf { it.paidAmount },
        outstandingDue = monthMemos.sumOf { it.dueAmount },
        previousMonthOutstanding = prevDue,
        carryForwardApproved = archiveForMonth?.carryForwardApproved == true,
        approvedBy = archiveForMonth?.approvedBy,
        approvedAtMillis = archiveForMonth?.approvedAtMillis
    )

    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Operations & Reports", style = MaterialTheme.typography.headlineSmall)

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ACCOUNTING" to "Monthly Accounting",
                "REQUESTS" to "Payment Requests (${paymentRequests.count { it.status == PaymentRequestStatus.PENDING }})",
                "SUPPORT" to "Support (${supportTickets.count { it.status != SupportStatus.RESOLVED }})",
                "FRIDAY" to "Friday Lucky",
                "AUDIT" to "Audit Logs"
            ).forEach { (key, label) ->
                FilterChip(selected = section == key, onClick = { section = key }, label = { Text(label) })
            }
        }

        when (section) {
            "ACCOUNTING" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { viewModel.onMonthChanged(Formatters.previousYearMonth(selectedMonth)) }) { Text("Prev") }
                    Text(Formatters.formatYearMonthDisplay(selectedMonth), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { viewModel.onMonthChanged(Formatters.currentDhakaYearMonth()) }) { Text("Current") }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Monthly Work: ${Formatters.formatTaka(report.workAmount)}", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                        Text("Memo Count: ${report.memoCount} | Collection: ${Formatters.formatTaka(report.totalCollection)}", style = MaterialTheme.typography.bodyMedium)
                        Text("Outstanding Due: ${Formatters.formatTaka(report.outstandingDue)}", fontFamily = JetBrainsMonoFamily, color = DueRed)
                        Text("Prior Month Outstanding: ${Formatters.formatTaka(report.previousMonthOutstanding)}", style = MaterialTheme.typography.bodySmall)

                        if (report.carryForwardApproved) {
                            Surface(shape = RoundedCornerShape(10.dp), color = EmeraldContainer) {
                                Text(
                                    text = "Carry-forward approved for ${Formatters.formatYearMonthDisplay(selectedMonth)} (no duplicate debt created).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnEmeraldContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = { viewModel.approveCarryForward(selectedMonth) },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Approve Carry-Forward Statement")
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val pdf = PdfReportGenerator.generateMonthlyAccountingPdf(context, report, monthMemos, settings)
                                    ShareHelper.shareFile(context, pdf, "application/pdf", "Export Monthly PDF")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    val csv = PdfReportGenerator.generateMonthlyAccountingCsv(context, report, monthMemos)
                                    ShareHelper.shareFile(context, csv, "text/csv", "Export Excel CSV")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.TableView, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export Excel CSV")
                            }
                        }
                    }
                }
            }

            "REQUESTS" -> {
                if (paymentRequests.isEmpty()) {
                    Text("No customer payment requests submitted yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    paymentRequests.forEach { req ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${req.customerName} (${req.customerCode})", style = MaterialTheme.typography.titleSmall)
                                Text("${Formatters.formatTaka(req.amount)} via ${req.method.name} • Tx: ${req.transactionRef}", fontFamily = JetBrainsMonoFamily)
                                if (!req.note.isNullOrBlank()) Text(req.note, style = MaterialTheme.typography.bodySmall)
                                Text("Status: ${req.status.name}", style = MaterialTheme.typography.labelMedium, color = DeepGreen)
                                if (req.status == PaymentRequestStatus.PENDING) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.approvePaymentRequest(req.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Approve & FIFO") }
                                        OutlinedButton(
                                            onClick = { rejectTarget = req; rejectReason = "" },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DueRed),
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Reject") }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "SUPPORT" -> {
                if (supportTickets.isEmpty()) {
                    Text("No customer support requests yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    supportTickets.forEach { ticket ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${ticket.subject} (${ticket.status.name})", style = MaterialTheme.typography.titleSmall)
                                Text("${ticket.customerName} • ${ticket.category.name}", style = MaterialTheme.typography.bodySmall)
                                ticket.messages.takeLast(2).forEach { msg ->
                                    Text("${msg.senderRole}: ${msg.message}", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { replyTarget = ticket; replyText = "" },
                                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen)
                                ) {
                                    Icon(Icons.Rounded.SupportAgent, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Reply / Resolve")
                                }
                            }
                        }
                    }
                }
            }

            "FRIDAY" -> {
                Button(
                    onClick = { viewModel.runFridayDraw() },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Casino, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Select Friday Lucky Customer (${Formatters.currentDhakaDateKey()})")
                }
                fridayWinners.forEach { w ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("${w.fridayDateKey} • ${w.customerName} (${w.customerCode})", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (w.discountRedeemed) "Benefit redeemed: -${Formatters.formatTaka(w.discountAmount)}" else "Benefit available: 50% off first work (max ৳100)",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldGreenDark
                            )
                        }
                    }
                }
            }

            "AUDIT" -> {
                if (auditLogs.isEmpty()) {
                    Text("No audit entries yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    auditLogs.take(50).forEach { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text("${log.action} • ${log.actor}", style = MaterialTheme.typography.labelMedium, color = DeepGreen)
                                if (!log.newValue.isNullOrBlank()) Text(log.newValue, style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatDhakaDateTime(log.createdAtMillis), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    rejectTarget?.let { req ->
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Reject Payment Request") },
            text = {
                OutlinedTextField(value = rejectReason, onValueChange = { rejectReason = it }, label = { Text("Rejection reason") })
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rejectPaymentRequest(req.id, rejectReason)
                        rejectTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DueRed)
                ) { Text("Reject") }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Cancel") } }
        )
    }

    replyTarget?.let { ticket ->
        var newStatus by remember { mutableStateOf(SupportStatus.RESOLVED) }
        AlertDialog(
            onDismissRequest = { replyTarget = null },
            title = { Text("Reply: ${ticket.subject}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = replyText, onValueChange = { replyText = it }, label = { Text("Response message") })
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SupportStatus.entries.forEach { st ->
                            FilterChip(selected = newStatus == st, onClick = { newStatus = st }, label = { Text(st.name) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.replySupportTicket(ticket.id, replyText, newStatus)
                    replyTarget = null
                }) { Text("Send Reply") }
            },
            dismissButton = { TextButton(onClick = { replyTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminFullSettingsTab(
    viewModel: AdminViewModel,
    strings: LocalizedStrings,
    language: AppLanguage,
    services: List<QuickService>,
    customers: List<CustomerProfile>,
    settings: ShopSettings,
    uiState: AdminUiState,
    onToggleLanguage: (AppLanguage) -> Unit,
    onOpenChangePassword: () -> Unit,
    onLogoutClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var shopName by remember(settings) { mutableStateOf(settings.shopName) }
    var shopMobile by remember(settings) { mutableStateOf(settings.shopMobile) }
    var shopAddress by remember(settings) { mutableStateOf(settings.shopAddress) }
    var vipThreshold by remember(settings) { mutableStateOf(settings.vipThreshold.toString()) }
    var highDueThreshold by remember(settings) { mutableStateOf(settings.highDueThreshold.toString()) }
    var loyaltyPts by remember(settings) { mutableStateOf(settings.loyaltyPointsPerRedemption.toString()) }
    var loyaltyVal by remember(settings) { mutableStateOf(settings.loyaltyDiscountValue.toString()) }
    var redemptionEnabled by remember(settings) { mutableStateOf(settings.redemptionEnabled) }
    var fridayEnabled by remember(settings) { mutableStateOf(settings.fridayPromoEnabled) }
    var dailyEnabled by remember(settings) { mutableStateOf(settings.dailyReminderEnabled) }

    var showAddServiceDialog by remember { mutableStateOf(false) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }

    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray())
                }
                viewModel.showStatus("Cloud backup JSON exported successfully.")
            }
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!json.isNullOrBlank()) {
                    viewModel.restoreBackupJson(json)
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .widthIn(max = 680.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(strings.adminNavSettings, style = MaterialTheme.typography.headlineSmall)
            LanguageToggleChip(currentLanguage = language, onToggleLanguage = onToggleLanguage)
        }

        // Quick Services Manager
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Quick Services & Prices (${services.size})", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { showAddServiceDialog = true }) { Text("+ Add") }
                }
                if (services.isEmpty()) {
                    OutlinedButton(onClick = { viewModel.loadStandardServices() }) {
                        Text("Load Standard Telecom Services")
                    }
                } else {
                    services.forEach { s ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${s.name} (${s.unit})", style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(Formatters.formatTaka(s.defaultPrice), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                                Switch(checked = s.isActive, onCheckedChange = { viewModel.saveService(s.id, s.name, s.unit, s.defaultPrice, it) })
                            }
                        }
                    }
                }
            }
        }

        // Shop, Ranking, Loyalty & Notification Settings
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Shop, Ranking & Loyalty Rules", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = shopMobile, onValueChange = { shopMobile = it }, label = { Text("Shop Mobile") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = shopAddress, onValueChange = { shopAddress = it }, label = { Text("Shop Address") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = vipThreshold, onValueChange = { vipThreshold = it }, label = { Text("VIP Work (৳)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = highDueThreshold, onValueChange = { highDueThreshold = it }, label = { Text("High Due (৳)") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = loyaltyPts, onValueChange = { loyaltyPts = it }, label = { Text("Redeem Pts") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = loyaltyVal, onValueChange = { loyaltyVal = it }, label = { Text("Discount (৳)") }, modifier = Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Loyalty Redemption Active")
                    Switch(checked = redemptionEnabled, onCheckedChange = { redemptionEnabled = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Friday Lucky Promotion Active")
                    Switch(checked = fridayEnabled, onCheckedChange = { fridayEnabled = it })
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Daily 7 AM Due Reminders")
                    Switch(checked = dailyEnabled, onCheckedChange = { dailyEnabled = it })
                }
                Button(
                    onClick = {
                        viewModel.saveSettings(
                            settings.copy(
                                shopName = shopName,
                                shopMobile = shopMobile,
                                shopAddress = shopAddress,
                                vipThreshold = vipThreshold.toDoubleOrNull() ?: settings.vipThreshold,
                                highDueThreshold = highDueThreshold.toDoubleOrNull() ?: settings.highDueThreshold,
                                loyaltyPointsPerRedemption = loyaltyPts.toIntOrNull() ?: settings.loyaltyPointsPerRedemption,
                                loyaltyDiscountValue = loyaltyVal.toDoubleOrNull() ?: settings.loyaltyDiscountValue,
                                redemptionEnabled = redemptionEnabled,
                                fridayPromoEnabled = fridayEnabled,
                                dailyReminderEnabled = dailyEnabled
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Shop Settings") }
            }
        }

        // Announcements & Cloud Backup / Recovery
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Announcements, Cloud Sync & Recovery", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { showAnnouncementDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Campaign, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Send Customer Announcement")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { backupCreateLauncher.launch("hridoy_telecom_backup_${Formatters.currentDhakaDateKey()}.json") },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Backup, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Backup JSON")
                    }
                    OutlinedButton(
                        onClick = { backupRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Restore, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restore JSON")
                    }
                }
                OutlinedButton(onClick = { viewModel.checkSupabaseSync() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.CloudSync, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sync Cloud Now")
                }
                uiState.syncStatusInfo?.let { info ->
                    val ts = info.lastSyncedMillis?.let { "Last sync: ${Formatters.formatDhakaDateTime(it)} • " }.orEmpty()
                    Text("$ts${info.message}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

    if (showAddServiceDialog) {
        var name by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("pcs") }
        var price by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddServiceDialog = false },
            title = { Text("Add Quick Service") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Service Name") })
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (page/copy/pcs)") })
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Default Price (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = price.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank()) {
                        viewModel.saveService(null, name, unit, p, true)
                        showAddServiceDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddServiceDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAnnouncementDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var targetRanking by remember { mutableStateOf<CustomerRanking?>(null) }
        AlertDialog(
            onDismissRequest = { showAnnouncementDialog = false },
            title = { Text("Send Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message") })
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = targetRanking == null, onClick = { targetRanking = null }, label = { Text("All") })
                        CustomerRanking.entries.forEach { r ->
                            FilterChip(selected = targetRanking == r, onClick = { targetRanking = r }, label = { Text(r.name.replace("_", " ")) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        viewModel.sendAnnouncement(title, body, null, targetRanking)
                        showAnnouncementDialog = false
                    }
                }) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel") } }
        )
    }
}
