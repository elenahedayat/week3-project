package com.mse.expensesplit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Group
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.Member
import com.mse.expensesplit.data.SettlementCalculator
import com.mse.expensesplit.ui.components.PrimaryButton
import com.mse.expensesplit.ui.theme.Dimens
import com.mse.expensesplit.ui.theme.ExpenseSplitTheme

/**
 * Receipt screen of one group, opened from the Add Expense screen via the
 * `group/{groupId}/receipt` route. Shows the group summary, recorded expenses,
 * and the settlement transfers computed by [SettlementCalculator].
 *
 * The layout, copy, and visual states follow the Figma "Receipt" (`26:71`)
 * frame. Every read uses [groupId] so the receipt always belongs to the exact
 * group that was opened.
 */
@Composable
fun ReceiptScreen(
    groupId: String,
    onBack: () -> Unit = {},
    onAddExpense: () -> Unit = {},
) {
    val group = GroupStore.groupById(groupId)
    if (group == null) {
        MissingGroupScreen(title = "Receipt", onBack = onBack)
    } else {
        ReceiptContent(
            group = group,
            onBack = onBack,
            onAddExpense = onAddExpense,
        )
    }
}

/**
 * Stateless receipt layout for [group].
 */
@Composable
private fun ReceiptContent(
    group: Group,
    onBack: () -> Unit,
    onAddExpense: () -> Unit,
) {
    val memberNames = group.members.associate { it.id to it.name }
    val currentMemberIds = memberNames.keys
    val transfers = SettlementCalculator.calculateTransfers(group.members, group.expenses)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { BackTitleTopBar(title = "Receipt", onBack = onBack) },
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    text = "Add expense",
                    onClick = onAddExpense,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(top = Dimens.spacingMd, bottom = Dimens.spacingMd),
        ) {
            ReceiptSummaryCard(group = group)
            Spacer(modifier = Modifier.height(Dimens.spacingLg))

            Text(
                text = "Expenses",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(Dimens.spacingSm))
            if (group.expenses.isEmpty()) {
                Text(
                    text = "No expenses yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.ListItemSpacing)) {
                    group.expenses.forEach { expense ->
                        ReceiptExpenseCard(
                            expense = expense,
                            payerName = memberNames[expense.paidById] ?: "Unknown member",
                            participantCount = expense.participantIds.count { it in currentMemberIds },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(Dimens.spacingLg))

            Text(
                text = "Who pays whom",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(Dimens.spacingSm))
            Text(
                text = "Payments that settle all balances.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Dimens.spacingSm))
            when {
                group.expenses.isEmpty() -> {
                    Text(
                        text = "No payments yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                transfers.isEmpty() -> {
                    Text(
                        text = "No payments needed.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.ListItemSpacing)) {
                        transfers.forEach { transfer ->
                            TransferCard(
                                fromName = memberNames[transfer.fromId] ?: "Unknown member",
                                toName = memberNames[transfer.toId] ?: "Unknown member",
                                amount = transfer.amount,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Summary card: group name, "Total spent" label, and the total of all recorded
 * expenses formatted as shown in Figma, e.g. `150,000 tomans`.
 */
@Composable
private fun ReceiptSummaryCard(group: Group) {
    val total = totalExpensesSafely(group.expenses)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs),
        ) {
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Total spent",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (total != null) formatToman(total) else "Total out of range",
                style = MaterialTheme.typography.titleLarge,
                color = if (total != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
    }
}

/**
 * One recorded expense row: title and payer/participant line on the left,
 * right-aligned amount on the title line.
 */
@Composable
private fun ReceiptExpenseCard(
    expense: Expense,
    payerName: String,
    participantCount: Int,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.RowHeight)
                .padding(horizontal = Dimens.spacingSm + Dimens.spacingXs),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = expensePaidByLabel(payerName, participantCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = formatToman(expense.amount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
            )
        }
    }
}

/**
 * One settlement row: who pays whom on the left and the primary-colored amount
 * on the right, as shown in the Figma receipt.
 */
@Composable
private fun TransferCard(
    fromName: String,
    toName: String,
    amount: Long,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.ButtonHeight - Dimens.spacingXs)
                .padding(horizontal = Dimens.spacingSm + Dimens.spacingXs),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$fromName pays $toName",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = formatToman(amount),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Preview(name = "Receipt", showBackground = true)
@Composable
private fun ReceiptPreview() {
    ExpenseSplitTheme {
        val sara = Member(id = "sara", name = "Sara")
        val ali = Member(id = "ali", name = "Ali")
        val nima = Member(id = "nima", name = "Nima")
        val group = Group(
            id = "preview",
            name = "Northern trip",
            members = listOf(sara, ali, nima),
            expenses = listOf(
                Expense(
                    id = "expense-1",
                    title = "Taxi fare",
                    amount = 90_000L,
                    paidById = sara.id,
                    participantIds = listOf(sara.id, ali.id, nima.id),
                ),
                Expense(
                    id = "expense-2",
                    title = "Lunch",
                    amount = 60_000L,
                    paidById = ali.id,
                    participantIds = listOf(sara.id, ali.id, nima.id),
                ),
            ),
        )
        ReceiptContent(group = group, onBack = {}, onAddExpense = {})
    }
}
