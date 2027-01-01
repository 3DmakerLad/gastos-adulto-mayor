package com.cuidado.gastos.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cuidado.gastos.ui.expense.ExpenseDetailScreen
import com.cuidado.gastos.ui.expense.ExpenseFormScreen
import com.cuidado.gastos.ui.expense.ExpenseListScreen
import com.cuidado.gastos.ui.home.HomeScreen
import com.cuidado.gastos.ui.reports.ReportsScreen
import com.cuidado.gastos.ui.settings.SettingsScreen

object Routes {
    const val HOME = "home"
    const val LISTA = "gastos"
    const val FORM = "gasto_form?expenseId={expenseId}"
    const val DETALLE = "gasto_detalle/{expenseId}"
    const val REPORTES = "reportes"
    const val CONFIGURACION = "configuracion"

    fun form(expenseId: Long? = null): String = "gasto_form?expenseId=${expenseId ?: -1L}"
    fun detalle(expenseId: Long): String = "gasto_detalle/$expenseId"
}

@Composable
fun GastosNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onRegistrar = { navController.navigate(Routes.form()) },
                onVerTodos = { navController.navigate(Routes.LISTA) },
                onReportes = { navController.navigate(Routes.REPORTES) },
                onConfiguracion = { navController.navigate(Routes.CONFIGURACION) },
                onGastoClick = { id -> navController.navigate(Routes.detalle(id)) }
            )
        }

        composable(Routes.LISTA) {
            ExpenseListScreen(
                onBack = { navController.popBackStack() },
                onGastoClick = { id -> navController.navigate(Routes.detalle(id)) }
            )
        }

        composable(
            route = Routes.FORM,
            arguments = listOf(
                navArgument("expenseId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) {
            ExpenseFormScreen(
                onBack = { navController.popBackStack() },
                onGuardado = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.DETALLE,
            arguments = listOf(
                navArgument("expenseId") {
                    type = NavType.LongType
                }
            )
        ) {
            ExpenseDetailScreen(
                onBack = { navController.popBackStack() },
                onEditar = { id -> navController.navigate(Routes.form(id)) },
                onEliminado = { navController.popBackStack() }
            )
        }

        composable(Routes.REPORTES) {
            ReportsScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CONFIGURACION) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
