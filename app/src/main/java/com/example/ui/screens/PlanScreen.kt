package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BrandTopHeader
import com.example.ui.components.DonutProgressRing
import com.example.ui.modals.DeepPinkOptionChip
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(
    uiState: DebtDashboardUiState,
    onEditPlan: () -> Unit,
    onOpenAiChat: (String?) -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenStrategy: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.planSettings.currencySymbol

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        BrandTopHeader(
            subtitle = stringResource(R.string.subtitle_plan),
            actions = {
                IconButton(
                    onClick = onOpenReport,
                    modifier = Modifier.testTag("plan_header_report_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = stringResource(R.string.cd_analytics),
                        tint = DeepPink
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(PureWhite),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Plan Goal Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SoftPinkSurface,
                    border = BorderStroke(1.dp, PinkBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(DeepPink),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_your_plan_goal),
                                style = MaterialTheme.typography.titleSmall,
                                color = InkBlack
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = FormatUtils.formatCurrency(uiState.remainingDebt, currency),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = DeepPink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    uiState.remainingDebt <= 0.005 -> "Debt free status reached"
                                    uiState.estimatedMonths > 0 -> "in ${uiState.estimatedMonths} Months"
                                    else -> "Set monthly target to project"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        DonutProgressRing(
                            percentage = uiState.paidPercentage,
                            size = 76.dp,
                            strokeWidth = 9.dp
                        )
                    }
                }
            }

            // Gemini AI Debt Advisor Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhite,
                    border = BorderStroke(1.5.dp, DeepPink),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_ai_advisor_card")
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenAiChat(null) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.title_gemini_advisor),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkBlack
                                )
                                Text(
                                    text = stringResource(R.string.subtitle_gemini_advisor),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = DeepPink,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onOpenAiChat(null) }
                                    .testTag("plan_open_ai_chat_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_ask_ai),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DEFAULT_AI_QUICK_PROMPTS.take(2).forEachIndexed { idx, prompt ->
                                DeepPinkOptionChip(
                                    label = prompt,
                                    selected = false,
                                    onClick = { onOpenAiChat(prompt) },
                                    testTag = "plan_ai_quick_chip_$idx"
                                )
                            }
                        }
                    }
                }
            }

            // Payment Plan Header + Edit Plan pill
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.label_payment_plan),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkBlack
                        )
                        Surface(
                            modifier = Modifier
                                .testTag("plan_edit_button")
                                .clip(CircleShape)
                                .clickable(onClick = onEditPlan),
                            shape = CircleShape,
                            color = DeepPink
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_edit_plan),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PureWhite
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, PinkBorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlanMetricRow(
                                icon = Icons.Rounded.CalendarMonth,
                                label = stringResource(R.string.label_monthly_payment),
                                value = if (uiState.effectiveMonthlyTarget > 0.0) {
                                    FormatUtils.formatCurrency(uiState.effectiveMonthlyTarget, currency)
                                } else {
                                    stringResource(R.string.label_not_set)
                                }
                            )
                            PlanMetricRow(
                                icon = Icons.Rounded.Schedule,
                                label = stringResource(R.string.label_daily_payment),
                                value = if (uiState.dailyTarget > 0.0) {
                                    FormatUtils.formatCurrency(uiState.dailyTarget, currency)
                                } else {
                                    stringResource(R.string.label_not_set)
                                }
                            )
                            PlanMetricRow(
                                icon = Icons.Rounded.Flag,
                                label = stringResource(R.string.label_target_date),
                                value = FormatUtils.formatDate(uiState.computedTargetDateMillis)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LinearProgressIndicator(
                                    progress = { (uiState.paidPercentage / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(CircleShape),
                                    color = DeepPink,
                                    trackColor = DeepPinkTrack,
                                    strokeCap = StrokeCap.Round
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "${uiState.paidPercentage}%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = DeepPink
                                )
                            }
                        }
                    }
                }
            }

            // Smart Tips Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_smart_tips_card")
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onOpenStrategy),
                    shape = RoundedCornerShape(18.dp),
                    color = SoftPinkSurface,
                    border = BorderStroke(1.dp, PinkBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(PinkTintContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lightbulb,
                                contentDescription = null,
                                tint = DeepPink,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.label_smart_tips),
                                style = MaterialTheme.typography.titleMedium,
                                color = InkBlack
                            )
                            uiState.smartTips.forEach { tip ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = DeepPink,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tip,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkBlack
                                    )
                                }
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = DeepPink
                        )
                    }
                }
            }

            // Plan Tools
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.label_plan_tools),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkBlack
                        )
                        Text(
                            text = stringResource(R.string.label_view_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepPink,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenStrategy)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("plan_tools_view_all")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlanToolButton(
                            icon = Icons.Rounded.Calculate,
                            label = stringResource(R.string.tool_debt_calculator),
                            onClick = onOpenCalculator,
                            testTag = "plan_tool_calculator",
                            modifier = Modifier.weight(1f)
                        )
                        PlanToolButton(
                            icon = Icons.Rounded.TrendingUp,
                            label = stringResource(R.string.tool_repayment_strategy),
                            onClick = onOpenStrategy,
                            testTag = "plan_tool_strategy",
                            modifier = Modifier.weight(1f)
                        )
                        PlanToolButton(
                            icon = Icons.Rounded.CalendarMonth,
                            label = stringResource(R.string.tool_installment_calendar),
                            onClick = onOpenCalendar,
                            testTag = "plan_tool_calendar",
                            modifier = Modifier.weight(1f)
                        )
                        PlanToolButton(
                            icon = Icons.Rounded.BarChart,
                            label = stringResource(R.string.tool_progress_report),
                            onClick = onOpenReport,
                            testTag = "plan_tool_report",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun PlanMetricRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(PinkTintContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = DeepPink,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = InkBlack
        )
    }
}

@Composable
private fun PlanToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, PinkBorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(DeepPink),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = PureWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = InkBlack,
                textAlign = TextAlign.Center,
                maxLines = 2,
                lineHeight = MaterialTheme.typography.labelSmall.lineHeight
            )
        }
    }
}
