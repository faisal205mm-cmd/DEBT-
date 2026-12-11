package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DebtCategory
import com.example.data.local.DebtEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.RepaymentStrategy
import com.example.ui.components.DonutProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.categoryIcon
import com.example.ui.modals.DeepPinkOptionChip
import com.example.ui.modals.PinkOutlinedField
import com.example.ui.theme.DeepPink
import com.example.ui.theme.DeepPinkTrack
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PinkBorderSubtle
import com.example.ui.theme.PinkTintContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftPinkSurface
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.DebtDashboardUiState
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {}
) {
    Column(modifier = Modifier.background(PureWhite)) {
        TopAppBar(
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = InkBlack
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("subscreen_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = DeepPink
                    )
                }
            },
            actions = { actions() },
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(containerColor = PureWhite)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(PinkBorderSubtle.copy(alpha = 0.5f))
        )
    }
}

@Composable
fun DebtDetailScreen(
    debt: DebtEntity?,
    payments: List<PaymentEntity>,
    currencySymbol: String,
    onBack: () -> Unit,
    onEdit: (DebtEntity) -> Unit,
    onMakePayment: (DebtEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    BackHandler(onBack = onBack)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        SubScreenTopBar(
            title = debt?.creditorName ?: "Debt Details",
            onBack = onBack,
            actions = {
                if (debt != null) {
                    IconButton(onClick = { onEdit(debt) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit Debt", tint = DeepPink)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = DeepPink)
                    }
                }
            }
        )

        if (debt == null) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                EmptyStateCard(
                    icon = Icons.Rounded.Payments,
                    title = "Debt not found",
                    body = "This debt may have been removed."
                )
            }
        } else {
            val pct = (debt.paidFraction * 100f).roundToInt().coerceIn(0, 100)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SoftPinkSurface,
                        border = BorderStroke(1.dp, PinkBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(DeepPink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(debt.categoryEnum),
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(debt.categoryEnum.displayName, style = MaterialTheme.typography.labelMedium, color = DeepPink)
                                    Text(
                                        text = FormatUtils.formatCurrency(debt.remainingAmount, currencySymbol),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = InkBlack
                                    )
                                    Text(
                                        text = "Remaining of ${FormatUtils.formatCurrency(debt.totalAmount, currencySymbol)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted
                                    )
                                }
                                DonutProgressRing(
                                    percentage = pct,
                                    size = 70.dp,
                                    strokeWidth = 8.dp
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                DetailMetaPill("Schedule", debt.paymentTypeEnum.displayName, Modifier.weight(1f))
                                DetailMetaPill("Due Date", FormatUtils.formatDate(debt.dueDateMillis), Modifier.weight(1f))
                            }
                            if (debt.monthlyPayment > 0.0 || debt.interestRatePercent > 0.0 || debt.totalInstallments > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (debt.monthlyPayment > 0.0) {
                                        DetailMetaPill("Installment", FormatUtils.formatCurrency(debt.monthlyPayment, currencySymbol), Modifier.weight(1f))
                                    }
                                    if (debt.totalInstallments > 0) {
                                        DetailMetaPill("Installments Left", "${debt.remainingInstallments} / ${debt.totalInstallments}", Modifier.weight(1f))
                                    }
                                    if (debt.interestRatePercent > 0.0) {
                                        DetailMetaPill("Interest APR", "${debt.interestRatePercent}%", Modifier.weight(1f))
                                    }
                                }
                            }
                            if (debt.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Notes: ${debt.notes}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                            }
                        }
                    }
                }

                if (!debt.isSettled) {
                    item {
                        Button(
                            onClick = { onMakePayment(debt) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("debt_detail_pay_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
                        ) {
                            Icon(Icons.Rounded.Payments, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Make a Payment", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                item {
                    Text("Payment History", style = MaterialTheme.typography.titleMedium, color = InkBlack)
                }

                if (payments.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.Payments,
                            title = "No payments logged yet",
                            body = "Record a payment above to track progress on this debt."
                        )
                    }
                } else {
                    items(payments, key = { it.id }) { payment ->
                        PaymentHistoryRow(payment = payment, currencySymbol = currencySymbol)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && debt != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = PureWhite,
            title = { Text("Delete Debt?", color = InkBlack) },
            text = { Text("Remove ${debt.creditorName} and its payment history?", color = InkMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(debt.id)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun DetailMetaPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, PinkBorderSubtle)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
            Text(value, style = MaterialTheme.typography.labelLarge, color = InkBlack)
        }
    }
}

@Composable
fun PaymentHistoryRow(payment: PaymentEntity, currencySymbol: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, PinkBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(PinkTintContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DeepPink, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(payment.creditorName, style = MaterialTheme.typography.titleSmall, color = InkBlack)
                Text(
                    text = FormatUtils.formatDate(payment.paidAtMillis) + if (payment.note.isNotBlank()) " • ${payment.note}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            Text(
                text = FormatUtils.formatCurrency(payment.amount, currencySymbol),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = DeepPink
            )
        }
    }
}

@Composable
fun ProgressReportScreen(
    uiState: DebtDashboardUiState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val currency = uiState.planSettings.currencySymbol

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        SubScreenTopBar(title = stringResource(R.string.tool_progress_report), onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SoftPinkSurface,
                    border = BorderStroke(1.dp, PinkBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DonutProgressRing(
                            percentage = uiState.paidPercentage,
                            centerSubtitle = "Paid",
                            size = 104.dp,
                            strokeWidth = 12.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Total Original", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Text(FormatUtils.formatCurrency(uiState.totalOriginalDebt, currency), style = MaterialTheme.typography.titleMedium, color = InkBlack)
                            Text("Paid: ${FormatUtils.formatCurrency(uiState.paidSoFar, currency)}", style = MaterialTheme.typography.bodySmall, color = DeepPink)
                            Text("Remaining: ${FormatUtils.formatCurrency(uiState.remainingDebt, currency)}", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                }
            }

            item {
                Text("Breakdown by Category", style = MaterialTheme.typography.titleMedium, color = InkBlack)
            }

            if (uiState.debts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.BarChart,
                        title = "No debt data yet",
                        body = "Add debts and log payments to see category analytics."
                    )
                }
            } else {
                items(DebtCategory.entries) { category ->
                    val categoryDebts = uiState.debts.filter { it.categoryEnum == category }
                    val catTotal = categoryDebts.sumOf { it.totalAmount }
                    val catRemaining = categoryDebts.sumOf { it.remainingAmount }
                    if (catTotal > 0.0) {
                        val catPaidRatio = ((catTotal - catRemaining) / catTotal).toFloat().coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PureWhite,
                            border = BorderStroke(1.dp, PinkBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${category.displayName} (${categoryDebts.size})", style = MaterialTheme.typography.titleSmall, color = InkBlack)
                                    Text(
                                        text = "${FormatUtils.formatCurrency(catRemaining, currency)} left",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = DeepPink
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { catPaidRatio },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                    color = DeepPink,
                                    trackColor = DeepPinkTrack,
                                    strokeCap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Recent Payments (${uiState.payments.size})", style = MaterialTheme.typography.titleMedium, color = InkBlack)
            }

            if (uiState.payments.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Payments,
                        title = "No payment history",
                        body = "Logged payments will appear here chronologically."
                    )
                }
            } else {
                items(uiState.payments, key = { it.id }) { payment ->
                    PaymentHistoryRow(payment = payment, currencySymbol = currency)
                }
            }
        }
    }
}

@Composable
fun DebtCalculatorScreen(
    uiState: DebtDashboardUiState,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val currency = uiState.planSettings.currencySymbol
    var principalText by remember { mutableStateOf(if (uiState.remainingDebt > 0.0) uiState.remainingDebt.roundToLong().toString() else "") }
    var aprText by remember { mutableStateOf("0") }
    var monthlyText by remember { mutableStateOf(if (uiState.effectiveMonthlyTarget > 0.0) uiState.effectiveMonthlyTarget.roundToLong().toString() else "") }

    val principal = principalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val apr = aprText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val monthly = monthlyText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0

    val result = remember(principal, apr, monthly) {
        simulatePayoff(principal, apr, monthly)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        SubScreenTopBar(title = stringResource(R.string.tool_debt_calculator), onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.remainingDebt > 0.0) {
                item {
                    DeepPinkOptionChip(
                        label = "Load My Active Debt (${FormatUtils.formatCurrency(uiState.remainingDebt, currency)})",
                        selected = false,
                        onClick = {
                            principalText = uiState.remainingDebt.roundToLong().toString()
                            if (uiState.effectiveMonthlyTarget > 0.0) {
                                monthlyText = uiState.effectiveMonthlyTarget.roundToLong().toString()
                            }
                        }
                    )
                }
            }

            item {
                PinkOutlinedField(
                    value = principalText,
                    onValueChange = { principalText = it },
                    label = "Debt Balance ($currency)",
                    keyboardType = KeyboardType.Decimal,
                    testTag = "calc_principal_input"
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PinkOutlinedField(
                        value = aprText,
                        onValueChange = { aprText = it },
                        label = "Annual Interest %",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                        testTag = "calc_apr_input"
                    )
                    PinkOutlinedField(
                        value = monthlyText,
                        onValueChange = { monthlyText = it },
                        label = "Monthly Payment ($currency)",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.weight(1f),
                        testTag = "calc_monthly_input"
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SoftPinkSurface,
                    border = BorderStroke(1.dp, PinkBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = DeepPink)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Projected Payoff", style = MaterialTheme.typography.titleMedium, color = InkBlack)
                        }

                        if (principal <= 0.0 || monthly <= 0.0) {
                            Text(
                                text = "Enter a balance and monthly payment to calculate your payoff timeline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        } else if (result.exceedsMaxMonths) {
                            Text(
                                text = "Monthly payment is too low to cover monthly interest. Increase your monthly payment.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = DeepPink
                            )
                        } else {
                            val targetCal = Calendar.getInstance().apply { add(Calendar.MONTH, result.months) }
                            CalcResultRow("Estimated Payoff", "${result.months} Month(s)")
                            CalcResultRow("Debt-Free Date", FormatUtils.formatDate(targetCal.timeInMillis))
                            CalcResultRow("Total Interest", FormatUtils.formatCurrency(result.totalInterest, currency))
                            CalcResultRow("Total Repayment", FormatUtils.formatCurrency(principal + result.totalInterest, currency))
                        }
                    }
                }
            }
        }
    }
}

private data class PayoffSimulation(
    val months: Int,
    val totalInterest: Double,
    val exceedsMaxMonths: Boolean
)

private fun simulatePayoff(principal: Double, aprPercent: Double, monthlyPayment: Double): PayoffSimulation {
    if (principal <= 0.0 || monthlyPayment <= 0.0) return PayoffSimulation(0, 0.0, false)
    val monthlyRate = (aprPercent / 100.0) / 12.0
    if (monthlyRate <= 0.0) {
        val months = ceil(principal / monthlyPayment).toInt().coerceAtLeast(1)
        return PayoffSimulation(months, 0.0, false)
    }
    var balance = principal
    var totalInterest = 0.0
    var months = 0
    while (balance > 0.005 && months < 600) {
        val interest = balance * monthlyRate
        if (monthlyPayment <= interest) {
            return PayoffSimulation(0, 0.0, true)
        }
        totalInterest += interest
        balance = (balance + interest - monthlyPayment).coerceAtLeast(0.0)
        months++
    }
    return PayoffSimulation(months, totalInterest, balance > 0.005)
}

@Composable
private fun CalcResultRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = InkMuted)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = DeepPink)
    }
}

@Composable
fun RepaymentStrategyScreen(
    uiState: DebtDashboardUiState,
    onSelectStrategy: (RepaymentStrategy) -> Unit,
    onSelectDebt: (DebtEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val currency = uiState.planSettings.currencySymbol
    val activeDebts = uiState.debts.filter { !it.isSettled }
    val orderedDebts = remember(activeDebts, uiState.planSettings.strategy) {
        when (uiState.planSettings.strategy) {
            RepaymentStrategy.AVALANCHE -> activeDebts.sortedWith(
                compareByDescending<DebtEntity> { it.interestRatePercent }.thenBy { it.remainingAmount }
            )
            RepaymentStrategy.SNOWBALL -> activeDebts.sortedBy { it.remainingAmount }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        SubScreenTopBar(title = stringResource(R.string.tool_repayment_strategy), onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Choose Strategy", style = MaterialTheme.typography.titleMedium, color = InkBlack)
            }

            items(RepaymentStrategy.entries) { strategy ->
                val selected = uiState.planSettings.strategy == strategy
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectStrategy(strategy) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) DeepPink else PureWhite,
                    border = BorderStroke(1.dp, if (selected) DeepPink else PinkBorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = strategy.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (selected) PureWhite else InkBlack
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strategy.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (selected) PureWhite.copy(alpha = 0.88f) else InkMuted
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("Recommended Payoff Order", style = MaterialTheme.typography.titleMedium, color = InkBlack)
            }

            if (orderedDebts.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.TrendingUp,
                        title = "No active debts",
                        body = "Add debts to generate your prioritized repayment queue."
                    )
                }
            } else {
                itemsIndexed(orderedDebts, key = { _, item -> item.id }) { index, debt ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectDebt(debt) },
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, PinkBorderSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(DeepPink),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("#${index + 1}", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(debt.creditorName, style = MaterialTheme.typography.titleSmall, color = InkBlack)
                                Text(
                                    text = "${FormatUtils.formatCurrency(debt.remainingAmount, currency)} • ${debt.interestRatePercent}% APR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            Text("Focus", style = MaterialTheme.typography.labelMedium, color = DeepPink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InstallmentCalendarScreen(
    uiState: DebtDashboardUiState,
    onPayDebt: (DebtEntity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val currency = uiState.planSettings.currencySymbol
    val now = System.currentTimeMillis()
    val upcoming = uiState.upcomingDebts

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        SubScreenTopBar(title = stringResource(R.string.tool_installment_calendar), onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (upcoming.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "Schedule is clear",
                        body = "Add debts with due dates to track upcoming installments here."
                    )
                }
            } else {
                items(upcoming, key = { it.id }) { debt ->
                    val overdue = debt.isOverdue(now)
                    val dueAmt = if (debt.monthlyPayment > 0.0) {
                        debt.monthlyPayment.coerceAtMost(debt.remainingAmount)
                    } else {
                        debt.remainingAmount
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (overdue) SoftPinkSurface else PureWhite,
                        border = BorderStroke(1.dp, if (overdue) DeepPink else PinkBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = FormatUtils.formatDate(debt.dueDateMillis) + if (overdue) " • Overdue" else "",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DeepPink
                                )
                                Text(debt.creditorName, style = MaterialTheme.typography.titleMedium, color = InkBlack)
                                Text(
                                    text = "Due: ${FormatUtils.formatCurrency(dueAmt, currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            Button(
                                onClick = { onPayDebt(debt) },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
                            ) {
                                Text("Pay")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: DebtDashboardUiState,
    onSelectCurrency: (String) -> Unit,
    onSaveGeminiApiKey: (String) -> Unit,
    onResetAll: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var showResetConfirm by remember { mutableStateOf(false) }
    var apiKeyDraft by remember { mutableStateOf(uiState.planSettings.geminiApiKey) }
    var apiKeyVisible by remember { mutableStateOf(false) }
    var savedBannerText by remember { mutableStateOf<String?>(null) }
    val currencies = listOf("৳", "$", "€", "£", "₹")

    LaunchedEffect(uiState.planSettings.geminiApiKey) {
        apiKeyDraft = uiState.planSettings.geminiApiKey
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .imePadding()
    ) {
        SubScreenTopBar(title = "Settings", onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(PureWhite),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                val hasSavedKey = uiState.planSettings.geminiApiKey.isNotBlank()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, PinkBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(PinkTintContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Key,
                                        contentDescription = null,
                                        tint = DeepPink,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Gemini API Key",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkBlack
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (hasSavedKey) DeepPink else SoftPinkSurface,
                                border = if (hasSavedKey) null else BorderStroke(1.dp, PinkBorderSubtle)
                            ) {
                                Text(
                                    text = if (hasSavedKey) "Active" else "Optional",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (hasSavedKey) PureWhite else DeepPink,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "আপনার নিজের Google AI Studio Gemini API Key এখানে সেভ করলে সরাসরি আপনার ফোনেই AI চ্যাট কাজ করবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )

                        OutlinedTextField(
                            value = apiKeyDraft,
                            onValueChange = {
                                apiKeyDraft = it
                                savedBannerText = null
                            },
                            placeholder = {
                                Text(
                                    text = "AIzaSy... (Gemini API Key লিখুন)",
                                    color = InkMuted
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = InkBlack),
                            singleLine = true,
                            visualTransformation = if (apiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(
                                    onClick = { apiKeyVisible = !apiKeyVisible },
                                    modifier = Modifier.testTag("settings_toggle_api_key_visibility")
                                ) {
                                    Icon(
                                        imageVector = if (apiKeyVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = if (apiKeyVisible) "Hide API key" else "Show API key",
                                        tint = DeepPink
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = InkBlack,
                                unfocusedTextColor = InkBlack,
                                focusedBorderColor = DeepPink,
                                unfocusedBorderColor = PinkBorderSubtle,
                                cursorColor = DeepPink,
                                focusedContainerColor = PureWhite,
                                unfocusedContainerColor = PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_gemini_api_key_input")
                        )

                        if (savedBannerText != null) {
                            Text(
                                text = savedBannerText.orEmpty(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = DeepPink
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val trimmed = apiKeyDraft.trim()
                                    onSaveGeminiApiKey(trimmed)
                                    savedBannerText = if (trimmed.isNotEmpty()) {
                                        "Gemini API Key সেভ হয়েছে!"
                                    } else {
                                        "Gemini API Key মুছে ফেলা হয়েছে।"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DeepPink,
                                    contentColor = PureWhite
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_save_api_key_button")
                            ) {
                                Text("Save Key")
                            }

                            if (hasSavedKey || apiKeyDraft.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        apiKeyDraft = ""
                                        onSaveGeminiApiKey("")
                                        savedBannerText = "Gemini API Key মুছে ফেলা হয়েছে।"
                                    },
                                    border = BorderStroke(1.dp, DeepPink),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("settings_clear_api_key_button")
                                ) {
                                    Text("Clear", color = DeepPink)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, PinkBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Currency Symbol", style = MaterialTheme.typography.titleMedium, color = InkBlack)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            currencies.forEach { symbol ->
                                DeepPinkOptionChip(
                                    label = symbol,
                                    selected = uiState.planSettings.currencySymbol == symbol,
                                    onClick = { onSelectCurrency(symbol) },
                                    testTag = "settings_currency_$symbol"
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SoftPinkSurface,
                    border = BorderStroke(1.dp, PinkBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Data Management", style = MaterialTheme.typography.titleMedium, color = InkBlack)
                        Text(
                            text = "All debts, payment records, reminders, and plan targets are stored locally on your device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        OutlinedButton(
                            onClick = { showResetConfirm = true },
                            border = BorderStroke(1.dp, DeepPink),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("settings_reset_button")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = DeepPink)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Clear All App Data", color = DeepPink)
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = PureWhite,
            title = { Text("Reset All Data?", color = InkBlack) },
            text = { Text("This will delete all debts, payments, reminders, and plan settings.", color = InkMuted) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeepPink, contentColor = PureWhite)
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = InkMuted)
                }
            }
        )
    }
}
