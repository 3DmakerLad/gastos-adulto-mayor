package com.cuidado.gastos.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun getById(id: Long): ExpenseEntity?

    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC")
    fun getAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC LIMIT 5")
    fun getLast5(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE date BETWEEN :start AND :end ORDER BY date DESC, id DESC")
    fun getByDateRange(start: Long, end: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE categoryId = :categoryId ORDER BY date DESC, id DESC")
    fun getByCategory(categoryId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE parentId = :parentId ORDER BY date DESC, id DESC")
    fun getByParent(parentId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE date >= :start AND date < :end")
    fun getTotalByMonth(start: Long, end: Long): Flow<Double>

    @Query(
        "SELECT categoryId, COALESCE(SUM(amount), 0) AS total FROM expenses " +
            "WHERE date >= :start AND date < :end GROUP BY categoryId"
    )
    fun getTotalByCategory(start: Long, end: Long): Flow<List<CategoryTotal>>

    @Query(
        "SELECT parentId, COALESCE(SUM(amount), 0) AS total FROM expenses " +
            "WHERE date >= :start AND date < :end GROUP BY parentId"
    )
    fun getTotalByParent(start: Long, end: Long): Flow<List<ParentTotal>>

    @Query("SELECT COUNT(*) FROM expenses")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM expenses WHERE categoryId = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("SELECT COUNT(*) FROM expenses WHERE parentId = :parentId")
    suspend fun countByParent(parentId: Long): Int

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Update
    suspend fun update(category: CategoryEntity)

    @Delete
    suspend fun delete(category: CategoryEntity)

    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun getAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories WHERE LOWER(name) = LOWER(:name)")
    suspend fun countByName(name: String): Int

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface ParentDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(parent: ParentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(parents: List<ParentEntity>)

    @Update
    suspend fun update(parent: ParentEntity)

    @Delete
    suspend fun delete(parent: ParentEntity)

    @Query("SELECT * FROM parents ORDER BY id ASC")
    fun getAll(): Flow<List<ParentEntity>>

    @Query("SELECT * FROM parents WHERE id = :id")
    suspend fun getById(id: Long): ParentEntity?

    @Query("SELECT COUNT(*) FROM parents WHERE LOWER(name) = LOWER(:name)")
    suspend fun countByName(name: String): Int

    @Query("DELETE FROM parents")
    suspend fun deleteAll()
}
