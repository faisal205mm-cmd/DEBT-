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
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.modals.DeepPinkOptionChip
import com.example.ui.theme.DeepPink
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PinkBorderSubtle
import com.example.ui.theme.PinkTintContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftPinkSurface
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.AiChatUiState
import com.example.ui.viewmodel.ChatMessage
import com.example.ui.viewmodel.DebtDashboardUiState

val DEFAULT_AI_QUICK_PROMPTS = listOf(
    "আমার সব ঋণ দেখে এখন কী করা উচিত?",
    "কোন ঋণ আগে শোধ করলে ভালো হবে?",
    "Avalanche নাকি Snowball—কোনটা সেরা?",
    "দ্রুত ঋণমুক্ত হওয়ার মাসিক প্ল্যান দাও"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiPlanChatScreen(
    uiState: DebtDashboardUiState,
    messages: List<ChatMessage>,
    chatState: AiChatUiState,
    initialPrompt: String?,
    onConsumeInitialPrompt: () -> Unit,
    onSendMessage: (String) -> Unit,
    onRetry: () -> Unit,
    onClearChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isBusy = chatState is AiChatUiState.Loading || chatState is AiChatUiState.Streaming
    val currency = uiState.planSettings.currencySymbol
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0

    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            onSendMessage(initialPrompt)
            onConsumeInitialPrompt()
        }
    }

    LaunchedEffect(messages.size, chatState, isImeVisible) {
        val totalItems = messages.size + if (chatState !is AiChatUiState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .imePadding()
    ) {
        SubScreenTopBar(
            title = stringResource(R.string.title_gemini_advisor),
            onBack = onBack,
            actions = {
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier.testTag("ai_chat_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = "Clear Chat",
                            tint = DeepPink
                        )
                    }
                }
            }
        )

        // Compact live debt context bar
        Surface(
            color = SoftPinkSurface,
            border = BorderStroke(1.dp, PinkBorderSubtle),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "আপনার লাইভ ঋণের হিসাব",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Text(
                        text = "${FormatUtils.formatCurrency(uiState.remainingDebt, currency)} বাকি • ${uiState.debts.count { !it.isSettled }}টি সক্রিয় ঋণ",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeepPink
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = DeepPink
                ) {
                    Text(
                        text = uiState.riskLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Messages + Welcome/Empty State
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(PureWhite),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && chatState is AiChatUiState.Idle) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, PinkBorderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_chat_welcome_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(DeepPink),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = PureWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Gemini ঋণ পরামর্শদাতা",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkBlack
                                )
                            }
                            Text(
                                text = "আপনার যোগ করা ঋণ, সুদের হার, কিস্তি ও মেয়াদ দেখে আমি আপনাকে ধাপে ধাপে করণীয় বলে দেব। নিচের যেকোনো প্রশ্ন বেছে নিন অথবা নিজে লিখুন:",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DEFAULT_AI_QUICK_PROMPTS.forEachIndexed { idx, prompt ->
                                    DeepPinkOptionChip(
                                        label = prompt,
                                        selected = false,
                                        onClick = { onSendMessage(prompt) },
                                        testTag = "ai_chat_suggestion_$idx"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatBubble(message = msg)
            }

            when (chatState) {
                is AiChatUiState.Loading -> {
                    item {
                        AiLoadingBubble()
                    }
                }
                is AiChatUiState.Streaming -> {
                    item {
                        ChatBubble(
                            message = ChatMessage(
                                id = -1L,
                                isUser = false,
                                text = chatState.partialText
                            )
                        )
                    }
                }
                is AiChatUiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SoftPinkSurface,
                            border = BorderStroke(1.dp, DeepPink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_chat_error_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = chatState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkBlack
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = DeepPink,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(onClick = onRetry)
                                            .testTag("ai_chat_retry_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                tint = PureWhite,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "আবার চেষ্টা করুন",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = PureWhite
                                            )
                                        }
                                    }
                                    if (uiState.planSettings.geminiApiKey.isBlank()) {
                                        Surface(
                                            shape = CircleShape,
                                            color = PureWhite,
                                            border = BorderStroke(1.dp, DeepPink),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable(onClick = onOpenSettings)
                                                .testTag("ai_chat_open_settings_button")
                                        ) {
                                            Text(
                                                text = "Settings-এ API Key দিন",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = DeepPink,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                is AiChatUiState.Idle -> Unit
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        // Message Input Bar
        Surface(
            color = PureWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(PinkBorderSubtle.copy(alpha = 0.5f))
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = "ঋণ বা প্ল্যান নিয়ে প্রশ্ন লিখুন...",
                                color = InkMuted
                            )
                        },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = InkBlack),
                        maxLines = 3,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = InkBlack,
                            unfocusedTextColor = InkBlack,
                            focusedBorderColor = DeepPink,
                            unfocusedBorderColor = PinkBorderSubtle,
                            cursorColor = DeepPink,
                            focusedContainerColor = PureWhite,
                            unfocusedContainerColor = PureWhite
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (!isBusy && inputText.isNotBlank()) {
                                    val msg = inputText
                                    inputText = ""
                                    onSendMessage(msg)
                                }
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isBusy && inputText.isNotBlank()) {
                                val msg = inputText
                                inputText = ""
                                onSendMessage(msg)
                            }
                            .testTag("ai_chat_send_button"),
                        shape = CircleShape,
                        color = if (!isBusy && inputText.isNotBlank()) DeepPink else PinkTintContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send",
                                tint = if (!isBusy && inputText.isNotBlank()) PureWhite else DeepPink,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!message.isUser) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp, end = 8.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(DeepPink),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) DeepPink else SoftPinkSurface,
            border = if (message.isUser) null else BorderStroke(1.dp, PinkBorderSubtle),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            if (message.isUser) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            } else {
                Text(
                    text = formatAiBubbleText(message.text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkBlack,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }
    }
}

private fun formatAiBubbleText(raw: String): AnnotatedString = buildAnnotatedString {
    val lines = raw.replace("\r\n", "\n").lines()
    lines.forEachIndexed { index, originalLine ->
        val trimmed = originalLine.trimStart()
        val isHeading = trimmed.startsWith("###") || trimmed.startsWith("## ")
        val cleanLine = when {
            trimmed.startsWith("###") -> trimmed.removePrefix("###").trim()
            trimmed.startsWith("## ") -> trimmed.removePrefix("## ").trim()
            trimmed.startsWith("* ") -> "• " + trimmed.removePrefix("* ").trimStart()
            trimmed.startsWith("- ") -> "• " + trimmed.removePrefix("- ").trimStart()
            trimmed == "---" -> ""
            else -> originalLine
        }
        if (isHeading && cleanLine.isNotEmpty()) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                appendInlineBold(cleanLine.replace("**", ""))
            }
        } else {
            appendInlineBold(cleanLine)
        }
        if (index < lines.lastIndex) append('\n')
    }
}

private fun AnnotatedString.Builder.appendInlineBold(line: String) {
    var cursor = 0
    while (cursor < line.length) {
        val start = line.indexOf("**", startIndex = cursor)
        if (start == -1) {
            append(line.substring(cursor))
            break
        }
        val end = line.indexOf("**", startIndex = start + 2)
        if (end == -1) {
            append(line.substring(cursor))
            break
        }
        if (start > cursor) {
            append(line.substring(cursor, start))
        }
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(line.substring(start + 2, end))
        }
        cursor = end + 2
    }
}

@Composable
private fun AiLoadingBubble() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .size(28.dp)
                .clip(CircleShape)
                .background(DeepPink),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = PureWhite,
                modifier = Modifier.size(15.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SoftPinkSurface,
            border = BorderStroke(1.dp, PinkBorderSubtle)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    color = DeepPink,
                    strokeWidth = 2.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "উত্তর তৈরি হচ্ছে...",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
        }
    }
}
