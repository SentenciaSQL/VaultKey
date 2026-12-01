package dev.andresfrias.vaultkey.core.security

import dev.andresfrias.vaultkey.core.common.Constants
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

data class GeneratorOptions(
    val length: Int = Constants.DEFAULT_GENERATOR_LENGTH,
    val uppercase: Boolean = true,
    val lowercase: Boolean = true,
    val numbers: Boolean = true,
    val special: Boolean = true,
    val excludeAmbiguous: Boolean = true
)

@Singleton
class PasswordGenerator @Inject constructor() {

    private val secureRandom = SecureRandom()

    fun generate(options: GeneratorOptions): String {
        require(options.length in Constants.MIN_PASSWORD_LENGTH..Constants.MAX_PASSWORD_LENGTH) {
            "Length must be between ${Constants.MIN_PASSWORD_LENGTH} and ${Constants.MAX_PASSWORD_LENGTH}"
        }

        val pools = buildList {
            if (options.uppercase) add(if (options.excludeAmbiguous) UPPER_SAFE else UPPER)
            if (options.lowercase) add(if (options.excludeAmbiguous) LOWER_SAFE else LOWER)
            if (options.numbers) add(if (options.excludeAmbiguous) DIGITS_SAFE else DIGITS)
            if (options.special) add(SPECIAL)
        }

        require(pools.isNotEmpty()) { "Select at least one character set" }

        val allChars = pools.joinToString("")
        val password = CharArray(options.length)

        // Guarantee at least one character from each selected pool
        pools.forEachIndexed { index, pool ->
            if (index < options.length) {
                password[index] = pool[secureRandom.nextInt(pool.length)]
            }
        }

        for (i in pools.size until options.length) {
            password[i] = allChars[secureRandom.nextInt(allChars.length)]
        }

        // Fisher–Yates shuffle
        for (i in password.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = password[i]
            password[i] = password[j]
            password[j] = tmp
        }

        return String(password)
    }

    companion object {
        private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
        private const val DIGITS = "0123456789"
        private const val SPECIAL = "!@#\$%^&*()-_=+[]{};:,.?/"
        private const val UPPER_SAFE = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        private const val LOWER_SAFE = "abcdefghijkmnopqrstuvwxyz"
        private const val DIGITS_SAFE = "23456789"
    }
}
