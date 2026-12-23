package com.mse.expensesplit

import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.SettlementCalculator
import com.mse.expensesplit.data.Transfer
import com.mse.expensesplit.ui.screens.formatToman
import com.mse.expensesplit.ui.screens.totalExpensesSafely
import com.mse.expensesplit.ui.screens.validateExpenseForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Logic-level coverage of the mandatory reference scenario and the three
 * receipt states (no expenses, no debt, outstanding transfers).
 */
class GroupFlowScenarioTest {

    @Test
    fun `mandatory reference scenario rejects an incomplete form then settles a taxi expense`() {
        val group = GroupStore.createGroup("Northern trip")
        GroupStore.addMember(group.id, "Sara")
        GroupStore.addMember(group.id, "Ali")
        GroupStore.addMember(group.id, "Nima")

        val beforeSubmit = GroupStore.groupById(group.id)
        assertNotNull(beforeSubmit)
        val incomplete = validateExpenseForm(
            title = "",
            amountInput = "",
            payerId = null,
            participantIds = emptyList(),
            members = beforeSubmit!!.members,
            existingExpenses = beforeSubmit.expenses,
        )
        assertNull(incomplete.draft)
        assertTrue(GroupStore.groupById(group.id)?.expenses.orEmpty().isEmpty())

        val latest = GroupStore.groupById(group.id)!!
        val sara = latest.members.first { it.name == "Sara" }
        val valid = validateExpenseForm(
            title = "Taxi fare",
            amountInput = "90000",
            payerId = sara.id,
            participantIds = latest.members.map { it.id },
            members = latest.members,
            existingExpenses = latest.expenses,
        )
        val draft = valid.draft
        assertNotNull(draft)
        GroupStore.addExpense(
            group.id,
            Expense(
                title = draft!!.title,
                amount = draft.amount,
                paidById = draft.paidById,
                participantIds = draft.participantIds,
            ),
        )

        val stored = GroupStore.groupById(group.id)!!
        val total = totalExpensesSafely(stored.expenses)
        assertEquals(90_000L, total)
        assertEquals("90,000 tomans", formatToman(total!!))
        val ali = stored.members.first { it.name == "Ali" }
        val nima = stored.members.first { it.name == "Nima" }
        assertEquals(
            listOf(
                Transfer(fromId = ali.id, toId = sara.id, amount = 30_000L),
                Transfer(fromId = nima.id, toId = sara.id, amount = 30_000L),
            ),
            SettlementCalculator.calculateTransfers(stored.members, stored.expenses),
        )
    }

    @Test
    fun `empty receipt state has a zero total and no transfers`() {
        val group = GroupStore.createGroup("Empty trip")
        GroupStore.addMember(group.id, "Sara")

        val stored = GroupStore.groupById(group.id)!!
        assertTrue(stored.expenses.isEmpty())
        assertEquals(0L, totalExpensesSafely(stored.expenses))
        assertEquals("0 tomans", formatToman(0L))
        assertTrue(
            SettlementCalculator.calculateTransfers(stored.members, stored.expenses).isEmpty(),
        )
    }

    @Test
    fun `no-debt state keeps expenses but produces no transfers`() {
        val group = GroupStore.createGroup("Settled trip")
        val sara = GroupStore.addMember(group.id, "Sara")
        GroupStore.addExpense(
            group.id,
            Expense(
                title = "Coffee",
                amount = 12_000L,
                paidById = sara.id,
                participantIds = listOf(sara.id),
            ),
        )

        val stored = GroupStore.groupById(group.id)!!
        assertEquals(12_000L, totalExpensesSafely(stored.expenses))
        assertTrue(
            SettlementCalculator.calculateTransfers(stored.members, stored.expenses).isEmpty(),
        )
    }
}
