package com.example

import com.example.data.local.DebtCategory
import com.example.data.local.DebtEntity
import com.example.data.local.PaymentType
import com.example.data.local.PlanSettings
import com.example.ui.util.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `taka currency formatting uses South Asian grouping`() {
        assertEquals("৳ 0", FormatUtils.formatCurrency(0.0, "৳"))
        assertEquals("৳ 5,000", FormatUtils.formatCurrency(5000.0, "৳"))
        assertEquals("৳ 2,31,000", FormatUtils.formatCurrency(231000.0, "৳"))
    }

    @Test
    fun `debt entity calculates remaining amount, installments, and overdue state accurately`() {
        val now = 1_750_000_000_000L
        val debt = DebtEntity(
            id = 1L,
            creditorName = "Sample Lender",
            category = DebtCategory.BANK.name,
            totalAmount = 50_000.0,
            paidAmount = 15_000.0,
            monthlyPayment = 5_000.0,
            totalInstallments = 10,
            paidInstallments = 3,
            paymentType = PaymentType.INSTALLMENT.name,
            dueDateMillis = now - 86_400_000L
        )

        assertEquals(35_000.0, debt.remainingAmount, 0.001)
        assertEquals(7, debt.remainingInstallments)
        assertEquals(0.3f, debt.paidFraction, 0.001f)
        assertFalse(debt.isSettled)
        assertTrue(debt.isOverdue(now))

        val settledDebt = debt.copy(paidAmount = 50_000.0)
        assertTrue(settledDebt.isSettled)
        assertFalse(settledDebt.isOverdue(now))
    }

    @Test
    fun `plan settings defaults geminiApiKey to empty`() {
        val settings = PlanSettings()
        assertEquals("", settings.geminiApiKey)
        assertEquals("৳", settings.currencySymbol)
    }
}
