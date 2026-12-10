package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DebtCategory
import com.example.data.local.DebtEntity
import com.example.ui.components.BrandTopHeader
import com.example.ui.components.DebtItemCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.DeepPink
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PinkBorderSubtle
import com.example.ui.theme.PureWhite
import com.example.ui.viewmodel.DebtDashboardUiState

@Composable
fun DebtsScreen(
    uiState: DebtDashboardUiState,
    onSelectCategory: (DebtCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddDebt: () -> Unit,
    onSelectDebt: (DebtEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
    ) {
        BrandTopHeader(
            subtitle = stringResource(R.string.subtitle_debts),
            actions = {
                IconButton(
                    onClick = {
                        searchExpanded = !searchExpanded
                        if (!searchExpanded) onSearchQueryChange("")
                    },
                    modifier = Modifier.testTag("debts_search_toggle")
                ) {
                    Icon(
                        imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = DeepPink
                    )
                }
                IconButton(
                    onClick = onAddDebt,
                    modifier = Modifier.testTag("debts_header_add_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(DeepPink),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_add_debt),
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )

        AnimatedVisibility(visible = searchExpanded) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = stringResource(R.string.search_debts_hint),
                        color = InkMuted
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = DeepPink
                    )
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = DeepPink
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeepPink,
                    unfocusedBorderColor = PinkBorderSubtle,
                    focusedContainerColor = PureWhite,
                    unfocusedContainerColor = PureWhite,
                    cursorColor = DeepPink
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("debts_search_input")
            )
        }

        // Category Filter Chips Row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                CategoryFilterChip(
                    label = stringResource(R.string.filter_all),
                    selected = uiState.selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    testTag = "filter_chip_all"
                )
            }
            items(DebtCategory.entries) { category ->
                CategoryFilterChip(
                    label = category.displayName,
                    selected = uiState.selectedCategory == category,
                    onClick = { onSelectCategory(category) },
                    testTag = "filter_chip_${category.name.lowercase()}"
                )
            }
        }

        // Debts List
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(PureWhite),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.filteredDebts.isEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    EmptyStateCard(
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = if (uiState.debts.isEmpty()) {
                            stringResource(R.string.empty_debts_title)
                        } else {
                            "No matching debts"
                        },
                        body = if (uiState.debts.isEmpty()) {
                            stringResource(R.string.empty_debts_body)
                        } else {
                            "Try clearing the filter or search query."
                        },
                        testTag = "debts_empty_state"
                    )
                }
            } else {
                items(uiState.filteredDebts, key = { it.id }) { debt ->
                    DebtItemCard(
                        debt = debt,
                        currencySymbol = uiState.planSettings.currencySymbol,
                        onClick = { onSelectDebt(debt) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }

        // Bottom Deep Pink Primary CTA Button
        Surface(
            color = PureWhite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = onAddDebt,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .height(52.dp)
                    .testTag("debts_add_new_button"),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepPink,
                    contentColor = PureWhite
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_add_new_debt),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) DeepPink else PureWhite,
        border = BorderStroke(1.dp, if (selected) DeepPink else PinkBorderSubtle)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) PureWhite else InkBlack,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
