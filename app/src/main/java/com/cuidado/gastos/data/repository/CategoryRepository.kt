package com.cuidado.gastos.data.repository

import com.cuidado.gastos.data.local.CategoryDao
import com.cuidado.gastos.data.local.CategoryEntity
import com.cuidado.gastos.data.local.ExpenseDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(
    private val categoryDao: CategoryDao,
    private val expenseDao: ExpenseDao
) {
    fun observarTodas(): Flow<List<CategoryEntity>> = categoryDao.getAll()

    suspend fun obtener(id: Long): CategoryEntity? = categoryDao.getById(id)

    suspend fun existeNombre(nombre: String): Boolean =
        categoryDao.countByName(nombre.trim()) > 0

    suspend fun agregar(nombre: String): Long =
        categoryDao.insert(CategoryEntity(name = nombre.trim(), isDefault = false))

    suspend fun actualizar(category: CategoryEntity) = categoryDao.update(category)

    /** Devuelve false si la categoria tiene gastos asociados y no se puede eliminar. */
    suspend fun eliminarSiSePuede(category: CategoryEntity): Boolean {
        if (expenseDao.countByCategory(category.id) > 0) return false
        categoryDao.delete(category)
        return true
    }

    suspend fun contarGastos(categoryId: Long): Int = expenseDao.countByCategory(categoryId)
}
