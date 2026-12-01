package dev.andresfrias.vaultkey.domain.repository

import dev.andresfrias.vaultkey.domain.model.Credential
import dev.andresfrias.vaultkey.domain.model.CredentialCategory
import kotlinx.coroutines.flow.Flow

interface CredentialRepository {
    fun observeCredentials(): Flow<List<Credential>>
    fun observeFavorites(): Flow<List<Credential>>
    fun observeCount(): Flow<Int>
    suspend fun getCredential(id: String): Credential?
    suspend fun saveCredential(credential: Credential)
    suspend fun deleteCredential(id: String)
    suspend fun setFavorite(id: String, favorite: Boolean)
    fun observeCategories(): Flow<List<CredentialCategory>>
    suspend fun addCustomCategory(name: String): CredentialCategory
    suspend fun replaceAll(credentials: List<Credential>, categories: List<CredentialCategory>)
    suspend fun clearAll()
}
