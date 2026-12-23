package com.mse.expensesplit.ui.screens

import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Member

/**
 * Why a member name was rejected.
 */
enum class MemberNameError {
    BLANK,
}

/**
 * Why an expense title was rejected.
 */
enum class TitleError {
    REQUIRED,
}

/**
 * Why an amount input was rejected.
 */
enum class AmountError {
    REQUIRED,
    NOT_POSITIVE,
    INVALID,
    OUT_OF_RANGE,
    TOTAL_OUT_OF_RANGE,
}

/**
 * Why the selected payer was rejected.
 */
enum class PayerError {
    REQUIRED,
    NOT_IN_GROUP,
}

/**
 * Why the participant selection was rejected.
 */
enum class ParticipantsError {
    NONE_SELECTED,
    UNKNOWN_MEMBER,
}

/**
 * Result of parsing an amount field: either a positive [amount] or an [error].
 */
data class AmountValidation(
    val amount: Long?,
    val error: AmountError?,
)

/**
 * Field-specific validation errors of the expense form. A null field is valid.
 */
data class ExpenseFormErrors(
    val title: TitleError? = null,
    val amount: AmountError? = null,
    val payer: PayerError? = null,
    val participants: ParticipantsError? = null,
)

/**
 * A fully validated expense ready to be stored. [participantIds] are unique,
 * belong to the group, and follow the group's member order so remainder tomans
 * are always assigned deterministically.
 */
data class ExpenseDraft(
    val title: String,
    val amount: Long,
    val paidById: String,
    val participantIds: List<String>,
)

/**
 * Outcome of validating the expense form. [draft] is non-null only when every
 * field is valid, so callers cannot save a partially valid expense.
 */
data class ExpenseValidation(
    val draft: ExpenseDraft?,
    val errors: ExpenseFormErrors,
) {
    val isValid: Boolean get() = draft != null
}

/**
 * Validates a member name and returns null when it can be stored.
 */
fun validateMemberName(raw: String): MemberNameError? =
    if (raw.isBlank()) MemberNameError.BLANK else null

/**
 * Parses a whole-toman amount from ASCII, Persian, or Arabic-Indic digits.
 * Rejects blank, non-digit, non-positive, and out-of-[Long]-range values
 * without throwing.
 */
fun validateTomanAmount(raw: String): AmountValidation {
    val text = raw.trim()
    if (text.isEmpty()) {
        return AmountValidation(amount = null, error = AmountError.REQUIRED)
    }

    val asciiDigits = StringBuilder(text.length)
    for (character in text) {
        val digit = decimalDigit(character) ?: return AmountValidation(
            amount = null,
            error = AmountError.INVALID,
        )
        asciiDigits.append(('0' + digit))
    }

    val amount = asciiDigits.toString().toLongOrNull()
        ?: return AmountValidation(amount = null, error = AmountError.OUT_OF_RANGE)
    if (amount <= 0L) {
        return AmountValidation(amount = null, error = AmountError.NOT_POSITIVE)
    }
    return AmountValidation(amount = amount, error = null)
}

/**
 * Validates the whole expense form against the group's current [members].
 * Every failure is reported on its own field, and no draft is produced unless
 * all fields are valid and reference members of this group.
 */
fun validateExpenseForm(
    title: String,
    amountInput: String,
    payerId: String?,
    participantIds: Collection<String>,
    members: List<Member>,
    existingExpenses: List<Expense> = emptyList(),
): ExpenseValidation {
    val memberIds = members.mapTo(HashSet()) { it.id }

    val titleError = if (title.isBlank()) TitleError.REQUIRED else null

    val amountResult = validateTomanAmount(amountInput)
    val amountError = amountResult.error ?: if (
        wouldExceedGroupTotal(existingExpenses, requireNotNull(amountResult.amount))
    ) {
        AmountError.TOTAL_OUT_OF_RANGE
    } else {
        null
    }

    val payerError = when {
        payerId.isNullOrBlank() -> PayerError.REQUIRED
        payerId !in memberIds -> PayerError.NOT_IN_GROUP
        else -> null
    }

    val participantsError = when {
        participantIds.isEmpty() -> ParticipantsError.NONE_SELECTED
        participantIds.any { it !in memberIds } -> ParticipantsError.UNKNOWN_MEMBER
        else -> null
    }

    val errors = ExpenseFormErrors(
        title = titleError,
        amount = amountError,
        payer = payerError,
        participants = participantsError,
    )

    val draft = if (errors.title == null && errors.amount == null &&
        errors.payer == null && errors.participants == null
    ) {
        val selectedIds = participantIds.toSet()
        ExpenseDraft(
            title = title.trim(),
            amount = requireNotNull(amountResult.amount),
            paidById = requireNotNull(payerId),
            participantIds = members.filter { it.id in selectedIds }.map { it.id },
        )
    } else {
        null
    }

    return ExpenseValidation(draft = draft, errors = errors)
}

/**
 * Builds a unique display label per member id. Members that share a name get a
 * numbered suffix so [SelectInput] options stay unambiguous.
 */
fun memberDisplayLabels(members: List<Member>): Map<String, String> {
    val nameCounts = members.groupingBy { it.name }.eachCount()
    val seenCounts = mutableMapOf<String, Int>()
    return members.associate { member ->
        val label = if (nameCounts.getValue(member.name) > 1) {
            val position = (seenCounts[member.name] ?: 0) + 1
            seenCounts[member.name] = position
            "${member.name} ($position)"
        } else {
            member.name
        }
        member.id to label
    }
}

/**
 * Formats a whole-toman amount the way the Figma screens show it, e.g.
 * `150,000 tomans`.
 */
fun formatToman(amount: Long): String = "${formatNumber(amount)} tomans"

/**
 * Formats a [Long] with ASCII digits and comma thousands separators, matching
 * the amounts and counts shown in the Figma screens.
 */
fun formatNumber(value: Long): String {
    val raw = value.toString()
    val isNegative = raw.startsWith("-")
    val digits = if (isNegative) raw.substring(1) else raw
    val grouped = buildString {
        digits.forEachIndexed { index, character ->
            if (index > 0 && (digits.length - index) % 3 == 0) {
                append(',')
            }
            append(character)
        }
    }
    return if (isNegative) "-$grouped" else grouped
}

/**
 * Builds the supporting line of a receipt expense card, e.g.
 * `Paid by Sara · 3 participants`.
 */
fun expensePaidByLabel(payerName: String, participantCount: Int): String {
    val noun = if (participantCount == 1) "participant" else "participants"
    return "Paid by $payerName · $participantCount $noun"
}

/**
 * User-facing validation message for an invalid member name, matching the
 * wording of the Figma error screen.
 */
fun MemberNameError.message(): String = when (this) {
    MemberNameError.BLANK -> "Enter a name to add a member."
}

/**
 * User-facing validation message for an invalid expense title.
 */
fun TitleError.message(): String = when (this) {
    TitleError.REQUIRED -> "Enter an expense title."
}

/**
 * User-facing validation message for an invalid amount. The first three cases
 * share the wording shown in the Figma error screen.
 */
fun AmountError.message(): String = when (this) {
    AmountError.REQUIRED,
    AmountError.NOT_POSITIVE,
    AmountError.INVALID,
    -> "Enter a whole amount greater than zero."
    AmountError.OUT_OF_RANGE -> "Enter an amount within the allowed range."
    AmountError.TOTAL_OUT_OF_RANGE -> "This amount would make the group total too large."
}

/**
 * User-facing validation message for an invalid payer selection.
 */
fun PayerError.message(): String = when (this) {
    PayerError.REQUIRED -> "Select who paid."
    PayerError.NOT_IN_GROUP -> "Select a payer from this group."
}

/**
 * User-facing validation message for an invalid participant selection.
 */
fun ParticipantsError.message(): String = when (this) {
    ParticipantsError.NONE_SELECTED -> "Select at least one participant."
    ParticipantsError.UNKNOWN_MEMBER -> "Select participants from this group."
}

/**
 * Sums recorded expenses, returning null instead of wrapping around when the
 * total would overflow [Long].
 */
fun totalExpensesSafely(expenses: List<Expense>): Long? {
    var total = 0L
    for (expense in expenses) {
        total = try {
            Math.addExact(total, expense.amount)
        } catch (overflow: ArithmeticException) {
            return null
        }
    }
    return total
}

private fun wouldExceedGroupTotal(existingExpenses: List<Expense>, amount: Long): Boolean {
    val existingTotal = totalExpensesSafely(existingExpenses) ?: return true
    return amount > Long.MAX_VALUE - existingTotal
}

private fun decimalDigit(character: Char): Int? = when (character) {
    in '0'..'9' -> character - '0'
    in '۰'..'۹' -> character - '۰'
    in '٠'..'٩' -> character - '٠'
    else -> null
}
