package com.cuidado.gastos.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isDefault: Boolean = false
)

@Entity(tableName = "parents")
data class ParentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        ),
        ForeignKey(
            entity = ParentEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("categoryId"),
        Index("parentId"),
        Index("date")
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val date: Long,
    val categoryId: Long,
    val description: String = "",
    val parentId: Long? = null,
    val photoPath: String = "",
    val photoThumbPath: String = "",
    val createdAt: Long = 0,
    val updatedAt: Long = 0
)

/** Resultado de agrupar gastos por categoria. */
data class CategoryTotal(
    val categoryId: Long,
    val total: Double
)

/** Resultado de agrupar gastos por perfil (parentId nulo = sin asignar). */
data class ParentTotal(
    val parentId: Long?,
    val total: Double
)
