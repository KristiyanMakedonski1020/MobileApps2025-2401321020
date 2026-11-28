package com.mobileapp2025.expensebudget.testutil

import com.mobileapp2025.expensebudget.data.local.entity.CategoryEntity
import com.mobileapp2025.expensebudget.data.local.entity.ExpenseEntity
import com.mobileapp2025.expensebudget.domain.DateConverter

/** Ready-made objects used by the ViewModel tests. */
object TestData {

    val food = CategoryEntity(id = 1, name = "Food", colorHex = "#4CAF50", monthlyBudgetCents = 10_000)

    val transport = CategoryEntity(id = 2, name = "Transport", colorHex = "#2196F3")

    /** By default the expense is dated today, so it always falls into the current month. */
    fun expense(
        categoryId: Long = 1,
        cents: Long = 1_000,
        date: Long = DateConverter.startOfToday(),
        note: String? = null,
    ) = ExpenseEntity(
        amountCents = cents,
        categoryId = categoryId,
        date = date,
        note = note,
        createdAt = 0L,
    )
}
