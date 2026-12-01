package dev.andresfrias.vaultkey.domain.model

data class Credential(
    val id: String,
    val name: String,
    val username: String,
    val email: String,
    val password: String,
    val url: String,
    val categoryId: String,
    val notes: String,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

enum class CredentialSort {
    ALPHABETICAL,
    RECENT
}
