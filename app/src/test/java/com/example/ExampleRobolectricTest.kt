package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ui.viewmodel.ChatHistoryTurn
import com.example.ui.viewmodel.buildDirectGeminiRequestJson
import com.example.ui.viewmodel.extractNonThoughtText
import com.google.firebase.FirebaseApp
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
}
