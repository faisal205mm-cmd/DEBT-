package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.local.DebtDatabase
import com.example.data.local.DebtEntity
import com.example.data.local.PlanPreferencesDataStore
import com.example.data.repository.DebtRepository
import com.example.notifications.ReminderScheduler
import com.example.ui.modals.DebtFormBottomSheet
import com.example.ui.modals.EditPlanBottomSheet
import com.example.ui.modals.MakePaymentBottomSheet
import com.example.ui.modals.ReminderBottomSheet
import com.example.ui.modals.ReversePaymentBottomSheet
import com.example.ui.screens.AiPlanChatScreen
import com.example.ui.screens.DebtCalculatorScreen
import com.example.ui.screens.DebtDetailScreen
import com.example.ui.screens.DebtsScreen
import com.example.ui.screens.InstallmentCalendarScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.ProgressReportScreen
import com.example.ui.screens.RepaymentStrategyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.DebtManagerTheme
import com.example.ui.theme.DeepPink
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PinkBorderSubtle
import com.example.ui.theme.PinkTintContainer
import com.example.ui.theme.PureWhite
import com.example.ui.util.FormatUtils
import com.example.ui.viewmodel.AiPlanChatViewModel
import com.example.ui.viewmodel.DebtViewModel

object Routes {
    const val OVERVIEW = "overview"
    const val DEBTS = "debts"
    const val PLAN = "plan"
    const val AI_CHAT = "ai_chat"
    const val DEBT_DETAIL = "debt_detail/{debtId}"
    const val REPORT = "report"
    const val CALCULATOR = "calculator"
    const val STRATEGY = "strategy"
    const val CALENDAR = "calendar"
    const val SETTINGS = "settings"

    fun debtDetail(debtId: Long): String = "debt_detail/$debtId"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(PureWhite.toArgb(), PureWhite.toArgb()),
            navigationBarStyle = SystemBarStyle.light(PureWhite.toArgb(), PureWhite.toArgb())
        )
        val database = DebtDatabase.getInstance(applicationContext)
        val prefs = PlanPreferencesDataStore(applicationContext)
        val repository = DebtRepository(database, database.debtDao(), prefs)

        setContent {
            DebtManagerTheme {
                val viewModel: DebtViewModel = viewModel(factory = DebtViewModel.factory(repository))
                val aiChatViewModel: AiPlanChatViewModel = viewModel()
                DebtManagerApp(viewModel = viewModel, aiChatViewModel = aiChatViewModel)
            }
        }
    }
}

@Composable
fun DebtManagerApp(
    viewModel: DebtViewModel,
    aiChatViewModel: AiPlanChatViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val aiMessages by aiChatViewModel.messages.collectAsStateWithLifecycle()
    val aiChatState by aiChatViewModel.chatState.collectAsStateWithLifecycle()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    var showDebtFormSheet by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<DebtEntity?>(null) }
    var showPaymentSheet by remember { mutableStateOf(false) }
    var paymentPreselectedDebtId by remember { mutableStateOf<Long?>(null) }
    var reverseTargetDebt by remember { mutableStateOf<DebtEntity?>(null) }
    var showEditPlanSheet by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var pendingAiPrompt by remember { mutableStateOf<String?>(null) }

    val topLevelRoutes = setOf(Routes.OVERVIEW, Routes.DEBTS, Routes.PLAN)
    val showBottomBar = currentDestination?.route in topLevelRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite),
        containerColor = PureWhite,
        contentWindowInsets = WindowInsets.systemBars,
        bottomBar = {
            if (showBottomBar) {
                Column(modifier = Modifier.background(PureWhite)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(PinkBorderSubtle.copy(alpha = 0.5f))
                    )
                    NavigationBar(
                        containerColor = PureWhite,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        val items = listOf(
                            Triple(
                                Routes.OVERVIEW,
                                stringResource(R.string.nav_overview),
                                Pair(Icons.Rounded.Home, Icons.Outlined.Home)
                            ),
                            Triple(
                                Routes.DEBTS,
                                stringResource(R.string.nav_debts),
                                Pair(Icons.Rounded.FormatListBulleted, Icons.Outlined.FormatListBulleted)
                            ),
                            Triple(
                                Routes.PLAN,
                                stringResource(R.string.nav_plan),
                                Pair(Icons.Rounded.TrendingUp, Icons.Outlined.TrendingUp)
                            )
                        )
                        items.forEach { (route, label, icons) ->
                            val selected = currentDestination?.hierarchy?.any { it.route == route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) icons.first else icons.second,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DeepPink,
                                    selectedTextColor = DeepPink,
                                    indicatorColor = PinkTintContainer,
                                    unselectedIconColor = InkMuted,
                                    unselectedTextColor = InkMuted
                                ),
                                modifier = Modifier.testTag("nav_tab_$route")
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.OVERVIEW,
            modifier = Modifier
                .fillMaxSize()
                .background(PureWhite)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            composable(Routes.OVERVIEW) {
                OverviewScreen(
                    uiState = uiState,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onAddDebt = {
                        editingDebt = null
                        showDebtFormSheet = true
                    },
                    onViewAllDebts = { navigateTopLevel(Routes.DEBTS) },
                    onEditPlan = { showEditPlanSheet = true },
                    onSelectDebt = { debt -> navController.navigate(Routes.debtDetail(debt.id)) }
                )
            }

            composable(Routes.DEBTS) {
                DebtsScreen(
                    uiState = uiState,
                    onSelectCategory = viewModel::selectCategory,
                    onSearchQueryChange = viewModel::updateSearchQuery,
                    onAddDebt = {
                        editingDebt = null
                        showDebtFormSheet = true
                    },
                    onSelectDebt = { debt -> navController.navigate(Routes.debtDetail(debt.id)) }
                )
            }

            composable(Routes.PLAN) {
                PlanScreen(
                    uiState = uiState,
                    onEditPlan = { showEditPlanSheet = true },
                    onOpenAiChat = { prompt ->
                        pendingAiPrompt = prompt
                        navController.navigate(Routes.AI_CHAT)
                    },
                    onOpenCalculator = { navController.navigate(Routes.CALCULATOR) },
                    onOpenStrategy = { navController.navigate(Routes.STRATEGY) },
                    onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                    onOpenReport = { navController.navigate(Routes.REPORT) }
                )
            }

            composable(Routes.AI_CHAT) {
                AiPlanChatScreen(
                    uiState = uiState,
                    messages = aiMessages,
                    chatState = aiChatState,
                    initialPrompt = pendingAiPrompt,
                    onConsumeInitialPrompt = { pendingAiPrompt = null },
                    onSendMessage = { prompt -> aiChatViewModel.sendMessage(prompt, uiState) },
                    onRetry = { aiChatViewModel.retryLastFailed(uiState) },
                    onClearChat = aiChatViewModel::clearChat,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Routes.DEBT_DETAIL,
                arguments = listOf(navArgument("debtId") { type = NavType.LongType })
            ) { entry ->
                val debtId = entry.arguments?.getLong("debtId") ?: 0L
                val debt by viewModel.observeDebt(debtId).collectAsStateWithLifecycle(initialValue = null)
                DebtDetailScreen(
                    debt = debt,
                    currencySymbol = uiState.planSettings.currencySymbol,
                    onBack = { navController.popBackStack() },
                    onEdit = { target ->
                        editingDebt = target
                        showDebtFormSheet = true
                    },
                    onMakePayment = { target ->
                        paymentPreselectedDebtId = target.id
                        showPaymentSheet = true
                    },
                    onReversePayment = { target ->
                        reverseTargetDebt = target
                    },
                    onDelete = viewModel::deleteDebt
                )
            }

            composable(Routes.REPORT) {
                ProgressReportScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CALCULATOR) {
                DebtCalculatorScreen(
                    uiState = uiState,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.STRATEGY) {
                RepaymentStrategyScreen(
                    uiState = uiState,
                    onSelectStrategy = viewModel::updateStrategy,
                    onSelectDebt = { debt -> navController.navigate(Routes.debtDetail(debt.id)) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CALENDAR) {
                InstallmentCalendarScreen(
                    uiState = uiState,
                    onPayDebt = { debt ->
                        paymentPreselectedDebtId = debt.id
                        showPaymentSheet = true
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    uiState = uiState,
                    onSelectCurrency = viewModel::updateCurrency,
                    onSaveGeminiApiKey = viewModel::updateGeminiApiKey,
                    onResetAll = viewModel::resetAllData,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }

    if (showDebtFormSheet) {
        DebtFormBottomSheet(
            existingDebt = editingDebt,
            currencySymbol = uiState.planSettings.currencySymbol,
            onDismiss = {
                showDebtFormSheet = false
                editingDebt = null
            },
            onSave = { existingId, creditorName, category, principalAmount, totalAmount, paidAmount, monthlyPayment, totalInstallments, paidInstallments, interestRatePercent, paymentType, dueDateMillis, notes ->
                viewModel.saveDebt(
                    existingId = existingId,
                    creditorName = creditorName,
                    category = category,
                    principalAmount = principalAmount,
                    totalAmount = totalAmount,
                    paidAmount = paidAmount,
                    monthlyPayment = monthlyPayment,
                    totalInstallments = totalInstallments,
                    paidInstallments = paidInstallments,
                    interestRatePercent = interestRatePercent,
                    paymentType = paymentType,
                    dueDateMillis = dueDateMillis,
                    notes = notes
                )
                showDebtFormSheet = false
                editingDebt = null
            }
        )
    }

    if (showPaymentSheet) {
        MakePaymentBottomSheet(
            debts = uiState.debts,
            preselectedDebtId = paymentPreselectedDebtId,
            currencySymbol = uiState.planSettings.currencySymbol,
            onDismiss = {
                showPaymentSheet = false
                paymentPreselectedDebtId = null
            },
            onAddDebtInstead = {
                editingDebt = null
                showDebtFormSheet = true
            },
            onConfirmPayment = { debtId, amount, note ->
                viewModel.recordPayment(debtId = debtId, amount = amount, note = note)
                showPaymentSheet = false
                paymentPreselectedDebtId = null
            }
        )
    }

    reverseTargetDebt?.let { targetDebt ->
        ReversePaymentBottomSheet(
            debt = targetDebt,
            currencySymbol = uiState.planSettings.currencySymbol,
            onDismiss = { reverseTargetDebt = null },
            onConfirmReverse = { debtId, amount ->
                viewModel.reversePayment(debtId = debtId, amount = amount)
                reverseTargetDebt = null
            }
        )
    }

    if (showEditPlanSheet) {
        val suggestedMonthlySum = uiState.debts.filter { !it.isSettled }.sumOf { it.monthlyPayment }
        EditPlanBottomSheet(
            currentMonthlyTarget = uiState.planSettings.monthlyTarget,
            currentTargetDateMillis = uiState.planSettings.targetDateMillis,
            suggestedMonthlySum = suggestedMonthlySum,
            currencySymbol = uiState.planSettings.currencySymbol,
            onDismiss = { showEditPlanSheet = false },
            onSavePlan = { monthlyTarget, targetDateMillis ->
                viewModel.updatePlan(monthlyTarget, targetDateMillis)
                showEditPlanSheet = false
            }
        )
    }

    if (showReminderSheet) {
        ReminderBottomSheet(
            debts = uiState.debts,
            reminders = uiState.reminders,
            currencySymbol = uiState.planSettings.currencySymbol,
            onDismiss = { showReminderSheet = false },
            onSaveReminder = { title, debtId, amount, triggerAtMillis ->
                viewModel.addReminder(
                    title = title,
                    debtId = debtId,
                    amount = amount,
                    triggerAtMillis = triggerAtMillis
                ) { reminderId ->
                    val amountPart = if (amount > 0.0) {
                        " (${FormatUtils.formatCurrency(amount, uiState.planSettings.currencySymbol)})"
                    } else {
                        ""
                    }
                    ReminderScheduler.schedule(
                        context = context,
                        reminderId = reminderId,
                        title = title,
                        message = "Scheduled debt payment reminder$amountPart",
                        triggerAtMillis = triggerAtMillis
                    )
                }
            },
            onToggleReminder = { reminder, enabled ->
                viewModel.toggleReminder(reminder, enabled)
                if (enabled) {
                    ReminderScheduler.schedule(
                        context = context,
                        reminderId = reminder.id,
                        title = reminder.title,
                        message = "Scheduled debt payment reminder",
                        triggerAtMillis = reminder.triggerAtMillis
                    )
                } else {
                    ReminderScheduler.cancel(context, reminder.id)
                }
            },
            onDeleteReminder = { reminder ->
                ReminderScheduler.cancel(context, reminder.id)
                viewModel.deleteReminder(reminder)
            }
        )
    }
}
