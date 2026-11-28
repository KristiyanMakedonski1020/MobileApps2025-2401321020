package com.mobileapp2025.expensebudget.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.mobileapp2025.expensebudget.data.repository.CategoryRepository
import com.mobileapp2025.expensebudget.data.repository.ExpenseRepository
import com.mobileapp2025.expensebudget.domain.AmountError
import com.mobileapp2025.expensebudget.testutil.FakeCategoryDao
import com.mobileapp2025.expensebudget.testutil.FakeExpenseDao
import com.mobileapp2025.expensebudget.testutil.MainDispatcherRule
import com.mobileapp2025.expensebudget.testutil.TestData
import com.mobileapp2025.expensebudget.ui.addedit.AddEditEvent
import com.mobileapp2025.expensebudget.ui.addedit.AddEditExpenseViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AddEditExpenseViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val categoryDao = FakeCategoryDao()
    private val expenseDao = FakeExpenseDao(categoryDao)

    @Before
    fun setUp() {
        categoryDao.categories.value = listOf(TestData.food, TestData.transport)
    }

    private fun createViewModel(expenseId: Long = AddEditExpenseViewModel.NEW_EXPENSE_ID) =
        AddEditExpenseViewModel(
            ExpenseRepository(expenseDao),
            CategoryRepository(categoryDao, expenseDao),
            SavedStateHandle(mapOf("expenseId" to expenseId)),
        )

    @Test
    fun `invalid amount shows an error and saves nothing`() = runTest {
        val viewModel = createViewModel()
        viewModel.selectCategory(1)

        viewModel.save("abc", "")

        assertEquals(AmountError.NOT_A_NUMBER, viewModel.errors.value.amount)
        assertTrue(expenseDao.expenses.value.isEmpty())
    }

    @Test
    fun `missing category shows an error and saves nothing`() = runTest {
        val viewModel = createViewModel()

        viewModel.save("10", "")

        assertTrue(viewModel.errors.value.categoryMissing)
        assertTrue(expenseDao.expenses.value.isEmpty())
    }

    @Test
    fun `choosing a category clears the category error`() = runTest {
        val viewModel = createViewModel()
        viewModel.save("10", "")

        viewModel.selectCategory(1)

        assertFalse(viewModel.errors.value.categoryMissing)
    }

    @Test
    fun `too long note is rejected`() = runTest {
        val viewModel = createViewModel()
        viewModel.selectCategory(1)

        viewModel.save("10", "a".repeat(AddEditExpenseViewModel.MAX_NOTE_LENGTH + 1))

        assertTrue(viewModel.errors.value.noteTooLong)
        assertTrue(expenseDao.expenses.value.isEmpty())
    }

    @Test
    fun `editing the amount clears the amount error`() = runTest {
        val viewModel = createViewModel()
        viewModel.selectCategory(1)
        viewModel.save("", "")

        viewModel.clearAmountError()

        assertNull(viewModel.errors.value.amount)
    }

    @Test
    fun `valid input creates an expense and emits Saved`() = runTest {
        val viewModel = createViewModel()
        val chosenDate = 10 * 86_400_000L
        viewModel.selectCategory(1)
        viewModel.selectDate(chosenDate)

        viewModel.events.test {
            viewModel.save("12,50", "  Lunch  ")
            assertEquals(AddEditEvent.Saved, awaitItem())
        }

        val saved = expenseDao.expenses.value.single()
        assertEquals(1_250L, saved.amountCents)
        assertEquals(1L, saved.categoryId)
        assertEquals(chosenDate, saved.date)
        assertEquals("Lunch", saved.note)
    }

    @Test
    fun `new expense mode is not edit mode`() = runTest {
        assertFalse(createViewModel().isEditMode)
    }

    @Test
    fun `edit mode loads the existing expense into the form`() = runTest {
        val id = expenseDao.insert(TestData.expense(categoryId = 2, cents = 3_000, note = "Bus"))

        val viewModel = createViewModel(id)
        val loaded = viewModel.loadedExpense.first { it != null }

        assertTrue(viewModel.isEditMode)
        assertEquals(3_000L, loaded?.amountCents)
        assertEquals(2L, viewModel.selectedCategoryId.value)
    }

    @Test
    fun `edit mode updates the same expense`() = runTest {
        val id = expenseDao.insert(TestData.expense(categoryId = 2, cents = 3_000, note = "Bus"))
        val viewModel = createViewModel(id)

        viewModel.events.test {
            viewModel.save("20", "")
            assertEquals(AddEditEvent.Saved, awaitItem())
        }

        val updated = expenseDao.expenses.value.single()
        assertEquals(id, updated.id)
        assertEquals(2_000L, updated.amountCents)
        assertNull(updated.note)
    }

    @Test
    fun `delete removes the expense and emits Deleted`() = runTest {
        val id = expenseDao.insert(TestData.expense())
        val viewModel = createViewModel(id)

        viewModel.events.test {
            viewModel.delete()
            assertEquals(AddEditEvent.Deleted, awaitItem())
        }

        assertTrue(expenseDao.expenses.value.isEmpty())
    }

    @Test
    fun `unknown expense id emits NotFound`() = runTest {
        val viewModel = createViewModel(99)

        viewModel.events.test {
            assertEquals(AddEditEvent.NotFound, awaitItem())
        }
    }
}