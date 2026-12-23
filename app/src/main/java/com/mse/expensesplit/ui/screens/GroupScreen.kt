package com.mse.expensesplit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Group
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.Member
import com.mse.expensesplit.ui.components.NumberInput
import com.mse.expensesplit.ui.components.PrimaryButton
import com.mse.expensesplit.ui.components.SecondaryButton
import com.mse.expensesplit.ui.components.SelectInput
import com.mse.expensesplit.ui.components.TextInput
import com.mse.expensesplit.ui.theme.Dimens
import com.mse.expensesplit.ui.theme.ExpenseSplitTheme

/** Figma "Add member" minimum width; the original button's 24dp padding may require extra room. */
private val AddMemberButtonWidth = 120.dp

/** Figma error-frame participant row pitch (pixel-derived, approximately 43dp). */
private val ErrorParticipantRowHeight = 43.dp

/** Shifts the Material checkbox box up by 1dp to align its center with Figma. */
private val CheckboxVerticalOffset = (-1).dp

/** Material3 draws a 20dp checkbox box; Figma uses 18dp normally and about 20.3dp in the error frame. */
private const val NormalCheckboxScale = 18f / 20f
private const val ErrorCheckboxScale = 20.3f / 20f

/**
 * Add Expense screen of one group, opened from Home via the `group/{groupId}`
 * route. Every read and write uses [groupId], so an expense can only ever be
 * attached to the exact group whose screen was opened.
 *
 * The layout, copy, and states follow the Figma "Add Expense" (`26:2`) and
 * "Add Expense - Errors" (`26:99`) frames.
 */
@Composable
fun GroupScreen(
    groupId: String,
    onBack: () -> Unit = {},
    onExpenseSaved: () -> Unit = {},
) {
    val group = GroupStore.groupById(groupId)
    if (group == null) {
        MissingGroupScreen(title = "Add expense", onBack = onBack)
    } else {
        AddExpenseScreen(
            group = group,
            groupId = groupId,
            onBack = onBack,
            onExpenseSaved = onExpenseSaved,
        )
    }
}

/**
 * Expense form for one group. All form state is scoped to [groupId] so opening
 * another group never carries over input from a previous group.
 */
@Composable
private fun AddExpenseScreen(
    group: Group,
    groupId: String,
    onBack: () -> Unit,
    onExpenseSaved: () -> Unit,
) {
    var title by rememberSaveable(groupId) { mutableStateOf("") }
    var amountInput by rememberSaveable(groupId) { mutableStateOf("") }
    var payerId by rememberSaveable(groupId) { mutableStateOf<String?>(null) }
    var participantIds by rememberSaveable(groupId) { mutableStateOf<List<String>>(emptyList()) }
    var memberName by rememberSaveable(groupId) { mutableStateOf("") }
    var showErrors by rememberSaveable(groupId) { mutableStateOf(false) }
    var memberErrorRequested by rememberSaveable(groupId) { mutableStateOf(false) }

    val validation = validateExpenseForm(
        title = title,
        amountInput = amountInput,
        payerId = payerId,
        participantIds = participantIds,
        members = group.members,
        existingExpenses = group.expenses,
    )
    val memberIds = group.members.map { it.id }.toSet()
    val selectedPayerId = payerId?.takeIf { it in memberIds }
    val payerLabels = memberDisplayLabels(group.members)
    val payerOptions = group.members.map { payerLabels.getValue(it.id) }
    val optionToMemberId = group.members.associate { payerLabels.getValue(it.id) to it.id }

    val showTitleError = showErrors && validation.errors.title != null
    val showAmountError = showErrors && validation.errors.amount != null
    val showPayerError = showErrors && validation.errors.payer != null
    val showParticipantsError = showErrors && validation.errors.participants != null
    val showMemberError = memberName.isBlank() && (showErrors || memberErrorRequested)
    val hasVisibleError = showTitleError || showAmountError || showPayerError ||
        showParticipantsError || showMemberError
    // OutlinedTextField reserves an 8dp top inset around its 56dp visible box.
    // Using 4dp/8dp gaps keeps the field borders at Figma's 32dp/16dp pitch.
    val sectionSpacing = if (hasVisibleError) {
        Dimens.spacingXs
    } else {
        Dimens.spacingSm
    }

    val saveExpense: () -> Unit = {
        val latestGroup = GroupStore.groupById(groupId)
        if (latestGroup != null) {
            val latestValidation = validateExpenseForm(
                title = title,
                amountInput = amountInput,
                payerId = payerId,
                participantIds = participantIds,
                members = latestGroup.members,
                existingExpenses = latestGroup.expenses,
            )
            val draft = latestValidation.draft
            if (draft == null) {
                showErrors = true
            } else {
                GroupStore.addExpense(
                    groupId,
                    Expense(
                        title = draft.title,
                        amount = draft.amount,
                        paidById = draft.paidById,
                        participantIds = draft.participantIds,
                    ),
                )
                title = ""
                amountInput = ""
                payerId = null
                participantIds = emptyList()
                memberName = ""
                showErrors = false
                memberErrorRequested = false
                onExpenseSaved()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = { BackTitleTopBar(title = "Add expense", onBack = onBack) },
        bottomBar = {
            BottomActionBar {
                PrimaryButton(
                    text = "Save expense",
                    onClick = saveExpense,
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
            verticalArrangement = Arrangement.spacedBy(sectionSpacing),
        ) {
            Text(
                text = group.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Column {
                InputErrorTheme(isError = showTitleError) {
                    TextInput(
                        label = "Expense title",
                        value = title,
                        onValueChange = { title = it },
                        isError = showTitleError,
                    )
                }
                if (showTitleError) {
                    FieldError(message = validation.errors.title.message(), indented = true)
                }
            }

            Column {
                InputErrorTheme(isError = showAmountError) {
                    NumberInput(
                        label = "Amount (tomans)",
                        value = amountInput,
                        onValueChange = { amountInput = it },
                        isError = showAmountError,
                    )
                }
                if (showAmountError) {
                    FieldError(message = validation.errors.amount.message(), indented = true)
                }
            }

            Column {
                InputErrorTheme(isError = showPayerError) {
                    SelectInput(
                        label = "Payer",
                        options = payerOptions,
                        selectedOption = selectedPayerId?.let { payerLabels[it] },
                        onOptionSelected = { selectedLabel ->
                            payerId = optionToMemberId[selectedLabel]
                        },
                        isError = showPayerError,
                    )
                }
                if (showPayerError) {
                    FieldError(message = validation.errors.payer.message(), indented = true)
                }
            }

            Column(modifier = Modifier.padding(top = Dimens.spacingSm)) {
                Text(
                    text = "Split among",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(Dimens.spacingXs))
                Text(
                    text = "Split equally among selected members.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                group.members.forEach { member ->
                    val checked = member.id in participantIds
                    ParticipantRow(
                        label = member.name,
                        checked = checked,
                        isError = showParticipantsError,
                        onCheckedChange = { isChecked ->
                            participantIds = if (isChecked) {
                                (participantIds + member.id).distinct()
                            } else {
                                participantIds.filterNot { it == member.id }
                            }
                        },
                    )
                }
                if (showParticipantsError) {
                    FieldError(
                        message = validation.errors.participants.message(),
                        indented = false,
                    )
                }
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    InputErrorTheme(isError = showMemberError) {
                        TextInput(
                            label = "Member name",
                            value = memberName,
                            onValueChange = { newValue ->
                                memberName = newValue
                                if (newValue.isNotBlank()) {
                                    memberErrorRequested = false
                                }
                            },
                            modifier = Modifier
                                .weight(1f),
                            isError = showMemberError,
                        )
                    }
                    SecondaryButton(
                        text = "Add member",
                        onClick = {
                            if (validateMemberName(memberName) != null) {
                                memberErrorRequested = true
                            } else {
                                val latestGroup = GroupStore.groupById(groupId)
                                if (latestGroup != null) {
                                    GroupStore.addMember(groupId, memberName.trim())
                                    memberName = ""
                                    memberErrorRequested = false
                                }
                            }
                        },
                        // Center the 48dp pill on the input's 56dp visible box.
                        modifier = Modifier
                            .widthIn(min = AddMemberButtonWidth)
                            .padding(top = Dimens.spacingSm),
                    )
                }
                if (showMemberError) {
                    FieldError(message = MemberNameError.BLANK.message(), indented = true)
                }
            }
        }
    }
}

/**
 * Recolors the actual Material3 OutlinedTextField border, label, caret, and
 * trailing icon for one errored input. The locked input components always
 * construct OutlinedTextField with `isError = false`, so their active
 * focused/unfocused colors come from `primary`, `outline`, and
 * `onSurfaceVariant`. Remapping only those roles inside this field's subtree
 * leaves typography, shapes, entered text (`onSurface`), and non-error inputs
 * unchanged.
 */
@Composable
private fun InputErrorTheme(
    isError: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val fieldColorScheme = remember(colorScheme, isError) {
        if (isError) {
            colorScheme.copy(
                primary = colorScheme.error,
                outline = colorScheme.error,
                onSurfaceVariant = colorScheme.error,
            )
        } else {
            colorScheme
        }
    }
    MaterialTheme(
        colorScheme = fieldColorScheme,
        typography = MaterialTheme.typography,
        shapes = MaterialTheme.shapes,
        content = content,
    )
}

/**
 * One participant checkbox row: 48dp tall in the normal state and 43dp in the
 * error state, with a 20dp Material checkbox centred in a 24dp slot aligned
 * with the 16dp screen padding, followed by the member name.
 */
@Composable
private fun ParticipantRow(
    label: String,
    checked: Boolean,
    isError: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(
                min = if (isError) {
                    ErrorParticipantRowHeight
                } else {
                    Dimens.spacingLg + Dimens.spacingLg
                },
            )
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(Dimens.spacingLg),
            contentAlignment = Alignment.Center,
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                modifier = Modifier
                    .offset(y = CheckboxVerticalOffset)
                    .scale(if (isError) ErrorCheckboxScale else NormalCheckboxScale),
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                    uncheckedColor = if (isError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ),
            )
        }
        Spacer(modifier = Modifier.width(Dimens.spacingSm + Dimens.spacingXs))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Field-level validation message shown below its input. Input helpers are
 * indented to the field's inner text inset; the participant helper aligns with
 * the screen padding instead, as in the Figma error frame.
 */
@Composable
private fun FieldError(
    message: String,
    indented: Boolean,
) {
    val indentModifier = if (indented) {
        Modifier.padding(start = Dimens.spacingMd)
    } else {
        Modifier
    }
    Text(
        text = message,
        modifier = indentModifier.padding(top = Dimens.spacingXs),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.error,
    )
}

@Preview(name = "Add expense", showBackground = true)
@Composable
private fun AddExpensePreview() {
    ExpenseSplitTheme {
        val sara = Member(id = "sara", name = "Sara")
        val ali = Member(id = "ali", name = "Ali")
        val nima = Member(id = "nima", name = "Nima")
        val group = Group(
            id = "preview",
            name = "Northern trip",
            members = listOf(sara, ali, nima),
            expenses = emptyList(),
        )
        AddExpenseScreen(
            group = group,
            groupId = group.id,
            onBack = {},
            onExpenseSaved = {},
        )
    }
}
