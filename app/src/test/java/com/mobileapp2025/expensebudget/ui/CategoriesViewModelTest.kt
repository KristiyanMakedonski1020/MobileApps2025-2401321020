package com.mobileapp2025.expensebudget.ui

import app.cash.turbine.test
import com.mobileapp2025.expensebudget.data.repository.CategoryRepository
import com.mobileapp2025.expensebudget.domain.AmountError
import com.mobileapp2025.expensebudget.domain.CategoryNameError
import com.mobileapp2025.expensebudget.domain.CategoryValidation
import com.mobileapp2025.expensebudget.testutil.FakeCategoryDao
import com.mobileapp2025.expensebudget.testutil.FakeExpenseDao
import com.mobileapp2025.expensebudget.testutil.MainDispatcherRule
import com.mobileapp2025.expensebudget.testutil.TestData
import com.mobileapp2025.expensebudget.ui.categories.CategoriesEvent
import com.mobileapp2025.expensebudget.ui.categories.CategoriesViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val categoryDao = FakeCategoryDao()
    private val expenseDao = FakeExpenseDao(categoryDao)
    private lateinit var viewModel: CategoriesViewModel

    @Before
    fun setUp() {
        categoryDao.categories.value = listOf(TestData.food, TestData.transport)
        viewModel = CategoriesViewModel(CategoryRepository(categoryDao, expenseDao))
    }

    /** The screen always observes the list; the ViewModel needs an active collector to keep it fresh. */
    private fun TestScope.keepCategoriesActive() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.categories.collect { }
        }
    }

    @Test
    fun `categories are exposed sorted by name`() = runTest {
        keepCategoriesActive()

        val list = viewModel.categories.first { it.size == 2 }

        assertEquals(listOf("Food", "Transport"), list.map { it.name })
    }

    @Test
    fun `valid form creates a category`() = runTest {
        keepCategoriesActive()

        val result = viewModel.save(CategoriesViewModel.NEW_CATEGORY_ID, "  Pets ", "#009688", "50")

        assertEquals(CategoryValidation.Valid("Pets", 5_000L), result)
        val created = categoryDao.categories.value.single { it.name == "Pets" }
        assertEquals("#009688", created.colorHex)
        assertEquals(5_000L, created.monthlyBudgetCents)
    }

    @Test
    fun `duplicate name is rejected`() = runTest {
        keepCategoriesActive()

        val result = viewModel.save(CategoriesViewModel.NEW_CATEGORY_ID, "food", "#009688", "")

        assertEquals(CategoryValidation.Invalid(CategoryNameError.DUPLICATE, null), result)
        assertEquals(2, categoryDao.categories.value.size)
    }

    @Test
    fun `invalid budget is rejected`() = runTest {
        keepCategoriesActive()

        val result = viewModel.save(CategoriesViewModel.NEW_CATEGORY_ID, "Pets", "#009688", "abc")

        assertEquals(CategoryValidation.Invalid(null, AmountError.NOT_A_NUMBER), result)
        assertEquals(2, categoryDao.categories.value.size)
    }

    @Test
    fun `editing a category keeps its own name valid and updates the budget`() = runTest {
        keepCategoriesActive()

        val result = viewModel.save(TestData.food.id, "Food", "#4CAF50", "20")

        assertTrue(result is CategoryValidation.Valid)
        assertEquals(2_000L, categoryDao.categories.value.first { it.id == TestData.food.id }.monthlyBudgetCents)
    }

    @Test
    fun `unused category is deleted`() = runTest {
        viewModel.delete(TestData.transport)

        assertEquals(listOf(TestData.food), categoryDao.categories.value)
    }

    @Test
    fun `category used by expenses is kept and an event is emitted`() = runTest {
        expenseDao.insert(TestData.expense(categoryId = TestData.food.id))

        viewModel.events.test {
            viewModel.delete(TestData.food)
            assertEquals(CategoriesEvent.CategoryInUse, awaitItem())
        }

        assertTrue(categoryDao.categories.value.contains(TestData.food))
    }
}
