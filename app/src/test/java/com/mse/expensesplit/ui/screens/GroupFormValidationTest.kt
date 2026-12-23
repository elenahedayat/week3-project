package com.mse.expensesplit.ui.screens

import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Member
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupFormValidationTest {

    private val sara = Member(id = "sara", name = "سارا")
    private val ali = Member(id = "ali", name = "علی")
    private val nima = Member(id = "nima", name = "نیما")
    private val members = listOf(sara, ali, nima)

    @Test
    fun `valid form builds trimmed draft with unique participants in member order`() {
        val validation = validateExpenseForm(
            title = "  تاکسی  ",
            amountInput = "90000",
            payerId = ali.id,
            participantIds = listOf(nima.id, sara.id, nima.id),
            members = members,
        )

        assertTrue(validation.isValid)
        assertEquals(ExpenseFormErrors(), validation.errors)
        assertEquals(
            ExpenseDraft(
                title = "تاکسی",
                amount = 90_000L,
                paidById = ali.id,
                participantIds = listOf(sara.id, nima.id),
            ),
            validation.draft,
        )
    }

    @Test
    fun `payer-only participant is a valid expense`() {
        val validation = validateExpenseForm(
            title = "بلیت",
            amountInput = "45000",
            payerId = nima.id,
            participantIds = listOf(nima.id),
            members = members,
        )

        assertTrue(validation.isValid)
        assertEquals(listOf(nima.id), validation.draft?.participantIds)
    }

    @Test
    fun `blank or whitespace title is rejected`() {
        for (title in listOf("", "   ", "\t")) {
            val validation = validateExpenseForm(
                title = title,
                amountInput = "1000",
                payerId = sara.id,
                participantIds = listOf(sara.id),
                members = members,
            )

            assertNull(validation.draft)
            assertFalse(validation.isValid)
            assertEquals(TitleError.REQUIRED, validation.errors.title)
            assertNull(validation.errors.amount)
            assertNull(validation.errors.payer)
            assertNull(validation.errors.participants)
        }
    }

    @Test
    fun `missing or foreign payer is rejected on the payer field`() {
        val missing = validateExpenseForm(
            title = "ناهار",
            amountInput = "50000",
            payerId = null,
            participantIds = listOf(sara.id),
            members = members,
        )
        assertNull(missing.draft)
        assertEquals(PayerError.REQUIRED, missing.errors.payer)

        val foreign = validateExpenseForm(
            title = "ناهار",
            amountInput = "50000",
            payerId = "not-a-member",
            participantIds = listOf(sara.id),
            members = members,
        )
        assertNull(foreign.draft)
        assertEquals(PayerError.NOT_IN_GROUP, foreign.errors.payer)
        assertNull(foreign.errors.title)
        assertNull(foreign.errors.amount)
        assertNull(foreign.errors.participants)
    }

    @Test
    fun `participants must be a non-empty selection from the current group`() {
        val none = validateExpenseForm(
            title = "ناهار",
            amountInput = "50000",
            payerId = sara.id,
            participantIds = emptyList(),
            members = members,
        )
        assertNull(none.draft)
        assertEquals(ParticipantsError.NONE_SELECTED, none.errors.participants)

        val foreignOnly = validateExpenseForm(
            title = "ناهار",
            amountInput = "50000",
            payerId = sara.id,
            participantIds = listOf("ghost"),
            members = members,
        )
        assertNull(foreignOnly.draft)
        assertEquals(ParticipantsError.UNKNOWN_MEMBER, foreignOnly.errors.participants)

        val mixed = validateExpenseForm(
            title = "ناهار",
            amountInput = "50000",
            payerId = sara.id,
            participantIds = listOf(sara.id, "ghost"),
            members = members,
        )
        assertNull(mixed.draft)
        assertEquals(ParticipantsError.UNKNOWN_MEMBER, mixed.errors.participants)
    }

    @Test
    fun `empty form reports an error on every field`() {
        val validation = validateExpenseForm(
            title = "",
            amountInput = "",
            payerId = null,
            participantIds = emptyList(),
            members = members,
        )

        assertNull(validation.draft)
        assertEquals(TitleError.REQUIRED, validation.errors.title)
        assertEquals(AmountError.REQUIRED, validation.errors.amount)
        assertEquals(PayerError.REQUIRED, validation.errors.payer)
        assertEquals(ParticipantsError.NONE_SELECTED, validation.errors.participants)
    }

    @Test
    fun `empty group cannot produce a draft`() {
        val validation = validateExpenseForm(
            title = "تاکسی",
            amountInput = "1000",
            payerId = "ghost",
            participantIds = listOf("ghost"),
            members = emptyList(),
        )

        assertNull(validation.draft)
        assertNull(validation.errors.title)
        assertNull(validation.errors.amount)
        assertEquals(PayerError.NOT_IN_GROUP, validation.errors.payer)
        assertEquals(ParticipantsError.UNKNOWN_MEMBER, validation.errors.participants)
    }

    @Test
    fun `amount accepts ASCII Persian and Arabic-Indic digits`() {
        assertEquals(AmountValidation(90000L, null), validateTomanAmount("90000"))
        assertEquals(AmountValidation(90000L, null), validateTomanAmount("۹۰۰۰۰"))
        assertEquals(AmountValidation(90000L, null), validateTomanAmount("٩٠٠٠٠"))
        assertEquals(AmountValidation(42L, null), validateTomanAmount(" 0042 "))
    }

    @Test
    fun `amount rejects blank zero invalid and out-of-range values`() {
        assertEquals(AmountError.REQUIRED, validateTomanAmount("").error)
        assertEquals(AmountError.REQUIRED, validateTomanAmount("   ").error)
        assertEquals(AmountError.NOT_POSITIVE, validateTomanAmount("0").error)
        assertEquals(AmountError.NOT_POSITIVE, validateTomanAmount("۰۰۰").error)
        assertEquals(AmountError.INVALID, validateTomanAmount("-5").error)
        assertEquals(AmountError.INVALID, validateTomanAmount("1.5").error)
        assertEquals(AmountError.INVALID, validateTomanAmount("12a").error)
        assertEquals(AmountError.INVALID, validateTomanAmount("1,000").error)
        assertEquals(AmountError.OUT_OF_RANGE, validateTomanAmount("9223372036854775808").error)
        assertEquals(AmountError.OUT_OF_RANGE, validateTomanAmount("999999999999999999999999999999").error)

        for (raw in listOf("", "0", "-5", "1.5", "12a", "9223372036854775808")) {
            val result = validateTomanAmount(raw)
            assertNull(result.amount)
            assertNotNull(result.error)
        }
    }

    @Test
    fun `amount accepts the maximum Long boundary`() {
        val result = validateTomanAmount(Long.MAX_VALUE.toString())

        assertNull(result.error)
        assertEquals(Long.MAX_VALUE, result.amount)
    }

    @Test
    fun `expense that would overflow the group total is rejected on the amount field`() {
        val existing = listOf(
            Expense(title = "اول", amount = Long.MAX_VALUE - 10L, paidById = sara.id, participantIds = listOf(sara.id))
        )

        val tooLarge = validateExpenseForm(
            title = "دوم",
            amountInput = "11",
            payerId = sara.id,
            participantIds = listOf(sara.id),
            members = members,
            existingExpenses = existing,
        )
        assertNull(tooLarge.draft)
        assertEquals(AmountError.TOTAL_OUT_OF_RANGE, tooLarge.errors.amount)
        assertNull(tooLarge.errors.title)
        assertNull(tooLarge.errors.payer)
        assertNull(tooLarge.errors.participants)

        val fitsExactly = validateExpenseForm(
            title = "دوم",
            amountInput = "10",
            payerId = sara.id,
            participantIds = listOf(sara.id),
            members = members,
            existingExpenses = existing,
        )
        assertTrue(fitsExactly.isValid)
        assertEquals(10L, fitsExactly.draft?.amount)
    }

    @Test
    fun `member name validation rejects blank and whitespace only names`() {
        assertEquals(MemberNameError.BLANK, validateMemberName(""))
        assertEquals(MemberNameError.BLANK, validateMemberName("   "))
        assertNull(validateMemberName("سارا"))
    }

    @Test
    fun `duplicate member names get unique labels while unique names stay unchanged`() {
        val labels = memberDisplayLabels(
            listOf(
                sara,
                Member(id = "sara-2", name = "سارا"),
                ali,
            )
        )

        assertEquals(3, labels.values.toSet().size)
        assertEquals("سارا (1)", labels[sara.id])
        assertEquals("سارا (2)", labels["sara-2"])
        assertEquals("علی", labels[ali.id])
    }

    @Test
    fun `number formatting uses ASCII digits and comma thousands separators`() {
        assertEquals("0", formatNumber(0L))
        assertEquals("90,000", formatNumber(90_000L))
        assertEquals("1,234,567", formatNumber(1_234_567L))
        assertEquals("150,000 tomans", formatToman(150_000L))
        assertEquals("9,223,372,036,854,775,807", formatNumber(Long.MAX_VALUE))
        assertEquals("-1,000", formatNumber(-1_000L))
    }

    @Test
    fun `validation messages use the exact Figma copy`() {
        assertEquals("Enter an expense title.", TitleError.REQUIRED.message())
        assertEquals(
            "Enter a whole amount greater than zero.",
            AmountError.REQUIRED.message(),
        )
        assertEquals(
            "Enter a whole amount greater than zero.",
            AmountError.NOT_POSITIVE.message(),
        )
        assertEquals(
            "Enter a whole amount greater than zero.",
            AmountError.INVALID.message(),
        )
        assertEquals("Select who paid.", PayerError.REQUIRED.message())
        assertEquals(
            "Select at least one participant.",
            ParticipantsError.NONE_SELECTED.message(),
        )
        assertEquals(
            "Enter a name to add a member.",
            MemberNameError.BLANK.message(),
        )
    }

    @Test
    fun `receipt supporting line matches Figma wording`() {
        assertEquals("Paid by Sara · 3 participants", expensePaidByLabel("Sara", 3))
        assertEquals("Paid by Ali · 1 participant", expensePaidByLabel("Ali", 1))
    }

    @Test
    fun `total expenses sums normally and reports overflow safely`() {
        val taxi = Expense(title = "تاکسی", amount = 90_000L, paidById = sara.id, participantIds = listOf(sara.id))
        val lunch = Expense(title = "ناهار", amount = 60_000L, paidById = ali.id, participantIds = listOf(ali.id))

        assertEquals(0L, totalExpensesSafely(emptyList()))
        assertEquals(150_000L, totalExpensesSafely(listOf(taxi, lunch)))

        val maxOne = Expense(title = "یک", amount = Long.MAX_VALUE, paidById = sara.id, participantIds = listOf(sara.id))
        val maxTwo = Expense(title = "دو", amount = Long.MAX_VALUE, paidById = ali.id, participantIds = listOf(ali.id))
        assertNull(totalExpensesSafely(listOf(maxOne, maxTwo)))
    }
}
