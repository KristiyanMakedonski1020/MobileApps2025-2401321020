package com.mobileapp2025.expensebudget.ui

import androidx.lifecycle.SavedStateHandle
import com.mobileapp2025.expensebudget.data.repository.CategoryRepository
import com.mobileapp2025.expensebudget.data.repository.ExpenseRepository
import com.mobileapp2025.expensebudget.testutil.FakeCategoryDao
import com.mobileapp2025.expensebudget.testutil.FakeExpenseDao
import com.mobileapp2025.expensebudget.testutil.MainDispatcherRule
import com.mobileapp2025.expensebudget.testutil.TestData
import com.mobileapp2025.expensebudget.ui.expenses.ExpensesViewModel
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class ExpensesViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val categoryDao = FakeCategoryDao()
    private val expenseDao = FakeExpenseDao(categoryDao)
    private lateinit var viewModel: ExpensesViewModel

    @Before
    fun setUp() {
        categoryDao.categories.value = listOf(TestData.food, TestData.transport)
        viewModel = ExpensesViewModel(
            ExpenseRepository(expenseDao),
            CategoryRepository(categoryDao, expenseDao),
            SavedStateHandle(),
        )
    }

    @Test
    fun `current month expenses are listed with their total`() = runTest {
        expenseDao.insert(TestData.expense(categoryId = 1, cents = 1_000))
        expenseDao.insert(TestData.expense(categoryId = 2, cents = 2_500))

        val state = viewModel.uiState.first { it.expenses.size == 2 }

        assertEquals(YearMonth.now(), state.month)
        assertEquals(3_500L, state.totalCents)
    }

    @Test
    fun `previous month does not show this months expenses`() = runTest {
        expenseDao.insert(TestData.expense(cents = 1_000))
        val previous = YearMonth.now().minusMonths(1)

        viewModel.previousMonth()
        val state = viewModel.uiState.first { it.month == previous }

        assertTrue(state.expenses.isEmpty())
        assertEquals(0L, state.totalCents)
    }

    @Test
    fun `next month after previous month returns to the current one`() = runTest {
        expenseDao.insert(TestData.expense(cents = 1_000))

        viewModel.previousMonth()
        viewModel.nextMonth()
        val state = viewModel.uiState.first { it.month == YearMonth.now() && it.expenses.size == 1 }

        assertEquals(1_000L, state.totalCents)
    }

    @Test
    fun `budget counts only categories that have a budget`() = runTest {
        expenseDao.insert(TestData.expense(categoryId = 1, cents = 4_000))
        expenseDao.insert(TestData.expense(categoryId = 2, cents = 2_000))

        val state = viewModel.uiState.first { it.expenses.size == 2 }

        assertEquals(6_000L, state.totalCents)
        assertEquals(10_000L, state.budgetCents)
        assertEquals(4_000L, state.budgetSpentCents)
    }

    @Test
    fun `budget is null when no category has one`() = runTest {
        categoryDao.categories.value = listOf(
            TestData.food.copy(monthlyBudgetCents = null),
            TestData.transport,
        )
        expenseDao.insert(TestData.expense(categoryId = 1, cents = 4_000))

        val state = viewModel.uiState.first { it.expenses.size == 1 }

        assertNull(state.budgetCents)
    }

    @Test
    fun `deleted expense can be restored`() = runTest {
        val id = expenseDao.insert(TestData.expense(cents = 1_000))
        val saved = expenseDao.getById(id)!!

        viewModel.deleteExpense(saved)
        assertTrue(expenseDao.expenses.value.isEmpty())

        viewModel.restoreExpense(saved)
        assertEquals(listOf(saved), expenseDao.expenses.value)
    }

    @Test
    fun `report contains the total and every category line`() = runTest {
        expenseDao.insert(TestData.expense(categoryId = 1, cents = 4_000))
        expenseDao.insert(TestData.expense(categoryId = 2, cents = 2_000))
        viewModel.uiState.first { it.expenses.size == 2 }

        val report = viewModel.buildReport()

        assertTrue(report.contains("Total: €60.00"))
        assertTrue(report.contains("- Food: €40.00 / €100.00"))
        assertTrue(report.contains("- Transport: €20.00"))
    }
}
