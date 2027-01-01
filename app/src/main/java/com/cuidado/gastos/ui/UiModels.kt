package com.cuidado.gastos.ui

import com.cuidado.gastos.data.local.CategoryEntity
import com.cuidado.gastos.data.local.ExpenseEntity
import com.cuidado.gastos.data.local.ParentEntity

/** Gasto con los nombres de categoria y perfil ya resueltos para mostrar en la UI. */
data class ExpenseUi(
    val gasto: ExpenseEntity,
    val categoria: String,
    val perfil: String?
)

fun ExpenseEntity.aUi(
    categorias: Map<Long, CategoryEntity>,
    perfiles: Map<Long, ParentEntity>
): ExpenseUi = ExpenseUi(
    gasto = this,
    categoria = categorias[categoryId]?.name ?: "Sin categoría",
    perfil = parentId?.let { perfiles[it]?.name }
)

fun List<ExpenseEntity>.aUi(
    categorias: List<CategoryEntity>,
    perfiles: List<ParentEntity>
): List<ExpenseUi> {
    val cats = categorias.associateBy { it.id }
    val pars = perfiles.associateBy { it.id }
    return map { it.aUi(cats, pars) }
}
