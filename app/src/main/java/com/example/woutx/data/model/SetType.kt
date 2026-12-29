package com.example.woutx.data.model

enum class SetType(val displayName: String, val isWorking: Boolean) {
    WARM_UP("Warm-up", false),
    WORKING("Working", true),
    DROP_SET("Drop set", true),
    BACK_OFF("Back-off", true),
    FAILURE("Failure", true),
    OTHER("Other", false);

    companion object {
        fun fromName(name: String): SetType {
            return entries.find { it.name.equals(name, ignoreCase = true) } ?: WORKING
        }
    }
}

enum class RepFeedback(val label: String) {
    BELOW_TARGET("Below target"),
    WITHIN_TARGET("Within target"),
    ABOVE_TARGET("Above target"),
    NO_TARGET("");

    companion object {
        fun calculate(actualReps: Int, minReps: Int?, maxReps: Int?): RepFeedback {
            if (minReps == null && maxReps == null) return NO_TARGET
            val min = minReps ?: 0
            val max = maxReps ?: Int.MAX_VALUE
            return when {
                actualReps < min -> BELOW_TARGET
                actualReps in min..max -> WITHIN_TARGET
                else -> ABOVE_TARGET
            }
        }
    }
}
