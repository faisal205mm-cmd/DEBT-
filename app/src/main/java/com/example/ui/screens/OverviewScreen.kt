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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DebtEntity
import com.example.ui.components.BrandTopHeader
import com.example.ui.components.DonutProgressRing
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.DeepPink
import com.example.ui.theme.DeepPinkDark
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PinkBorderSubtle
import com.example.ui.theme.PinkTintContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftPinkSurface
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.DebtDashboardUiState

@Composable
fun OverviewScreen(
    uiState: DebtDashboardUiState,
    onOpenSettings: () -> Unit,
    onAddDebt: () -> Unit,
    onViewAllDebts: () -> Unit,
    onEditPlan: () -> Unit,
    onSelectDebt: (DebtEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.planSettings.currencySymbol

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        BrandTopHeader(
            subtitle = stringResource(R.string.subtitle_overview),
            actions = {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("overview_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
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
            // Hero Total Debt Card (Deep Pink gradient + Pure White text)
            item {
                HeroDebtCard(
                    remainingDebt = uiState.remainingDebt,
                    totalOriginalDebt = uiState.totalOriginalDebt,
                    totalReceivedDebt = uiState.totalReceivedDebt,
                    riskLabel = uiState.riskLabel,
                    currency = currency,
                    hasOverdue = uiState.overdueCount > 0
                )
            }

            // Paid So Far & Remaining Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryStatCard(
                        icon = Icons.Rounded.CheckCircle,
                        label = stringResource(R.string.label_paid_so_far),
                        amount = FormatUtils.formatCurrency(uiState.paidSoFar, currency),
                        percentageLabel = "(${uiState.paidPercentage}%)",
                        modifier = Modifier.weight(1f)
                    )
                    SummaryStatCard(
                        icon = Icons.Rounded.Schedule,
                        label = stringResource(R.string.label_remaining),
                        amount = FormatUtils.formatCurrency(uiState.remainingDebt, currency),
                        percentageLabel = "(${uiState.remainingPercentage}%)",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Donut Progress + Monthly Target / Target Date
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, PinkBorderSubtle)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            DonutProgressRing(
                                percentage = uiState.paidPercentage,
                                centerSubtitle = stringResource(R.string.label_paid),
                                size = 122.dp,
                                strokeWidth = 14.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1.1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TargetMiniCard(
                            icon = Icons.Rounded.Payments,
                            label = stringResource(R.string.label_monthly_target),
                            value = if (uiState.effectiveMonthlyTarget > 0.0) {
                                FormatUtils.formatCurrency(uiState.effectiveMonthlyTarget, currency)
                            } else {
                                stringResource(R.string.label_not_set)
                            },
                            onClick = onEditPlan,
                            testTag = "overview_monthly_target_card"
                        )
                        TargetMiniCard(
                            icon = Icons.Rounded.CalendarMonth,
                            label = stringResource(R.string.label_target_date),
                            value = FormatUtils.formatDate(uiState.computedTargetDateMillis),
                            onClick = onEditPlan,
                            testTag = "overview_target_date_card"
                        )
                    }
                }
            }

            // Upcoming Payments
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.label_upcoming_payments),
                            style = MaterialTheme.typography.titleMedium,
                            color = InkBlack
                        )
                        Text(
                            text = stringResource(R.string.label_view_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = DeepPink,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onViewAllDebts)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("overview_view_all_upcoming")
                        )
                    }

                    val nextUpcoming = uiState.upcomingDebts.firstOrNull()
                    if (nextUpcoming == null) {
                        EmptyStateCard(
                            icon = Icons.Rounded.EventAvailable,
                            title = stringResource(R.string.empty_upcoming_title),
                            body = stringResource(R.string.empty_upcoming_body),
                            actionLabel = stringResource(R.string.action_add_debt),
                            onActionClick = onAddDebt,
                            testTag = "overview_empty_upcoming"
                        )
                    } else {
                        val dueAmount = if (nextUpcoming.monthlyPayment > 0.0) {
                            nextUpcoming.monthlyPayment.coerceAtMost(nextUpcoming.remainingAmount)
                        } else {
                            nextUpcoming.remainingAmount
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("overview_next_payment_card")
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectDebt(nextUpcoming) },
                            shape = RoundedCornerShape(16.dp),
                            color = SoftPinkSurface,
                            border = BorderStroke(1.dp, PinkBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PureWhite),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = null,
                                        tint = DeepPink,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = FormatUtils.formatDate(nextUpcoming.dueDateMillis),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkBlack
                                    )
                                    Text(
                                        text = nextUpcoming.creditorName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = DeepPink
                                ) {
                                    Text(
                                        text = FormatUtils.formatCurrency(dueAmount, currency),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun HeroDebtCard(
    remainingDebt: Double,
    totalOriginalDebt: Double,
    totalReceivedDebt: Double,
    riskLabel: String,
    currency: String,
    hasOverdue: Boolean
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DeepPink,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(DeepPink, DeepPinkDark)
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.label_total_debt),
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite.copy(alpha = 0.88f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(remainingDebt, currency),
                        style = MaterialTheme.typography.displaySmall,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (totalReceivedDebt > 0.0 && kotlin.math.abs(totalReceivedDebt - totalOriginalDebt) > 0.005) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Received: ${FormatUtils.formatCurrency(totalReceivedDebt, currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.86f)
                        )
                    }
                    if (totalOriginalDebt > remainingDebt) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Total to Pay: ${FormatUtils.formatCurrency(totalOriginalDebt, currency)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.82f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = if (hasOverdue || riskLabel == "High Risk") Icons.Rounded.Warning else Icons.Rounded.VerifiedUser,
                            contentDescription = riskLabel,
                            tint = DeepPink,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = riskLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = DeepPink,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    icon: ImageVector,
    label: String,
    amount: String,
    percentageLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, PinkBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PinkTintContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = DeepPink,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    maxLines = 1
                )
                Text(
                    text = amount,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = percentageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeepPink
                )
            }
        }
    }
}

@Composable
private fun TargetMiniCard(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, PinkBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SoftPinkSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = DeepPink,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
