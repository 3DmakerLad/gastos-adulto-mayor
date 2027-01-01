package com.cuidado.gastos.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyUtils {

    private val formatoUsd: DecimalFormat = DecimalFormat(
        "#,##0.00",
        DecimalFormatSymbols(Locale.US)
    )

    @Synchronized
    fun formatUsd(valor: Double): String = "$" + formatoUsd.format(valor)

    /** Acepta "12.50", "12,50", "1,234.50", "$ 12.50". Devuelve null si no es un monto positivo valido. */
    fun parseMonto(texto: String): Double? {
        var t = texto.trim().replace("$", "").replace(" ", "")
        if (t.isEmpty()) return null
        if (t.contains(',') && t.contains('.')) {
            t = t.replace(",", "")
        } else if (t.contains(',')) {
            t = t.replace(',', '.')
        }
        val valor = t.toDoubleOrNull() ?: return null
        if (!valor.isFinite() || valor <= 0.0) return null
        return Math.round(valor * 100.0) / 100.0
    }
}
