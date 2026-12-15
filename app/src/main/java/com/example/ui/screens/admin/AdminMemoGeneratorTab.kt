package com.example.ui.screens.admin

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.export.PdfReportGenerator
import com.example.core.export.ShareHelper
import com.example.core.util.Formatters
import com.example.domain.model.CustomerProfile
import com.example.domain.model.FridayWinnerRecord
import com.example.domain.model.MemoRecord
import com.example.domain.model.MemoStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.QuickService
import com.example.domain.model.ShopSettings
import com.example.domain.repository.MemoLineDraft
import com.example.ui.theme.DeepGreen
import com.example.ui.theme.DueRed
import com.example.ui.theme.DueRedContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldGreenDark
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OnDueRedContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WarmGoldContainer
import kotlin.math.max
import kotlin.math.min

private data class EditableLineRow(
    val serviceId: String? = null,
    val serviceName: String = "",
    val unit: String = "pcs",
    val quantityText: String = "1",
    val rateText: String = "0"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminMemoGeneratorTab(
    viewModel: AdminViewModel,
    customers: List<CustomerProfile>,
    services: List<QuickService>,
    memos: List<MemoRecord>,
    fridayWinners: List<FridayWinnerRecord>,
    settings: ShopSettings,
    uiState: AdminUiState
) {
    val context = LocalContext.current
    val editingMemo = remember(uiState.editingMemoId, memos) {
        memos.firstOrNull { it.internalId == uiState.editingMemoId }
    }

    var selectedCustomerId by remember(uiState.memoInitialCustomerId, editingMemo) {
        mutableStateOf(editingMemo?.customerId ?: uiState.memoInitialCustomerId ?: customers.firstOrNull()?.id.orEmpty())
    }
    var customerDropdownOpen by remember { mutableStateOf(false) }
    val lines = remember { mutableStateListOf(EditableLineRow()) }
    var manualDiscountText by remember { mutableStateOf("0") }
    var applyFridayDiscount by remember { mutableStateOf(false) }
    var loyaltyRedeemText by remember { mutableStateOf("0") }
    var initialPaidText by remember { mutableStateOf("0") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var notesText by remember { mutableStateOf("") }
    var cancelTargetMemo by remember { mutableStateOf<MemoRecord?>(null) }
    var cancelReason by remember { mutableStateOf("") }
    var historyTargetMemo by remember { mutableStateOf<MemoRecord?>(null) }

    LaunchedEffect(editingMemo) {
        if (editingMemo != null) {
            selectedCustomerId = editingMemo.customerId
            lines.clear()
            lines.addAll(
                editingMemo.items.map {
                    EditableLineRow(
                        serviceId = it.serviceId,
                        serviceName = it.serviceName,
                        unit = it.unit,
                        quantityText = it.quantity.toString(),
                        rateText = it.unitRate.toString()
                    )
                }
            )
            manualDiscountText = editingMemo.discount.toString()
            initialPaidText = editingMemo.paidAmount.toString()
            notesText = editingMemo.notes ?: ""
        }
    }

    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
    val todayKey = Formatters.currentDhakaDateKey()
    val todayWinner = fridayWinners.firstOrNull { it.fridayDateKey == todayKey }
    val isFridayEligible = Formatters.isDhakaFriday() &&
        settings.fridayPromoEnabled &&
        todayWinner != null &&
        todayWinner.customerId == selectedCustomerId &&
        !todayWinner.discountRedeemed

    val subtotal = lines.sumOf { row ->
        val q = row.quantityText.toIntOrNull() ?: 0
        val r = row.rateText.toDoubleOrNull() ?: 0.0
        max(0, q) * max(0.0, r)
    }
    val manualDiscount = manualDiscountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val firstLineAmount = lines.firstOrNull()?.let {
        (it.quantityText.toIntOrNull() ?: 0) * (it.rateText.toDoubleOrNull() ?: 0.0)
    } ?: 0.0
    val fridayDiscPreview = if (applyFridayDiscount && isFridayEligible) min(100.0, firstLineAmount * 0.5) else 0.0
    val redeemPts = loyaltyRedeemText.toIntOrNull()?.coerceAtLeast(0) ?: 0
    val loyaltyDiscPreview = if (
        redeemPts > 0 && settings.redemptionEnabled && selectedCustomer != null &&
        redeemPts >= settings.minRedemptionPoints && redeemPts <= min(settings.maxRedemptionPoints, selectedCustomer.loyaltyPoints)
    ) {
        (redeemPts.toDouble() / max(1, settings.loyaltyPointsPerRedemption)) * settings.loyaltyDiscountValue
    } else 0.0
    val grandTotal = max(0.0, subtotal - min(subtotal, manualDiscount + fridayDiscPreview + loyaltyDiscPreview))
    val initialPaid = min(grandTotal, initialPaidText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0)
    val duePreview = max(0.0, grandTotal - initialPaid)

    Column(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (editingMemo != null) "Edit Memo #${editingMemo.memoNumber}" else "Memo Generator",
                style = MaterialTheme.typography.headlineSmall
            )
            if (editingMemo != null) {
                TextButton(onClick = {
                    viewModel.clearMemoEditing()
                    lines.clear(); lines.add(EditableLineRow())
                }) {
                    Text("Cancel Edit")
                }
            }
        }

        if (customers.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WarmGoldContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Register or create a customer first before generating a memo.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = customerDropdownOpen,
                        onExpandedChange = { customerDropdownOpen = !customerDropdownOpen }
                    ) {
                        OutlinedTextField(
                            value = selectedCustomer?.let { "${it.fullName} (${it.customerCode})" } ?: "Select Customer",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Customer") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerDropdownOpen) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = customerDropdownOpen,
                            onDismissRequest = { customerDropdownOpen = false }
                        ) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.fullName} • ${c.customerCode} • ${c.mobileNumber}") },
                                    onClick = {
                                        selectedCustomerId = c.id
                                        customerDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Quick Service Picker Chips
                    if (services.any { it.isActive }) {
                        Text("Quick Services (Tap to add row)", style = MaterialTheme.typography.labelMedium, color = DeepGreen)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            services.filter { it.isActive }.forEach { svc ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        val blankIndex = lines.indexOfFirst { it.serviceName.isBlank() }
                                        val newRow = EditableLineRow(
                                            serviceId = svc.id,
                                            serviceName = svc.name,
                                            unit = svc.unit,
                                            quantityText = "1",
                                            rateText = svc.defaultPrice.toString()
                                        )
                                        if (blankIndex >= 0) lines[blankIndex] = newRow else lines.add(newRow)
                                    },
                                    label = { Text("${svc.name} (${Formatters.formatTaka(svc.defaultPrice)})") }
                                )
                            }
                        }
                    } else {
                        OutlinedButton(onClick = { viewModel.loadStandardServices() }) {
                            Text("Load Standard Telecom Services")
                        }
                    }

                    // Line items
                    lines.forEachIndexed { idx, row ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Item #${idx + 1}", style = MaterialTheme.typography.labelMedium)
                                    if (lines.size > 1) {
                                        IconButton(
                                            onClick = { lines.removeAt(idx) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Remove row", tint = DueRed)
                                        }
                                    }
                                }
                                OutlinedTextField(
                                    value = row.serviceName,
                                    onValueChange = { lines[idx] = row.copy(serviceName = it) },
                                    label = { Text("Service Description") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = row.quantityText,
                                        onValueChange = { lines[idx] = row.copy(quantityText = it.filter { ch -> ch.isDigit() }) },
                                        label = { Text("Qty") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = row.rateText,
                                        onValueChange = { lines[idx] = row.copy(rateText = it) },
                                        label = { Text("Rate (৳)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1.2f)
                                    )
                                    val rowTotal = (row.quantityText.toIntOrNull() ?: 0) * (row.rateText.toDoubleOrNull() ?: 0.0)
                                    Column(
                                        modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text("Total", style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            text = Formatters.formatTaka(rowTotal),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = DeepGreen
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { lines.add(EditableLineRow()) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Service Row")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = manualDiscountText,
                            onValueChange = { manualDiscountText = it },
                            label = { Text("Discount (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        if (editingMemo == null) {
                            OutlinedTextField(
                                value = initialPaidText,
                                onValueChange = { initialPaidText = it },
                                label = { Text("Paid Now (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (editingMemo == null && initialPaid > 0) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaymentMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = paymentMethod == method,
                                    onClick = { paymentMethod = method },
                                    label = { Text(method.name) }
                                )
                            }
                        }
                    }

                    if (isFridayEligible) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = applyFridayDiscount,
                                onCheckedChange = { applyFridayDiscount = it }
                            )
                            Text(
                                text = "Apply Friday Lucky 50% off (up to ৳100: -${Formatters.formatTaka(min(100.0, firstLineAmount * 0.5))})",
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldGreenDark
                            )
                        }
                    }

                    if (editingMemo == null && selectedCustomer != null && selectedCustomer.loyaltyPoints >= settings.minRedemptionPoints && settings.redemptionEnabled) {
                        OutlinedTextField(
                            value = loyaltyRedeemText,
                            onValueChange = { loyaltyRedeemText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Redeem Points (Avail: ${selectedCustomer.loyaltyPoints} pts)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = DeepGreen,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Subtotal", color = PureWhite.copy(alpha = 0.8f), style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatTaka(subtotal), fontFamily = JetBrainsMonoFamily, color = PureWhite)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Grand Total", color = PureWhite, fontWeight = FontWeight.Bold)
                                Text(Formatters.formatTaka(grandTotal), fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = EmeraldContainer)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Due Balance", color = PureWhite.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
                                Text(Formatters.formatTaka(duePreview), fontFamily = JetBrainsMonoFamily, color = PureWhite)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val drafts = lines.mapNotNull { row ->
                                val name = row.serviceName.trim()
                                val qty = row.quantityText.toIntOrNull() ?: 0
                                val rate = row.rateText.toDoubleOrNull() ?: 0.0
                                if (name.isEmpty() || qty <= 0) null
                                else MemoLineDraft(row.serviceId, name, row.unit, qty, rate)
                            }
                            if (drafts.isEmpty() || selectedCustomerId.isEmpty()) {
                                viewModel.showStatus("Select a customer and enter at least one valid service line.")
                            } else {
                                viewModel.saveMemo(
                                    editingId = editingMemo?.internalId,
                                    customerId = selectedCustomerId,
                                    lines = drafts,
                                    manualDiscount = manualDiscount,
                                    applyFridayDiscount = applyFridayDiscount,
                                    loyaltyPointsToRedeem = redeemPts,
                                    initialPaid = initialPaid,
                                    paymentMethod = paymentMethod,
                                    notes = notesText,
                                    onSaved = {
                                        lines.clear(); lines.add(EditableLineRow())
                                        manualDiscountText = "0"; initialPaidText = "0"; loyaltyRedeemText = "0"; notesText = ""; applyFridayDiscount = false
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(if (editingMemo != null) "Update Memo" else "Save Memo")
                    }
                }
            }
        }

        // Memo Management List
        Text("All Memos (${memos.size})", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = uiState.memoSearchQuery,
            onValueChange = viewModel::onMemoSearchChanged,
            label = { Text("Search by memo #, customer, mobile, or month") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ALL", "PAID", "PARTIAL_PAID", "UNPAID", "CANCELLED").forEach { status ->
                FilterChip(
                    selected = uiState.selectedMemoFilter == status,
                    onClick = { viewModel.onMemoFilterChanged(status) },
                    label = { Text(status.replace("_", " ")) }
                )
            }
        }

        val filteredMemos = memos.filter { m ->
            val matchesStatus = uiState.selectedMemoFilter == "ALL" || m.status.name == uiState.selectedMemoFilter
            val q = uiState.memoSearchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() || m.memoNumber.contains(q) ||
                m.customerName.lowercase().contains(q) || m.customerMobile.contains(q) || m.yearMonth.contains(q)
            matchesStatus && matchesQuery
        }

        if (filteredMemos.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.ReceiptLong, null, tint = DeepGreen)
                    Text("No memos matching your filter yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            filteredMemos.forEach { memo ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Memo #${memo.memoNumber} • ${memo.customerName}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${memo.customerCode} • ${Formatters.formatDhakaDateTime(memo.createdAtMillis)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total: ${Formatters.formatTaka(memo.grandTotal)}", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                            Text("Paid: ${Formatters.formatTaka(memo.paidAmount)}", fontFamily = JetBrainsMonoFamily, color = EmeraldGreenDark)
                            Text("Due: ${Formatters.formatTaka(memo.dueAmount)}", fontFamily = JetBrainsMonoFamily, color = if (memo.dueAmount > 0) DueRed else DeepGreen)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    val pdf = PdfReportGenerator.generateMemoPdf(context, memo, settings)
                                    viewModel.recordMemoPrinted(memo.internalId)
                                    ShareHelper.saveToDownloads(context, pdf)
                                        .onSuccess { saved ->
                                            viewModel.showStatus("Saved to ${saved.locationLabel}")
                                        }
                                        .onFailure { err ->
                                            viewModel.showStatus(err.localizedMessage ?: "Download failed.")
                                        }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = DeepGreen),
                                modifier = Modifier.testTag("admin_memo_download_${memo.memoNumber}")
                            ) {
                                Icon(Icons.Rounded.Download, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Download")
                            }
                            OutlinedButton(
                                onClick = {
                                    val pdf = PdfReportGenerator.generateMemoPdf(context, memo, settings)
                                    viewModel.recordMemoPrinted(memo.internalId)
                                    PdfReportGenerator.printPdfFile(context, pdf, "Memo_${memo.memoNumber}")
                                }
                            ) {
                                Icon(Icons.Rounded.Print, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Print")
                            }
                            OutlinedButton(
                                onClick = {
                                    val pdf = PdfReportGenerator.generateMemoPdf(context, memo, settings)
                                    viewModel.recordMemoPrinted(memo.internalId)
                                    ShareHelper.shareFile(context, pdf, "application/pdf", "Save or Share Memo #${memo.memoNumber}")
                                }
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("PDF")
                            }
                            OutlinedButton(
                                onClick = {
                                    val pdf = PdfReportGenerator.generateMemoPdf(context, memo, settings)
                                    ShareHelper.shareToWhatsAppOrChooser(
                                        context,
                                        pdf,
                                        "application/pdf",
                                        "Hridoy Telecom Memo #${memo.memoNumber} • Total: ${Formatters.formatTaka(memo.grandTotal)}, Due: ${Formatters.formatTaka(memo.dueAmount)}"
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.Share, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp")
                            }
                            OutlinedButton(onClick = { viewModel.duplicateMemo(memo.internalId) }) {
                                Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Duplicate")
                            }
                            if (memo.status != MemoStatus.CANCELLED) {
                                OutlinedButton(onClick = { viewModel.startEditingMemo(memo.internalId) }) {
                                    Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit")
                                }
                                OutlinedButton(
                                    onClick = { cancelTargetMemo = memo; cancelReason = "" },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DueRed)
                                ) {
                                    Icon(Icons.Rounded.Cancel, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cancel")
                                }
                            }
                            TextButton(onClick = { historyTargetMemo = memo }) {
                                Icon(Icons.Rounded.History, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("History")
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    cancelTargetMemo?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelTargetMemo = null },
            title = { Text("Cancel Memo #${target.memoNumber}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cancelled memos stay in history and any earned loyalty points will be reversed.")
                    OutlinedTextField(
                        value = cancelReason,
                        onValueChange = { cancelReason = it },
                        label = { Text("Cancellation reason") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelMemo(target.internalId, cancelReason)
                        cancelTargetMemo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DueRed)
                ) {
                    Text("Confirm Cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { cancelTargetMemo = null }) { Text("Keep") }
            }
        )
    }

    historyTargetMemo?.let { memo ->
        val history by viewModel.observeMemoHistory(memo.internalId).collectAsStateWithLifecycle(initialValue = emptyList())
        ModalBottomSheet(
            onDismissRequest = { historyTargetMemo = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Memo #${memo.memoNumber} History", style = MaterialTheme.typography.titleLarge)
                history.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${entry.action} • ${entry.actor}", style = MaterialTheme.typography.labelMedium, color = DeepGreen)
                            Text(entry.summary, style = MaterialTheme.typography.bodySmall)
                            Text(Formatters.formatDhakaDateTime(entry.createdAtMillis), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
