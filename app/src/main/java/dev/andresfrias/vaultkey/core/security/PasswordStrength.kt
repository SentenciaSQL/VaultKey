package dev.andresfrias.vaultkey.core.security

enum class StrengthLevel {
    VERY_WEAK,
    WEAK,
    FAIR,
    STRONG,
    VERY_STRONG
}

data class PasswordStrength(
    val score: Int,
    val level: StrengthLevel,
    val label: String
)

object PasswordStrengthEvaluator {

    fun evaluate(password: String): PasswordStrength {
        if (password.isEmpty()) {
            return PasswordStrength(0, StrengthLevel.VERY_WEAK, "Empty")
        }

        var score = 0
        val length = password.length

        score += when {
            length >= 16 -> 35
            length >= 12 -> 28
            length >= 10 -> 20
            length >= 8 -> 12
            else -> 4
        }

        if (password.any { it.isLowerCase() }) score += 12
        if (password.any { it.isUpperCase() }) score += 12
        if (password.any { it.isDigit() }) score += 12
        if (password.any { !it.isLetterOrDigit() }) score += 16

        val uniqueRatio = password.toSet().size.toFloat() / length
        score += (uniqueRatio * 13).toInt()

        score = score.coerceIn(0, 100)

        val level = when {
            score < 25 -> StrengthLevel.VERY_WEAK
            score < 45 -> StrengthLevel.WEAK
            score < 65 -> StrengthLevel.FAIR
            score < 85 -> StrengthLevel.STRONG
            else -> StrengthLevel.VERY_STRONG
        }

        val label = when (level) {
            StrengthLevel.VERY_WEAK -> "Very weak"
            StrengthLevel.WEAK -> "Weak"
            StrengthLevel.FAIR -> "Fair"
            StrengthLevel.STRONG -> "Strong"
            StrengthLevel.VERY_STRONG -> "Very strong"
        }

        return PasswordStrength(score, level, label)
    }
}
