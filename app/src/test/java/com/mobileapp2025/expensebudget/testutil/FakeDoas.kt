package com.mobileapp2025.expensebudget.testutil

import com.mobileapp2025.expensebudget.data.local.dao.CategoryDao
import com.mobileapp2025.expensebudget.data.local.dao.ExpenseDao
import com.mobileapp2025.expensebudget.data.local.entity.CategoryEntity
import com.mobileapp2025.expensebudget.data.local.entity.ExpenseEntity
import com.mobileapp2025.expensebudget.data.local.model.CategoryTotal
import com.mobileapp2025.expensebudget.data.local.model.ExpenseWithCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory replacement of [CategoryDao] for unit tests. */
class FakeCategoryDao : CategoryDao {

    val categories = MutableStateFlow<List<CategoryEntity>>(emptyList())

    override fun observeAll(): Flow<List<CategoryEntity>> =
        categories.map { list -> list.sortedBy { it.name.lowercase() } }

    override suspend fun getById(id: Long): CategoryEntity? =
        categories.value.firstOrNull { it.id == id }

    override suspend fun insert(category: CategoryEntity): Long {
        val id = if (category.id == 0L) (categories.value.maxOfOrNull { it.id } ?: 0L) + 1 else category.id
        categories.update { it + category.copy(id = id) }
        return id
    }

    override suspend fun update(category: CategoryEntity) {
        categories.update { list -> list.map { if (it.id == category.id) category else it } }
    }

    override suspend fun delete(category: CategoryEntity) {
        categories.update { list -> list.filterNot { it.id == category.id } }
    }
}

/** In-memory replacement of [ExpenseDao] for unit tests. */
class FakeExpenseDao(private val categoryDao: FakeCategoryDao) : ExpenseDao {

    val expenses = MutableStateFlow<List<ExpenseEntity>>(emptyList())

    private fun inRange(expense: ExpenseEntity, from: Long, to: Long) =
        expense.date >= from && expense.date < to

    override fun observeExpenses(from: Long, to: Long): Flow<List<ExpenseWithCategory>> =
        combine(expenses, categoryDao.categories) { list, categories ->
            list.filter { inRange(it, from, to) }
                .sortedWith(
                    compareByDescending<ExpenseEntity> { it.date }.thenByDescending { it.id },
                )
                .mapNotNull { expense ->
                    categories.firstOrNull { it.id == expense.categoryId }
                        ?.let { ExpenseWithCategory(expense, it) }
                }
        }

    override fun observeTotal(from: Long, to: Long): Flow<Long?> =
        expenses.map { list ->
            list.filter { inRange(it, from, to) }
                .takeIf { it.isNotEmpty() }
                ?.sumOf { it.amountCents }
        }

    override fun observeTotalsByCategory(from: Long, to: Long): Flow<List<CategoryTotal>> =
        expenses.map { list ->
            list.filter { inRange(it, from, to) }
                .groupBy { it.categoryId }
                .map { (categoryId, items) -> CategoryTotal(categoryId, items.sumOf { it.amountCents }) }
        }

    override suspend fun getById(id: Long): ExpenseEntity? =
        expenses.value.firstOrNull { it.id == id }

    override suspend fun countByCategory(categoryId: Long): Int =
        expenses.value.count { it.categoryId == categoryId }

    override suspend fun insert(expense: ExpenseEntity): Long {
        val id = if (expense.id == 0L) (expenses.value.maxOfOrNull { it.id } ?: 0L) + 1 else expense.id
        expenses.update { it + expense.copy(id = id) }
        return id
    }

    override suspend fun update(expense: ExpenseEntity) {
        expenses.update { list -> list.map { if (it.id == expense.id) expense else it } }
    }

    override suspend fun delete(expense: ExpenseEntity) {
        expenses.update { list -> list.filterNot { it.id == expense.id } }
    }
}