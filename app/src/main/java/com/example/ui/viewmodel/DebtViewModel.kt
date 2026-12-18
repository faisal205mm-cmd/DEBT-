package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.DebtCategory
import com.example.data.local.DebtEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentType
import com.example.data.local.PlanSettings
import com.example.data.local.ReminderEntity
import com.example.data.local.RepaymentStrategy
import com.example.data.repository.DebtRepository
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DebtDashboardUiState(
    val debts: List<DebtEntity> = emptyList(),
    val filteredDebts: List<DebtEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val reminders: List<ReminderEntity> = emptyList(),
    val planSettings: PlanSettings = PlanSettings(),
    val selectedCategory: DebtCategory? = null,
    val searchQuery: String = "",
    val totalOriginalDebt: Double = 0.0,
    val totalReceivedDebt: Double = 0.0,
    val paidSoFar: Double = 0.0,
    val remainingDebt: Double = 0.0,
    val paidPercentage: Int = 0,
    val remainingPercentage: Int = 0,
    val riskLabel: String = "Debt Free",
    val overdueCount: Int = 0,
    val effectiveMonthlyTarget: Double = 0.0,
    val dailyTarget: Double = 0.0,
    val estimatedMonths: Int = 0,
    val computedTargetDateMillis: Long? = null,
    val upcomingDebts: List<DebtEntity> = emptyList(),
    val smartTips: List<String> = emptyList(),
    val isLoading: Boolean = true
)

class DebtViewModel(
    private val repository: DebtRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<DebtCategory?>(null)
    private val _searchQuery = MutableStateFlow("")

    val uiState: StateFlow<DebtDashboardUiState> = combine(
        repository.debts,
        repository.payments,
        repository.reminders,
        repository.planSettings,
        _selectedCategory,
        _searchQuery
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val debts = values[0] as List<DebtEntity>
        @Suppress("UNCHECKED_CAST")
        val payments = values[1] as List<PaymentEntity>
        @Suppress("UNCHECKED_CAST")
        val reminders = values[2] as List<ReminderEntity>
        val plan = values[3] as PlanSettings
        val category = values[4] as DebtCategory?
        val query = values[5] as String

        buildUiState(debts, payments, reminders, plan, category, query)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DebtDashboardUiState(isLoading = true)
    )

    fun selectCategory(category: DebtCategory?) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun observeDebt(debtId: Long) = repository.observeDebt(debtId)

    fun observePaymentsForDebt(debtId: Long) = repository.observePaymentsForDebt(debtId)

    fun saveDebt(
        existingId: Long = 0L,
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
    ) {
        viewModelScope.launch {
            val existing = if (existingId > 0L) uiState.value.debts.firstOrNull { it.id == existingId } else null
            val safeTotal = totalAmount.coerceAtLeast(0.0)
            val safePrincipal = principalAmount.coerceAtLeast(0.0)
            val safePaid = paidAmount.coerceIn(0.0, safeTotal)
            val entity = DebtEntity(
                id = existingId,
                creditorName = creditorName.trim(),
                category = category.name,
                totalAmount = safeTotal,
                paidAmount = safePaid,
                monthlyPayment = monthlyPayment.coerceAtLeast(0.0),
                totalInstallments = totalInstallments.coerceAtLeast(0),
                paidInstallments = paidInstallments.coerceIn(0, totalInstallments.coerceAtLeast(0)),
                interestRatePercent = interestRatePercent.coerceAtLeast(0.0),
                paymentType = paymentType.name,
                dueDateMillis = dueDateMillis,
                notes = notes.trim(),
                createdAtMillis = existing?.createdAtMillis ?: System.currentTimeMillis(),
                principalAmount = safePrincipal
            )
            repository.addOrUpdateDebt(entity)
        }
    }

    fun deleteDebt(debtId: Long) {
        viewModelScope.launch {
            repository.deleteDebt(debtId)
        }
    }

    fun recordPayment(debtId: Long, amount: Double, note: String = "") {
        viewModelScope.launch {
            repository.recordPayment(debtId = debtId, amount = amount, note = note)
        }
    }

    fun reversePayment(debtId: Long, amount: Double) {
        viewModelScope.launch {
            repository.reversePayment(debtId = debtId, amount = amount)
        }
    }

    fun updatePlan(monthlyTarget: Double, targetDateMillis: Long?) {
        viewModelScope.launch {
            repository.updatePlan(monthlyTarget, targetDateMillis)
        }
    }

    fun updateCurrency(symbol: String) {
        viewModelScope.launch {
            repository.updateCurrency(symbol)
        }
    }

    fun updateStrategy(strategy: RepaymentStrategy) {
        viewModelScope.launch {
            repository.updateStrategy(strategy)
        }
    }

    fun updateGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            repository.updateGeminiApiKey(apiKey)
        }
    }

    fun addReminder(
        title: String,
        debtId: Long?,
        amount: Double,
        triggerAtMillis: Long,
        onScheduled: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.saveReminder(
                ReminderEntity(
                    title = title.trim(),
                    debtId = debtId,
                    amount = amount.coerceAtLeast(0.0),
                    triggerAtMillis = triggerAtMillis,
                    enabled = true
                )
            )
            onScheduled(id)
        }
    }

    fun toggleReminder(reminder: ReminderEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.updateReminder(reminder.copy(enabled = enabled))
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            repository.deleteReminder(reminder)
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
        }
    }

    private fun buildUiState(
        debts: List<DebtEntity>,
        payments: List<PaymentEntity>,
        reminders: List<ReminderEntity>,
        plan: PlanSettings,
        selectedCategory: DebtCategory?,
        searchQuery: String
    ): DebtDashboardUiState {
        val now = System.currentTimeMillis()
        val totalOriginal = debts.sumOf { it.totalAmount }
        val totalReceived = debts.sumOf { it.receivedAmount }
        val paidSoFar = debts.sumOf { it.paidAmount }
        val remainingDebt = debts.sumOf { it.remainingAmount }

        val paidPct = if (totalOriginal > 0.0) {
            ((paidSoFar / totalOriginal) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }
        val remainingPct = if (totalOriginal > 0.0) (100 - paidPct).coerceIn(0, 100) else 0

        val activeDebts = debts.filter { !it.isSettled }
        val overdueDebts = activeDebts.filter { it.isOverdue(now) }

        val sumMonthlyInstallments = activeDebts.sumOf { it.monthlyPayment }
        val effectiveMonthly = if (plan.monthlyTarget > 0.0) {
            plan.monthlyTarget
        } else {
            sumMonthlyInstallments
        }
        val dailyTarget = effectiveMonthly / 30.0

        val estimatedMonths = if (remainingDebt > 0.0 && effectiveMonthly > 0.0) {
            ceil(remainingDebt / effectiveMonthly).toInt().coerceAtLeast(1)
        } else {
            0
        }

        val computedTargetDate = when {
            plan.targetDateMillis != null -> plan.targetDateMillis
            estimatedMonths > 0 -> {
                Calendar.getInstance().apply {
                    timeInMillis = now
                    add(Calendar.MONTH, estimatedMonths)
                }.timeInMillis
            }
            else -> null
        }

        val riskLabel = when {
            remainingDebt <= 0.005 -> "Debt Free"
            overdueDebts.isNotEmpty() -> "High Risk"
            activeDebts.size >= 4 || (effectiveMonthly > 0.0 && remainingDebt > effectiveMonthly * 12) -> "Moderate"
            else -> "Low Risk"
        }

        val filtered = debts.filter { debt ->
            val matchesCat = selectedCategory == null || debt.categoryEnum == selectedCategory
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                debt.creditorName.contains(q, ignoreCase = true) ||
                debt.notes.contains(q, ignoreCase = true) ||
                debt.categoryEnum.displayName.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }

        val upcoming = activeDebts.sortedBy { it.dueDateMillis }

        val tips = buildSmartTips(
            activeDebts = activeDebts,
            overdueDebts = overdueDebts,
            effectiveMonthly = effectiveMonthly,
            remainingDebt = remainingDebt,
            currency = plan.currencySymbol,
            strategy = plan.strategy
        )

        return DebtDashboardUiState(
            debts = debts,
            filteredDebts = filtered,
            payments = payments,
            reminders = reminders,
            planSettings = plan,
            selectedCategory = selectedCategory,
            searchQuery = searchQuery,
            totalOriginalDebt = totalOriginal,
            totalReceivedDebt = totalReceived,
            paidSoFar = paidSoFar,
            remainingDebt = remainingDebt,
            paidPercentage = paidPct,
            remainingPercentage = remainingPct,
            riskLabel = riskLabel,
            overdueCount = overdueDebts.size,
            effectiveMonthlyTarget = effectiveMonthly,
            dailyTarget = dailyTarget,
            estimatedMonths = estimatedMonths,
            computedTargetDateMillis = computedTargetDate,
            upcomingDebts = upcoming,
            smartTips = tips,
            isLoading = false
        )
    }

    private fun buildSmartTips(
        activeDebts: List<DebtEntity>,
        overdueDebts: List<DebtEntity>,
        effectiveMonthly: Double,
        remainingDebt: Double,
        currency: String,
        strategy: RepaymentStrategy
    ): List<String> {
        if (activeDebts.isEmpty()) {
            return listOf(
                "Add your active debts to unlock tailored payoff timelines.",
                "Set a realistic monthly payment target in Edit Plan.",
                "Prioritize high-interest loans first to reduce extra cost."
            )
        }

        val tips = mutableListOf<String>()
        if (overdueDebts.isNotEmpty()) {
            val topOverdue = overdueDebts.minByOrNull { it.dueDateMillis }
            if (topOverdue != null) {
                tips.add("Clear overdue payment for ${topOverdue.creditorName} first.")
            }
        }

        val priorityDebt = if (strategy == RepaymentStrategy.AVALANCHE) {
            activeDebts.maxWithOrNull(compareBy<DebtEntity> { it.interestRatePercent }.thenBy { it.remainingAmount })
        } else {
            activeDebts.minByOrNull { it.remainingAmount }
        }
        if (priorityDebt != null) {
            if (strategy == RepaymentStrategy.AVALANCHE && priorityDebt.interestRatePercent > 0.0) {
                tips.add("Focus extra funds on ${priorityDebt.creditorName} (${priorityDebt.interestRatePercent}% APR).")
            } else {
                tips.add("Next ${strategy.displayName} target: ${priorityDebt.creditorName}.")
            }
        }

        if (effectiveMonthly <= 0.0 && remainingDebt > 0.0) {
            tips.add("Set a monthly payment target to project your debt-free date.")
        } else if (effectiveMonthly > 0.0) {
            val boostedMonthly = effectiveMonthly * 1.15
            val currentMonths = ceil(remainingDebt / effectiveMonthly).toInt()
            val boostedMonths = ceil(remainingDebt / boostedMonthly).toInt()
            if (boostedMonths < currentMonths) {
                tips.add("Adding 15% ($currency ${((boostedMonthly - effectiveMonthly)).roundToInt()}/mo) saves ${currentMonths - boostedMonths} month(s).")
            } else {
                tips.add("Stay consistent with your monthly target and avoid new debt.")
            }
        }
        return tips.take(3)
    }

    companion object {
        fun factory(repository: DebtRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DebtViewModel(repository) as T
                }
            }
    }
}
