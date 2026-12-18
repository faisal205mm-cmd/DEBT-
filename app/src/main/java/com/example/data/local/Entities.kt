package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class DebtCategory(val displayName: String) {
    PERSONAL("Personal"),
    BANK("Bank"),
    SUPPLIER("Supplier"),
    NGO("NGO");

    companion object {
        fun fromRaw(raw: String): DebtCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PERSONAL
    }
}

enum class PaymentType(val displayName: String) {
    ONE_TIME("One-Time"),
    MONTHLY("Monthly"),
    INSTALLMENT("Installment");

    companion object {
        fun fromRaw(raw: String): PaymentType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ONE_TIME
    }
}

enum class RepaymentStrategy(val displayName: String, val description: String) {
    AVALANCHE(
        displayName = "Debt Avalanche",
        description = "Pay highest interest rate debts first to minimize total interest cost."
    ),
    SNOWBALL(
        displayName = "Debt Snowball",
        description = "Pay smallest remaining balances first for faster momentum and wins."
    );

    companion object {
        fun fromRaw(raw: String): RepaymentStrategy =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AVALANCHE
    }
}

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val creditorName: String,
    val category: String,
    val totalAmount: Double,
    val paidAmount: Double = 0.0,
    val monthlyPayment: Double = 0.0,
    val totalInstallments: Int = 0,
    val paidInstallments: Int = 0,
    val interestRatePercent: Double = 0.0,
    val paymentType: String = PaymentType.ONE_TIME.name,
    val dueDateMillis: Long,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val principalAmount: Double = 0.0
) {
    val categoryEnum: DebtCategory
        get() = DebtCategory.fromRaw(category)

    val paymentTypeEnum: PaymentType
        get() = PaymentType.fromRaw(paymentType)

    val receivedAmount: Double
        get() = if (principalAmount > 0.0) principalAmount else totalAmount

    val remainingAmount: Double
        get() = (totalAmount - paidAmount).coerceAtLeast(0.0)

    val remainingInstallments: Int
        get() = (totalInstallments - paidInstallments).coerceAtLeast(0)

    val isSettled: Boolean
        get() = remainingAmount <= 0.005

    val paidFraction: Float
        get() = if (totalAmount > 0.0) (paidAmount / totalAmount).toFloat().coerceIn(0f, 1f) else 0f

    fun isOverdue(nowMillis: Long = System.currentTimeMillis()): Boolean =
        !isSettled && dueDateMillis > 0L && dueDateMillis < nowMillis
}

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("debtId")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val debtId: Long,
    val creditorName: String,
    val amount: Double,
    val paidAtMillis: Long = System.currentTimeMillis(),
    val note: String = ""
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val debtId: Long? = null,
    val amount: Double = 0.0,
    val triggerAtMillis: Long,
    val enabled: Boolean = true
)
