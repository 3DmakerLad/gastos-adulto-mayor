package com.cuidado.gastos.data.repository

import com.cuidado.gastos.data.local.ExpenseDao
import com.cuidado.gastos.data.local.ParentDao
import com.cuidado.gastos.data.local.ParentEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParentRepository @Inject constructor(
    private val parentDao: ParentDao,
    private val expenseDao: ExpenseDao
) {
    fun observarTodos(): Flow<List<ParentEntity>> = parentDao.getAll()

    suspend fun obtener(id: Long): ParentEntity? = parentDao.getById(id)

    suspend fun existeNombre(nombre: String): Boolean =
        parentDao.countByName(nombre.trim()) > 0

    suspend fun agregar(nombre: String): Long =
        parentDao.insert(ParentEntity(name = nombre.trim()))

    suspend fun actualizar(parent: ParentEntity) = parentDao.update(parent)

    /** Devuelve false si el perfil tiene gastos asociados y no se puede eliminar. */
    suspend fun eliminarSiSePuede(parent: ParentEntity): Boolean {
        if (expenseDao.countByParent(parent.id) > 0) return false
        parentDao.delete(parent)
        return true
    }
}
