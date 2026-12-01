package dev.andresfrias.vaultkey.domain.usecase

import dev.andresfrias.vaultkey.core.security.PasswordStrengthEvaluator
import dev.andresfrias.vaultkey.core.security.StrengthLevel
import dev.andresfrias.vaultkey.domain.model.Credential
import dev.andresfrias.vaultkey.domain.model.VaultStats
import javax.inject.Inject

class ComputeVaultStatsUseCase @Inject constructor() {
    operator fun invoke(credentials: List<Credential>): VaultStats {
        if (credentials.isEmpty()) return VaultStats()

        val strengths = credentials.map { PasswordStrengthEvaluator.evaluate(it.password) }
        val weakCount = strengths.count {
            it.level == StrengthLevel.VERY_WEAK || it.level == StrengthLevel.WEAK
        }
        val strongCount = strengths.count {
            it.level == StrengthLevel.STRONG || it.level == StrengthLevel.VERY_STRONG
        }
        val passwordGroups = credentials.groupingBy { it.password }.eachCount()
        val reusedCount = passwordGroups.values.count { it > 1 }

        val score = (100
            - (weakCount * 12)
            - (reusedCount * 15)
            + (strongCount * 2))
            .coerceIn(0, 100)

        return VaultStats(
            totalCredentials = credentials.size,
            favoriteCount = credentials.count { it.isFavorite },
            weakPasswordCount = weakCount,
            reusedPasswordCount = reusedCount,
            strongPasswordCount = strongCount,
            securityScore = score
        )
    }
}
