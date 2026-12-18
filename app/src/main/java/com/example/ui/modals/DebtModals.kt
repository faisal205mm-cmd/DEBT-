package com.example.ui.modals

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.DebtCategory
import com.example.data.local.DebtEntity
import com.example.data.local.PaymentType
import com.example.data.local.ReminderEntity
import com.example.ui.theme.DeepPink
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PinkBorderSubtle
import com.example.ui.theme.PinkTintContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftPinkSurface
import com.example.ui.util.FormatUtils
import java.util.Calendar
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DebtFormBottomSheet(
    existingDebt: DebtEntity?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long,
        creditorName: String,
        category: DebtCategory,
        principalAmount: Double,
        totalAmount: Double,
        paidAmount: Double,
        monthlyPayment: Double,
        totalInstallments: Int,
        paidInstallments: Int,
        interestRatePercent: Double,
        paymentType: PaymentType,
        dueDateMillis: Long,
        notes: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var creditorName by remember { mutableStateOf(existingDebt?.creditorName ?: "") }
    var category by remember { mutableStateOf(existingDebt?.categoryEnum ?: DebtCategory.PERSONAL) }
    var paymentType by remember { mutableStateOf(existingDebt?.paymentTypeEnum ?: PaymentType.ONE_TIME) }
    var receivedAmountText by remember {
        mutableStateOf(
            if (existingDebt != null && existingDebt.receivedAmount > 0.0) {
                formatEditableAmount(existingDebt.receivedAmount)
            } else {
                ""
            }
        )
    }
    var totalToPayText by remember {
        mutableStateOf(
            if (existingDebt != null && existingDebt.totalAmount > 0.0) {
                formatEditableAmount(existingDebt.totalAmount)
            } else {
                ""
            }
        )
    }
    var monthlyPaymentText by remember {
        mutableStateOf(if (existingDebt != null && existingDebt.monthlyPayment > 0.0) existingDebt.monthlyPayment.toLong().toString() else "")
    }
    var totalInstallmentsText by remember {
        mutableStateOf(if (existingDebt != null && existingDebt.totalInstallments > 0) existingDebt.totalInstallments.toString() else "")
    }
    var paidInstallmentsText by remember {
        mutableStateOf(if (existingDebt != null && existingDebt.paidInstallments > 0) existingDebt.paidInstallments.toString() else "")
    }
    var interestRateText by remember {
        mutableStateOf(if (existingDebt != null && existingDebt.interestRatePercent > 0.0) existingDebt.interestRatePercent.toString() else "")
    }
    var dueDateMillis by remember {
        mutableLongStateOf(
            existingDebt?.dueDateMillis ?: (System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L)
        )
    }
    var notes by remember { mutableStateOf(existingDebt?.notes ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingDebt == null) "Add New Debt" else "Edit Debt",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkBlack
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = DeepPink)
                }
            }

            PinkOutlinedField(
                value = creditorName,
                onValueChange = { creditorName = it; errorMessage = null },
                label = "Creditor / Lender Name *",
                testTag = "debt_form_creditor_input"
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelLarge,
                color = InkBlack
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DebtCategory.entries.forEach { item ->
                    DeepPinkOptionChip(
                        label = item.displayName,
                        selected = category == item,
                        onClick = { category = item },
                        testTag = "debt_form_cat_${item.name.lowercase()}"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PinkOutlinedField(
                    value = receivedAmountText,
                    onValueChange = { receivedAmountText = it; errorMessage = null },
                    label = "Received ($currencySymbol) *",
                    placeholder = "Principal",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    testTag = "debt_form_total_input"
                )
                PinkOutlinedField(
                    value = totalToPayText,
                    onValueChange = { totalToPayText = it; errorMessage = null },
                    label = "Paid ($currencySymbol)",
                    placeholder = "Total to pay",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    testTag = "debt_form_paid_input"
                )
            }

            if (existingDebt != null && existingDebt.paidAmount > 0.0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SoftPinkSurface,
                    border = BorderStroke(1.dp, PinkBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Already Paid: ${FormatUtils.formatCurrency(existingDebt.paidAmount, currencySymbol)} • Remaining: ${FormatUtils.formatCurrency(existingDebt.remainingAmount, currencySymbol)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeepPink,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Text(
                text = "Repayment Schedule",
                style = MaterialTheme.typography.labelLarge,
                color = InkBlack
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentType.entries.forEach { type ->
                    DeepPinkOptionChip(
                        label = type.displayName,
                        selected = paymentType == type,
                        onClick = { paymentType = type },
                        testTag = "debt_form_type_${type.name.lowercase()}"
                    )
                }
            }

            if (paymentType != PaymentType.ONE_TIME) {
                PinkOutlinedField(
                    value = monthlyPaymentText,
                    onValueChange = { monthlyPaymentText = it },
                    label = if (paymentType == PaymentType.MONTHLY) "Monthly Amount ($currencySymbol)" else "Installment Amount ($currencySymbol)",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "debt_form_monthly_input"
                )
            }

            if (paymentType == PaymentType.INSTALLMENT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PinkOutlinedField(
                        value = totalInstallmentsText,
                        onValueChange = { totalInstallmentsText = it },
                        label = "Total Installments",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                        testTag = "debt_form_total_inst_input"
                    )
                    PinkOutlinedField(
                        value = paidInstallmentsText,
                        onValueChange = { paidInstallmentsText = it },
                        label = "Paid Installments",
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                        testTag = "debt_form_paid_inst_input"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PinkOutlinedField(
                    value = interestRateText,
                    onValueChange = { interestRateText = it },
                    label = "Interest % (APR)",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    testTag = "debt_form_interest_input"
                )
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                        .testTag("debt_form_due_date_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = SoftPinkSurface,
                    border = BorderStroke(1.dp, PinkBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Due Date",
                            tint = DeepPink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Due Date", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Text(
                                text = FormatUtils.formatDate(dueDateMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = InkBlack
                            )
                        }
                    }
                }
            }

            PinkOutlinedField(
                value = notes,
                onValueChange = { notes = it },
                label = "Notes (optional)",
                testTag = "debt_form_notes_input"
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = DeepPink
                )
            }

            Button(
                onClick = {
                    val parsedReceived = receivedAmountText.toDoubleOrNull()
                    val parsedTotalToPay = if (totalToPayText.isBlank()) {
                        parsedReceived
                    } else {
                        totalToPayText.toDoubleOrNull()
                    }
                    if (creditorName.isBlank()) {
                        errorMessage = "Please enter the creditor or lender name."
                        return@Button
                    }
                    if (parsedReceived == null || parsedReceived <= 0.0) {
                        errorMessage = "Please enter a valid received amount greater than 0."
                        return@Button
                    }
                    if (parsedTotalToPay == null || parsedTotalToPay <= 0.0) {
                        errorMessage = "Please enter a valid total amount to pay greater than 0."
                        return@Button
                    }
                    val preservedPaid = (existingDebt?.paidAmount ?: 0.0).coerceIn(0.0, parsedTotalToPay)
                    onSave(
                        existingDebt?.id ?: 0L,
                        creditorName,
                        category,
                        parsedReceived,
                        parsedTotalToPay,
                        preservedPaid,
                        monthlyPaymentText.toDoubleOrNull() ?: 0.0,
                        totalInstallmentsText.toIntOrNull() ?: 0,
                        paidInstallmentsText.toIntOrNull() ?: 0,
                        interestRateText.toDoubleOrNull() ?: 0.0,
                        paymentType,
                        dueDateMillis,
                        notes
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("debt_form_save_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
            ) {
                Text(
                    text = if (existingDebt == null) "Save Debt" else "Update Debt",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showDatePicker) {
        PureWhiteDatePickerDialog(
            initialMillis = dueDateMillis,
            onConfirm = { picked ->
                dueDateMillis = picked
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MakePaymentBottomSheet(
    debts: List<DebtEntity>,
    preselectedDebtId: Long?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onAddDebtInstead: () -> Unit,
    onConfirmPayment: (debtId: Long, amount: Double, note: String) -> Unit
) {
    val activeDebts = remember(debts) { debts.filter { !it.isSettled } }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedDebtId by remember(preselectedDebtId, activeDebts) {
        mutableLongStateOf(
            preselectedDebtId?.takeIf { id -> activeDebts.any { it.id == id } }
                ?: activeDebts.firstOrNull()?.id
                ?: 0L
        )
    }
    val selectedDebt = activeDebts.firstOrNull { it.id == selectedDebtId }
    var amountText by remember(selectedDebtId) {
        mutableStateOf(
            selectedDebt?.let {
                val suggested = if (it.monthlyPayment > 0.0) it.monthlyPayment.coerceAtMost(it.remainingAmount) else it.remainingAmount
                suggested.roundToLong().toString()
            } ?: ""
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Make Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkBlack
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = DeepPink)
                }
            }

            if (activeDebts.isEmpty()) {
                Text(
                    text = "You have no active unpaid debts right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
                Button(
                    onClick = {
                        onDismiss()
                        onAddDebtInstead()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
                ) {
                    Text("Add New Debt")
                }
            } else {
                Text(
                    text = "Select Debt",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkBlack
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeDebts.forEach { debt ->
                        DeepPinkOptionChip(
                            label = "${debt.creditorName} (${FormatUtils.formatCurrency(debt.remainingAmount, currencySymbol)})",
                            selected = debt.id == selectedDebtId,
                            onClick = {
                                selectedDebtId = debt.id
                                val suggested = if (debt.monthlyPayment > 0.0) {
                                    debt.monthlyPayment.coerceAtMost(debt.remainingAmount)
                                } else {
                                    debt.remainingAmount
                                }
                                amountText = suggested.roundToLong().toString()
                                errorMessage = null
                            },
                            testTag = "payment_select_debt_${debt.id}"
                        )
                    }
                }

                if (selectedDebt != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (selectedDebt.monthlyPayment > 0.0) {
                            val installment = selectedDebt.monthlyPayment.coerceAtMost(selectedDebt.remainingAmount)
                            DeepPinkOptionChip(
                                label = "Installment (${FormatUtils.formatCurrency(installment, currencySymbol)})",
                                selected = false,
                                onClick = { amountText = installment.roundToLong().toString() },
                                testTag = "payment_quick_installment"
                            )
                        }
                        DeepPinkOptionChip(
                            label = "Full (${FormatUtils.formatCurrency(selectedDebt.remainingAmount, currencySymbol)})",
                            selected = false,
                            onClick = { amountText = selectedDebt.remainingAmount.roundToLong().toString() },
                            testTag = "payment_quick_full"
                        )
                    }
                }

                PinkOutlinedField(
                    value = amountText,
                    onValueChange = { amountText = it; errorMessage = null },
                    label = "Payment Amount ($currencySymbol)",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "payment_amount_input"
                )

                if (errorMessage != null) {
                    Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = DeepPink)
                }

                Button(
                    onClick = {
                        val target = selectedDebt
                        val parsedAmount = amountText.toDoubleOrNull()
                        if (target == null) {
                            errorMessage = "Please select a debt."
                            return@Button
                        }
                        if (parsedAmount == null || parsedAmount <= 0.0) {
                            errorMessage = "Enter a valid payment amount greater than 0."
                            return@Button
                        }
                        onConfirmPayment(target.id, parsedAmount, "")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("payment_confirm_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
                ) {
                    Text(
                        text = "Confirm Payment",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReversePaymentBottomSheet(
    debt: DebtEntity,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onConfirmReverse: (debtId: Long, amount: Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember(debt.id, debt.paidAmount) {
        val suggested = if (debt.monthlyPayment > 0.0) {
            debt.monthlyPayment.coerceAtMost(debt.paidAmount)
        } else {
            debt.paidAmount
        }
        mutableStateOf(suggested.roundToLong().toString())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Reverse Payment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkBlack
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = DeepPink)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftPinkSurface,
                border = BorderStroke(1.dp, PinkBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = debt.creditorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkBlack
                        )
                        Text(
                            text = "Paid So Far: ${FormatUtils.formatCurrency(debt.paidAmount, currencySymbol)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = DeepPink
                        )
                    }
                    Text(
                        text = "Remaining: ${FormatUtils.formatCurrency(debt.remainingAmount, currencySymbol)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (debt.monthlyPayment > 0.0) {
                    val installment = debt.monthlyPayment.coerceAtMost(debt.paidAmount)
                    DeepPinkOptionChip(
                        label = "Installment (${FormatUtils.formatCurrency(installment, currencySymbol)})",
                        selected = false,
                        onClick = {
                            amountText = installment.roundToLong().toString()
                            errorMessage = null
                        },
                        testTag = "reverse_quick_installment"
                    )
                }
                DeepPinkOptionChip(
                    label = "Full Paid (${FormatUtils.formatCurrency(debt.paidAmount, currencySymbol)})",
                    selected = false,
                    onClick = {
                        amountText = debt.paidAmount.roundToLong().toString()
                        errorMessage = null
                    },
                    testTag = "reverse_quick_full"
                )
            }

            PinkOutlinedField(
                value = amountText,
                onValueChange = { amountText = it; errorMessage = null },
                label = "Reverse Amount ($currencySymbol)",
                keyboardType = KeyboardType.Decimal,
                testTag = "reverse_amount_input"
            )

            if (errorMessage != null) {
                Text(text = errorMessage!!, style = MaterialTheme.typography.bodySmall, color = DeepPink)
            }

            Button(
                onClick = {
                    val parsedAmount = amountText.toDoubleOrNull()
                    if (parsedAmount == null || parsedAmount <= 0.0) {
                        errorMessage = "Enter a valid reverse amount greater than 0."
                        return@Button
                    }
                    if (parsedAmount > debt.paidAmount + 0.005) {
                        errorMessage = "Reverse amount cannot exceed paid amount (${FormatUtils.formatCurrency(debt.paidAmount, currencySymbol)})."
                        return@Button
                    }
                    onConfirmReverse(debt.id, parsedAmount)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("reverse_confirm_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
            ) {
                Text(
                    text = "Confirm Reverse",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditPlanBottomSheet(
    currentMonthlyTarget: Double,
    currentTargetDateMillis: Long?,
    suggestedMonthlySum: Double,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSavePlan: (monthlyTarget: Double, targetDateMillis: Long?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var monthlyText by remember {
        mutableStateOf(if (currentMonthlyTarget > 0.0) currentMonthlyTarget.roundToLong().toString() else "")
    }
    var targetDateMillis by remember { mutableStateOf(currentTargetDateMillis) }
    var showDatePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Edit Repayment Plan",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkBlack
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = DeepPink)
                }
            }

            PinkOutlinedField(
                value = monthlyText,
                onValueChange = { monthlyText = it },
                label = "Monthly Payment Target ($currencySymbol)",
                keyboardType = KeyboardType.Decimal,
                testTag = "edit_plan_monthly_input"
            )

            if (suggestedMonthlySum > 0.0) {
                DeepPinkOptionChip(
                    label = "Use Scheduled Sum (${FormatUtils.formatCurrency(suggestedMonthlySum, currencySymbol)}/mo)",
                    selected = false,
                    onClick = { monthlyText = suggestedMonthlySum.roundToLong().toString() },
                    testTag = "edit_plan_use_suggested"
                )
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePicker = true }
                    .testTag("edit_plan_date_button"),
                shape = RoundedCornerShape(14.dp),
                color = SoftPinkSurface,
                border = BorderStroke(1.dp, PinkBorderSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = DeepPink)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Target Debt-Free Date", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        Text(
                            text = if (targetDateMillis != null) FormatUtils.formatDate(targetDateMillis) else "Auto-calculated from monthly target",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = InkBlack
                        )
                    }
                    if (targetDateMillis != null) {
                        TextButton(onClick = { targetDateMillis = null }) {
                            Text("Auto", color = DeepPink)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val monthly = monthlyText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    onSavePlan(monthly, targetDateMillis)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("edit_plan_save_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
            ) {
                Text(
                    text = "Save Plan",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }

    if (showDatePicker) {
        PureWhiteDatePickerDialog(
            initialMillis = targetDateMillis ?: (System.currentTimeMillis() + 90L * 24L * 60L * 60L * 1000L),
            onConfirm = { picked ->
                targetDateMillis = picked
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderBottomSheet(
    debts: List<DebtEntity>,
    reminders: List<ReminderEntity>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSaveReminder: (title: String, debtId: Long?, amount: Double, triggerAtMillis: Long) -> Unit,
    onToggleReminder: (ReminderEntity, Boolean) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var selectedDebtId by remember { mutableStateOf<Long?>(null) }
    var amountText by remember { mutableStateOf("") }

    val defaultCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
    }
    var selectedDateMillis by remember { mutableLongStateOf(defaultCal.timeInMillis) }
    var selectedHour by remember { mutableIntStateOf(defaultCal.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(defaultCal.get(Calendar.MINUTE)) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var pendingSaveAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        pendingSaveAction?.invoke()
        pendingSaveAction = null
    }

    fun combinedTriggerMillis(): Long {
        val dateCal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
        dateCal.set(Calendar.HOUR_OF_DAY, selectedHour)
        dateCal.set(Calendar.MINUTE, selectedMinute)
        dateCal.set(Calendar.SECOND, 0)
        return dateCal.timeInMillis
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PureWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Payment Reminders",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkBlack
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = DeepPink)
                }
            }

            if (debts.any { !it.isSettled }) {
                Text("Link to Debt (optional)", style = MaterialTheme.typography.labelLarge, color = InkBlack)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    debts.filter { !it.isSettled }.forEach { debt ->
                        DeepPinkOptionChip(
                            label = debt.creditorName,
                            selected = selectedDebtId == debt.id,
                            onClick = {
                                if (selectedDebtId == debt.id) {
                                    selectedDebtId = null
                                } else {
                                    selectedDebtId = debt.id
                                    if (title.isBlank()) title = "Pay ${debt.creditorName}"
                                    val suggested = if (debt.monthlyPayment > 0.0) debt.monthlyPayment else debt.remainingAmount
                                    amountText = suggested.roundToLong().toString()
                                }
                            },
                            testTag = "reminder_debt_chip_${debt.id}"
                        )
                    }
                }
            }

            PinkOutlinedField(
                value = title,
                onValueChange = { title = it; errorMessage = null },
                label = "Reminder Title *",
                testTag = "reminder_title_input"
            )

            PinkOutlinedField(
                value = amountText,
                onValueChange = { amountText = it },
                label = "Amount ($currencySymbol, optional)",
                keyboardType = KeyboardType.Decimal,
                testTag = "reminder_amount_input"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PinkBorderSubtle)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = DeepPink, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(FormatUtils.formatDate(selectedDateMillis), color = InkBlack)
                }
                OutlinedButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PinkBorderSubtle)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = DeepPink, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(String.format("%02d:%02d", selectedHour, selectedMinute), color = InkBlack)
                }
            }

            if (errorMessage != null) {
                Text(errorMessage!!, style = MaterialTheme.typography.bodySmall, color = DeepPink)
            }

            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMessage = "Please enter a reminder title."
                        return@Button
                    }
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    val triggerAt = combinedTriggerMillis()
                    val saveBlock = {
                        onSaveReminder(title, selectedDebtId, amount, triggerAt)
                        title = ""
                        amountText = ""
                        selectedDebtId = null
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        pendingSaveAction = saveBlock
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        saveBlock()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("reminder_save_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Schedule Reminder", style = MaterialTheme.typography.labelLarge)
            }

            if (reminders.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text("Scheduled Reminders", style = MaterialTheme.typography.titleSmall, color = InkBlack)
                reminders.forEach { reminder ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SoftPinkSurface,
                        border = BorderStroke(1.dp, PinkBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reminder.title, style = MaterialTheme.typography.titleSmall, color = InkBlack)
                                Text(
                                    text = FormatUtils.formatDateTime(reminder.triggerAtMillis) +
                                        if (reminder.amount > 0.0) " • ${FormatUtils.formatCurrency(reminder.amount, currencySymbol)}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            Switch(
                                checked = reminder.enabled,
                                onCheckedChange = { onToggleReminder(reminder, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PureWhite,
                                    checkedTrackColor = DeepPink,
                                    uncheckedThumbColor = DeepPink,
                                    uncheckedTrackColor = PureWhite,
                                    uncheckedBorderColor = PinkBorderSubtle
                                )
                            )
                            IconButton(onClick = { onDeleteReminder(reminder) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete reminder", tint = DeepPink)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        PureWhiteDatePickerDialog(
            initialMillis = selectedDateMillis,
            onConfirm = {
                selectedDateMillis = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = false
        )
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = PureWhite,
            confirmButton = {
                TextButton(onClick = {
                    selectedHour = timeState.hour
                    selectedMinute = timeState.minute
                    showTimePicker = false
                }) {
                    Text("Set", color = DeepPink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = InkMuted)
                }
            },
            text = {
                TimePicker(
                    state = timeState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = SoftPinkSurface,
                        selectorColor = DeepPink,
                        containerColor = PureWhite,
                        timeSelectorSelectedContainerColor = DeepPink,
                        timeSelectorSelectedContentColor = PureWhite,
                        timeSelectorUnselectedContainerColor = SoftPinkSurface,
                        timeSelectorUnselectedContentColor = InkBlack,
                        periodSelectorSelectedContainerColor = DeepPink,
                        periodSelectorSelectedContentColor = PureWhite
                    )
                )
            }
        )
    }
}

@Composable
fun DeepPinkOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String = ""
) {
    Surface(
        modifier = Modifier
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) DeepPink else PureWhite,
        border = BorderStroke(1.dp, if (selected) DeepPink else PinkBorderSubtle)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) PureWhite else InkBlack,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun PinkOutlinedField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    testTag: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = InkMuted) }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DeepPink,
            unfocusedBorderColor = PinkBorderSubtle,
            focusedLabelColor = DeepPink,
            unfocusedLabelColor = InkMuted,
            cursorColor = DeepPink,
            focusedContainerColor = PureWhite,
            unfocusedContainerColor = PureWhite
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    )
}

private fun formatEditableAmount(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PureWhiteDatePickerDialog(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        colors = DatePickerDefaults.colors(containerColor = PureWhite),
        confirmButton = {
            TextButton(onClick = {
                onConfirm(datePickerState.selectedDateMillis ?: initialMillis)
            }) {
                Text("Select", color = DeepPink, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = PureWhite,
                selectedDayContainerColor = DeepPink,
                selectedDayContentColor = PureWhite,
                todayDateBorderColor = DeepPink,
                todayContentColor = DeepPink,
                selectedYearContainerColor = DeepPink,
                selectedYearContentColor = PureWhite
            )
        )
    }
}
