package dev.andresfrias.vaultkey.domain.model

data class VaultStats(
    val totalCredentials: Int = 0,
    val favoriteCount: Int = 0,
    val weakPasswordCount: Int = 0,
    val reusedPasswordCount: Int = 0,
    val strongPasswordCount: Int = 0,
    val securityScore: Int = 100
) {
    val securityLabel: String
        get() = when {
            totalCredentials == 0 -> "Ready to start"
            securityScore >= 85 -> "Excellent"
            securityScore >= 65 -> "Good"
            securityScore >= 40 -> "Needs attention"
            else -> "At risk"
        }
}
