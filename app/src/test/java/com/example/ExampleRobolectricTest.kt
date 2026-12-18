package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DebtCategory
import com.example.data.local.DebtDatabase
import com.example.data.local.DebtEntity
import com.example.data.local.PaymentType
import com.example.data.local.PlanPreferencesDataStore
import com.example.data.repository.DebtRepository
import com.example.ui.viewmodel.ChatHistoryTurn
import com.example.ui.viewmodel.buildDirectGeminiRequestJson
import com.example.ui.viewmodel.extractNonThoughtText
import com.example.ui.viewmodel.isTimeoutException
import com.google.firebase.FirebaseApp
import java.net.SocketTimeoutException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Debt Manager", appName)
    }

    @Test
    fun `firebase app initializes when google services config is present`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val googleAppIdRes = context.resources.getIdentifier("google_app_id", "string", context.packageName)
        if (googleAppIdRes != 0) {
            val app = FirebaseApp.getApps(context).firstOrNull() ?: FirebaseApp.initializeApp(context)
            assertNotNull("FirebaseApp should initialize when app/google-services.json is present", app)
        }
    }

    @Test
    fun `direct gemini helpers build valid payload and filter thought chunks`() {
        val request = buildDirectGeminiRequestJson(
            systemPrompt = "Advise in Bengali",
            history = listOf(
                ChatHistoryTurn(isUser = true, text = "আমার ঋণ কত?"),
                ChatHistoryTurn(isUser = false, text = "মোট ৫০,০০০ টাকা।")
            ),
            prompt = "এখন কী করব?",
            thinkingLevel = "LOW"
        )
        assertEquals(3, request.getJSONArray("contents").length())
        assertEquals(
            "LOW",
            request.getJSONObject("generationConfig").getJSONObject("thinkingConfig").getString("thinkingLevel")
        )

        val sseJson = JSONObject(
            """
            {
              "candidates": [{
                "content": {
                  "parts": [
                    {"text": "internal reasoning...", "thought": true},
                    {"text": "আপনার প্রথম পদক্ষেপ হলো "}
                  ]
                }
              }]
            }
            """.trimIndent()
        )
        assertEquals("আপনার প্রথম পদক্ষেপ হলো ", extractNonThoughtText(sseJson))
    }

    @Test
    fun `recordPayment and reversePayment update debt balance without payment history`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, DebtDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.debtDao()
            val prefs = PlanPreferencesDataStore(context)
            val repo = DebtRepository(db, dao, prefs)

            val initialDue = 1_750_000_000_000L
            val debtId = repo.addOrUpdateDebt(
                DebtEntity(
                    creditorName = "Brack",
                    category = DebtCategory.NGO.name,
                    totalAmount = 500_000.0,
                    paidAmount = 376_000.0,
                    monthlyPayment = 47_000.0,
                    totalInstallments = 11,
                    paidInstallments = 8,
                    paymentType = PaymentType.MONTHLY.name,
                    dueDateMillis = initialDue
                )
            )

            repo.recordPayment(debtId = debtId, amount = 47_000.0)
            val afterPay = dao.getDebtById(debtId)!!
            assertEquals(423_000.0, afterPay.paidAmount, 0.001)
            assertEquals(77_000.0, afterPay.remainingAmount, 0.001)
            assertEquals(9, afterPay.paidInstallments)
            assertTrue(repo.payments.first().isEmpty())

            repo.reversePayment(debtId = debtId, amount = 47_000.0)
            val afterReverse = dao.getDebtById(debtId)!!
            assertEquals(376_000.0, afterReverse.paidAmount, 0.001)
            assertEquals(124_000.0, afterReverse.remainingAmount, 0.001)
            assertEquals(8, afterReverse.paidInstallments)
            assertEquals(initialDue, afterReverse.dueDateMillis)
            assertTrue(repo.payments.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `isTimeoutException detects SocketTimeoutException and wrapped timeout messages`() {
        assertTrue(isTimeoutException(SocketTimeoutException("timeout")))
        assertTrue(isTimeoutException(RuntimeException("upstream", SocketTimeoutException())))
        assertTrue(isTimeoutException(IllegalStateException("Request deadline exceeded")))
        assertFalse(isTimeoutException(IllegalArgumentException("API key not valid")))
    }
}
