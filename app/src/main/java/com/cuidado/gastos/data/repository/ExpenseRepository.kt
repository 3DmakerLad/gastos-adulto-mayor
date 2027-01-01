package com.cuidado.gastos.data.repository

import com.cuidado.gastos.data.local.CategoryTotal
import com.cuidado.gastos.data.local.ExpenseDao
import com.cuidado.gastos.data.local.ExpenseEntity
import com.cuidado.gastos.data.local.ParentTotal
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpenseRepository @Inject constructor(
    private val dao: ExpenseDao
) {
    fun observarTodos(): Flow<List<ExpenseEntity>> = dao.getAll()

    fun observarUltimos5(): Flow<List<ExpenseEntity>> = dao.getLast5()

    fun observarPorRango(start: Long, end: Long): Flow<List<ExpenseEntity>> =
        dao.getByDateRange(start, end)

    fun observarPorCategoria(categoryId: Long): Flow<List<ExpenseEntity>> =
        dao.getByCategory(categoryId)

    fun observarPorPerfil(parentId: Long): Flow<List<ExpenseEntity>> =
        dao.getByParent(parentId)

    fun observarTotalPorRango(start: Long, end: Long): Flow<Double> =
        dao.getTotalByMonth(start, end)

    fun observarTotalesPorCategoria(start: Long, end: Long): Flow<List<CategoryTotal>> =
        dao.getTotalByCategory(start, end)

    fun observarTotalesPorPerfil(start: Long, end: Long): Flow<List<ParentTotal>> =
        dao.getTotalByParent(start, end)

    suspend fun obtener(id: Long): ExpenseEntity? = dao.getById(id)

    suspend fun insertar(expense: ExpenseEntity): Long = dao.insert(expense)

    suspend fun actualizar(expense: ExpenseEntity) = dao.update(expense)

    suspend fun eliminar(expense: ExpenseEntity) = dao.delete(expense)

    suspend fun contar(): Int = dao.countAll()

    suspend fun borrarTodos() = dao.deleteAll()
}
