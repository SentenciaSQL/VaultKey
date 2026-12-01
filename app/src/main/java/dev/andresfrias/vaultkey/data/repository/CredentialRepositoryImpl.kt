package dev.andresfrias.vaultkey.data.repository

import dev.andresfrias.vaultkey.core.database.dao.CategoryDao
import dev.andresfrias.vaultkey.core.database.dao.CredentialDao
import dev.andresfrias.vaultkey.core.database.entity.CategoryEntity
import dev.andresfrias.vaultkey.core.database.entity.CredentialEntity
import dev.andresfrias.vaultkey.core.encryption.CryptoService
import dev.andresfrias.vaultkey.core.encryption.EncryptedPayload
import dev.andresfrias.vaultkey.core.security.VaultSessionManager
import dev.andresfrias.vaultkey.domain.model.Credential
import dev.andresfrias.vaultkey.domain.model.CredentialCategory
import dev.andresfrias.vaultkey.domain.repository.CredentialRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CredentialRepositoryImpl @Inject constructor(
    private val credentialDao: CredentialDao,
    private val categoryDao: CategoryDao,
    private val cryptoService: CryptoService,
    private val sessionManager: VaultSessionManager
) : CredentialRepository {

    override fun observeCredentials(): Flow<List<Credential>> =
        credentialDao.observeAll().map { entities ->
            val key = sessionManager.getKeyOrNull() ?: return@map emptyList()
            entities.mapNotNull { runCatching { it.toDomain(key) }.getOrNull() }
        }

    override fun observeFavorites(): Flow<List<Credential>> =
        credentialDao.observeFavorites().map { entities ->
            val key = sessionManager.getKeyOrNull() ?: return@map emptyList()
            entities.mapNotNull { runCatching { it.toDomain(key) }.getOrNull() }
        }

    override fun observeCount(): Flow<Int> = credentialDao.observeCount()

    override suspend fun getCredential(id: String): Credential? {
        val key = sessionManager.getKeyOrNull() ?: return null
        return credentialDao.getById(id)?.toDomain(key)
    }

    override suspend fun saveCredential(credential: Credential) {
        val key = sessionManager.requireKey()
        credentialDao.upsert(credential.toEntity(key))
        sessionManager.touch()
    }

    override suspend fun deleteCredential(id: String) {
        credentialDao.deleteById(id)
        sessionManager.touch()
    }

    override suspend fun setFavorite(id: String, favorite: Boolean) {
        val existing = credentialDao.getById(id) ?: return
        credentialDao.update(
            existing.copy(
                isFavorite = favorite,
                updatedAt = System.currentTimeMillis()
            )
        )
        sessionManager.touch()
    }

    override fun observeCategories(): Flow<List<CredentialCategory>> =
        categoryDao.observeCustom().map { custom ->
            CredentialCategory.PREDEFINED + custom.map {
                CredentialCategory(it.id, it.name, isCustom = true)
            }
        }

    override suspend fun addCustomCategory(name: String): CredentialCategory {
        val category = CredentialCategory(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim(),
            isCustom = true
        )
        categoryDao.upsert(CategoryEntity(category.id, category.name, isCustom = true))
        return category
    }

    override suspend fun replaceAll(
        credentials: List<Credential>,
        categories: List<CredentialCategory>
    ) {
        val key = sessionManager.requireKey()
        credentialDao.deleteAll()
        categoryDao.deleteAll()
        categoryDao.observeCustom() // no-op keep reference
        categories.filter { it.isCustom }.forEach {
            categoryDao.upsert(CategoryEntity(it.id, it.name, isCustom = true))
        }
        credentialDao.upsertAll(credentials.map { it.toEntity(key) })
    }

    override suspend fun clearAll() {
        credentialDao.deleteAll()
        categoryDao.deleteAll()
    }

    private fun CredentialEntity.toDomain(key: SecretKey): Credential = Credential(
        id = id,
        name = name,
        username = cryptoService.decryptString(EncryptedPayload.fromBase64(usernameCipher), key),
        email = cryptoService.decryptString(EncryptedPayload.fromBase64(emailCipher), key),
        password = cryptoService.decryptString(EncryptedPayload.fromBase64(passwordCipher), key),
        url = url,
        categoryId = categoryId,
        notes = cryptoService.decryptString(EncryptedPayload.fromBase64(notesCipher), key),
        isFavorite = isFavorite,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun Credential.toEntity(key: SecretKey): CredentialEntity = CredentialEntity(
        id = id,
        name = name,
        usernameCipher = cryptoService.encryptString(username, key).toBase64(),
        emailCipher = cryptoService.encryptString(email, key).toBase64(),
        passwordCipher = cryptoService.encryptString(password, key).toBase64(),
        url = url,
        categoryId = categoryId,
        notesCipher = cryptoService.encryptString(notes, key).toBase64(),
        isFavorite = isFavorite,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}
