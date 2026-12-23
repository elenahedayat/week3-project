package com.mse.expensesplit

import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.GroupStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GroupStoreTest {

    @Test
    fun `newly created group starts with no members and no expenses`() {
        val group = GroupStore.createGroup("سفر شمال")
        val stored = GroupStore.groupById(group.id)

        assertNotNull(stored)
        assertEquals("سفر شمال", stored?.name)
        assertTrue(stored?.members.orEmpty().isEmpty())
        assertTrue(stored?.expenses.orEmpty().isEmpty())
    }

    @Test
    fun `members and expenses are written only to the target group`() {
        val first = GroupStore.createGroup("گروه اول")
        val second = GroupStore.createGroup("گروه دوم")

        val sara = GroupStore.addMember(first.id, "سارا")
        val ali = GroupStore.addMember(second.id, "علی")
        val expense = Expense(
            id = "expense-first",
            title = "تاکسی",
            amount = 90_000L,
            paidById = sara.id,
            participantIds = listOf(sara.id),
        )
        GroupStore.addExpense(first.id, expense)

        val storedFirst = GroupStore.groupById(first.id)
        val storedSecond = GroupStore.groupById(second.id)

        assertEquals(listOf(sara), storedFirst?.members)
        assertEquals(listOf(expense), storedFirst?.expenses)
        assertEquals(listOf(ali), storedSecond?.members)
        assertTrue(storedSecond?.expenses.orEmpty().isEmpty())

        GroupStore.removeExpense(first.id, expense.id)

        assertTrue(GroupStore.groupById(first.id)?.expenses.orEmpty().isEmpty())
        assertEquals(listOf(ali), GroupStore.groupById(second.id)?.members)
    }

    @Test
    fun `writes with an unknown group id do not affect any existing group`() {
        val existing = GroupStore.createGroup("گروه موجود")
        val sara = GroupStore.addMember(existing.id, "سارا")
        val groupCountBefore = GroupStore.allGroups().size

        GroupStore.addMember("missing-group-id", "علی")
        GroupStore.addExpense(
            "missing-group-id",
            Expense(
                id = "expense-missing",
                title = "ناهار",
                amount = 50_000L,
                paidById = sara.id,
                participantIds = listOf(sara.id),
            )
        )
        GroupStore.removeExpense("missing-group-id", "expense-missing")

        assertEquals(groupCountBefore, GroupStore.allGroups().size)
        assertNull(GroupStore.groupById("missing-group-id"))
        assertEquals(listOf(sara), GroupStore.groupById(existing.id)?.members)
        assertTrue(GroupStore.groupById(existing.id)?.expenses.orEmpty().isEmpty())
    }
}
