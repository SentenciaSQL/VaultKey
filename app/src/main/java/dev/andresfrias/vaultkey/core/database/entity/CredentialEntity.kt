package dev.andresfrias.vaultkey.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "credentials")
data class CredentialEntity(
    @PrimaryKey val id: String,
    val name: String,
    val usernameCipher: String,
    val emailCipher: String,
    val passwordCipher: String,
    val url: String,
    val categoryId: String,
    val notesCipher: String,
    val isFavorite: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)
