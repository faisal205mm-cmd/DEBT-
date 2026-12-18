package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.DebtDao
import com.example.data.local.DebtDatabase
import com.example.data.local.DebtEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentType
import com.example.data.local.PlanPreferencesDataStore
import com.example.data.local.PlanSettings
import com.example.data.local.ReminderEntity
import com.example.data.local.RepaymentStrategy
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.Flow

class DebtRepository(
    private val database: DebtDatabase,
    private val dao: DebtDao,
    private val prefs: PlanPreferencesDataStore
) {
    val debts: Flow<List<DebtEntity>> = dao.observeAllDebts()
    val payments: Flow<List<PaymentEntity>> = dao.observeAllPayments()
    val reminders: Flow<List<ReminderEntity>> = dao.observeAllReminders()
    val planSettings: Flow<PlanSettings> = prefs.planSettings

    fun observeDebt(debtId: Long): Flow<DebtEntity?> = dao.observeDebtById(debtId)

    fun observePaymentsForDebt(debtId: Long): Flow<List<PaymentEntity>> =
        dao.observePaymentsForDebt(debtId)

    suspend fun addOrUpdateDebt(debt: DebtEntity): Long {
        return if (debt.id == 0L) {
            dao.insertDebt(debt)
        } else {
            dao.updateDebt(debt)
            debt.id
        }
    }

    suspend fun deleteDebt(debtId: Long) {
        dao.deleteDebtById(debtId)
    }

    suspend fun recordPayment(
        debtId: Long,
        amount: Double,
        note: String = "",
        paidAtMillis: Long = System.currentTimeMillis()
    ) {
        if (amount <= 0.0) return
        database.withTransaction {
            val debt = dao.getDebtById(debtId) ?: return@withTransaction
            val appliedAmount = amount.coerceAtMost(debt.remainingAmount)
            if (appliedAmount <= 0.0) return@withTransaction

            val newPaid = (debt.paidAmount + appliedAmount).coerceAtMost(debt.totalAmount)
            val newPaidInstallments = if (debt.totalInstallments > 0 && debt.paidInstallments < debt.totalInstallments) {
                debt.paidInstallments + 1
            } else {
                debt.paidInstallments
            }
            val nextDueMillis = if (debt.totalAmount - newPaid > 0.005 && debt.paymentTypeEnum != PaymentType.ONE_TIME) {
                shiftMonths(debt.dueDateMillis, 1)
            } else {
                debt.dueDateMillis
            }

            dao.updateDebt(
                debt.copy(
                    paidAmount = newPaid,
                    paidInstallments = newPaidInstallments,
                    dueDateMillis = nextDueMillis
                )
            )
        }
    }

    suspend fun reversePayment(debtId: Long, amount: Double) {
        if (amount <= 0.0) return
        database.withTransaction {
            val debt = dao.getDebtById(debtId) ?: return@withTransaction
            val reversedAmount = amount.coerceAtMost(debt.paidAmount)
            if (reversedAmount <= 0.0) return@withTransaction

            val rawNewPaid = (debt.paidAmount - reversedAmount).coerceAtLeast(0.0)
            val newPaid = if (rawNewPaid < 0.005) 0.0 else rawNewPaid

            val newPaidInstallments = if (debt.totalInstallments > 0 && debt.paidInstallments > 0) {
                if (newPaid <= 0.0) {
                    0
                } else if (debt.monthlyPayment > 0.0) {
                    val steps = (reversedAmount / debt.monthlyPayment).roundToInt().coerceAtLeast(1)
                    (debt.paidInstallments - steps).coerceIn(0, debt.totalInstallments)
                } else {
                    (debt.paidInstallments - 1).coerceIn(0, debt.totalInstallments)
                }
            } else {
                debt.paidInstallments
            }

            val prevDueMillis = if (debt.totalAmount - debt.paidAmount > 0.005 && debt.paymentTypeEnum != PaymentType.ONE_TIME) {
                shiftMonths(debt.dueDateMillis, -1)
            } else {
                debt.dueDateMillis
            }

            dao.updateDebt(
                debt.copy(
                    paidAmount = newPaid,
                    paidInstallments = newPaidInstallments,
                    dueDateMillis = prevDueMillis
                )
            )
        }
    }

    suspend fun saveReminder(reminder: ReminderEntity): Long = dao.insertReminder(reminder)

    suspend fun updateReminder(reminder: ReminderEntity) = dao.updateReminder(reminder)

    suspend fun deleteReminder(reminder: ReminderEntity) = dao.deleteReminder(reminder)

    suspend fun updatePlan(monthlyTarget: Double, targetDateMillis: Long?) =
        prefs.updatePlan(monthlyTarget, targetDateMillis)

    suspend fun updateCurrency(symbol: String) = prefs.updateCurrency(symbol)

    suspend fun updateStrategy(strategy: RepaymentStrategy) = prefs.updateStrategy(strategy)

    suspend fun updateGeminiApiKey(apiKey: String) = prefs.updateGeminiApiKey(apiKey)

    suspend fun resetAllData() {
        database.withTransaction {
            dao.deleteAllDebts()
            dao.deleteAllReminders()
        }
        prefs.clearAll()
    }

    private fun shiftMonths(baseMillis: Long, deltaMonths: Int): Long {
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = if (baseMillis > 0L) baseMillis else System.currentTimeMillis()
        cal.add(java.util.Calendar.MONTH, deltaMonths)
        return cal.timeInMillis
    }
}
