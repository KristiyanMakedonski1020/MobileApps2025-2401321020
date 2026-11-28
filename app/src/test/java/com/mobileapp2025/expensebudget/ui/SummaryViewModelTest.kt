package com.mobileapp2025.expensebudget.ui

import androidx.lifecycle.SavedStateHandle
import com.mobileapp2025.expensebudget.data.repository.CategoryRepository
import com.mobileapp2025.expensebudget.data.repository.ExpenseRepository
import com.mobileapp2025.expensebudget.domain.BudgetStatus
import com.mobileapp2025.expensebudget.testutil.FakeCategoryDao
import com.mobileapp2025.expensebudget.testutil.FakeExpenseDao
import com.mobileapp2025.expensebudget.testutil.MainDispatcherRule
import com.mobileapp2025.expensebudget.testutil.TestData
import com.mobileapp2025.expensebudget.ui.summary.SummaryViewModel
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SummaryViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val categoryDao = FakeCategoryDao()
    private val expenseDao = FakeExpenseDao(categoryDao)
    private lateinit var viewModel: SummaryViewModel

    @Before
    fun setUp() {
        categoryDao.categories.value = listOf(TestData.food, TestData.transport)
        viewModel = SummaryViewModel(
            ExpenseRepository(expenseDao),
            CategoryRepository(categoryDao, expenseDao),
            SavedStateHandle(),
        )
    }

    @Test
    fun `summary lists categories with shares and budget progress`() = runTest {
        expenseDao.insert(TestData.expense(categoryId = 1, cents = 4_000))
        expenseDao.insert(TestData.expense(categoryId = 2, cents = 6_000))

        val state = viewModel.uiState.first { it.items.size == 2 }

        assertEquals(10_000L, state.totalCents)
        assertEquals(listOf("Transport", "Food"), state.items.map { it.name })
        assertEquals(60, state.items[0].percentOfTotal)
        assertEquals(40, state.items[1].budgetPercent)
        assertEquals(BudgetStatus.OK, state.items[1].status)
    }

    @Test
    fun `previous month keeps only categories with a budget`() = runTest {
        expenseDao.insert(TestData.expense(categoryId = 2, cents = 6_000))
        val previous = YearMonth.now().minusMonths(1)

        viewModel.previousMonth()
        val state = viewModel.uiState.first { it.month == previous }

        assertEquals(0L, state.totalCents)
        assertEquals(listOf("Food"), state.items.map { it.name })
    }

    @Test
    fun `next month after previous month returns to the current one`() = runTest {
        expenseDao.insert(TestData.expense(categoryId = 1, cents = 1_000))

        viewModel.previousMonth()
        viewModel.nextMonth()
        val state = viewModel.uiState.first { it.month == YearMonth.now() && it.items.isNotEmpty() }

        assertEquals(1_000L, state.totalCents)
    }
}
