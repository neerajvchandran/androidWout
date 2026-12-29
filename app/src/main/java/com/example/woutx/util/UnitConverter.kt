package com.example.woutx.util

import kotlin.math.roundToInt

enum class WeightUnit(val symbol: String) {
    KG("kg"),
    LBS("lbs");

    fun convertFromKg(kgValue: Double): Double {
        return when (this) {
            KG -> kgValue
            LBS -> kgValue * 2.2046226218
        }
    }

    fun convertToKg(userValue: Double): Double {
        return when (this) {
            KG -> userValue
            LBS -> userValue / 2.2046226218
        }
    }

    fun format(kgValue: Double): String {
        val converted = convertFromKg(kgValue)
        val rounded = (converted * 10).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) {
            "${rounded.toInt()} $symbol"
        } else {
            "$rounded $symbol"
        }
    }
}
