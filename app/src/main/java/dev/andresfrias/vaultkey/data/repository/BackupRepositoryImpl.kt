package dev.andresfrias.vaultkey.data.repository

import android.util.Base64
import dev.andresfrias.vaultkey.core.common.Constants
import dev.andresfrias.vaultkey.core.datastore.SettingsDataStore
import dev.andresfrias.vaultkey.core.encryption.CryptoService
import dev.andresfrias.vaultkey.core.encryption.EncryptedPayload
import dev.andresfrias.vaultkey.domain.model.Credential
import dev.andresfrias.vaultkey.domain.model.CredentialCategory
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import dev.andresfrias.vaultkey.domain.repository.BackupRepository
import dev.andresfrias.vaultkey.domain.repository.CredentialRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.InputStream
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class BackupEnvelope(
    val magic: String,
    val version: Int,
    val salt: String,
    val wrappedVaultKey: String,
    val payload: String
)

@Serializable
private data class BackupPayload(
    val credentials: List<BackupCredential>,
    val categories: List<BackupCategory>
)

@Serializable
private data class BackupCredential(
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

@Serializable
private data class BackupCategory(
    val id: String,
    val name: String,
    val isCustom: Boolean
)

@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val credentialRepository: CredentialRepository,
    private val authRepository: AuthRepository,
    private val cryptoService: CryptoService,
    private val settingsDataStore: SettingsDataStore,
    private val json: Json
) : BackupRepository {

    override suspend fun exportEncryptedBackup(
        destination: File,
        masterPassword: CharArray
    ): Result<File> = runCatching {
        // Re-verify master password before export
        val saltB64 = settingsDataStore.getPasswordSalt() ?: error("Vault not set up")
        val wrappedB64 = settingsDataStore.getWrappedVaultKey() ?: error("Vault key missing")
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val derived = cryptoService.deriveKeyFromPassword(masterPassword, salt)
        // Validate password by unwrapping
        cryptoService.unwrapKey(EncryptedPayload.fromBase64(wrappedB64), derived)

        val credentials = credentialRepository.observeCredentials().first()
        val categories = credentialRepository.observeCategories().first()
            .filter { it.isCustom }

        val payload = BackupPayload(
            credentials = credentials.map {
                BackupCredential(
                    id = it.id,
                    name = it.name,
                    username = it.username,
                    email = it.email,
                    password = it.password,
                    url = it.url,
                    categoryId = it.categoryId,
                    notes = it.notes,
                    isFavorite = it.isFavorite,
                    createdAt = it.createdAt,
                    updatedAt = it.updatedAt
                )
            },
            categories = categories.map {
                BackupCategory(it.id, it.name, it.isCustom)
            }
        )

        val plaintext = json.encodeToString(payload).toByteArray(Charsets.UTF_8)
        // Encrypt payload with a key derived from the same master password + fresh export salt
        // so the file remains encrypted at rest and requires the master password to restore.
        val exportSalt = cryptoService.generateSalt()
        val exportKey = cryptoService.deriveKeyFromPassword(masterPassword, exportSalt)
        val encryptedPayload = cryptoService.encrypt(plaintext, exportKey)

        val envelope = BackupEnvelope(
            magic = Constants.BACKUP_MAGIC,
            version = Constants.BACKUP_VERSION,
            salt = Base64.encodeToString(exportSalt, Base64.NO_WRAP),
            wrappedVaultKey = wrappedB64,
            payload = encryptedPayload.toBase64()
        )

        destination.parentFile?.mkdirs()
        destination.writeText(json.encodeToString(envelope))
        cryptoService.secureWipe(masterPassword)
        destination
    }.fold(
        onSuccess = { Result.success(it) },
        onFailure = {
            cryptoService.secureWipe(masterPassword)
            Result.failure(it)
        }
    )

    override suspend fun importEncryptedBackup(
        input: InputStream,
        masterPassword: CharArray
    ): Result<Unit> = runCatching {
        val raw = input.bufferedReader().use { it.readText() }
        val envelope = json.decodeFromString<BackupEnvelope>(raw)
        require(envelope.magic == Constants.BACKUP_MAGIC) { "Invalid VaultKey backup file" }
        require(envelope.version == Constants.BACKUP_VERSION) { "Unsupported backup version" }

        val salt = Base64.decode(envelope.salt, Base64.NO_WRAP)
        val derived = cryptoService.deriveKeyFromPassword(masterPassword, salt)
        val plaintext = cryptoService.decrypt(
            EncryptedPayload.fromBase64(envelope.payload),
            derived
        )
        val payload = json.decodeFromString<BackupPayload>(String(plaintext, Charsets.UTF_8))

        // Ensure vault is unlocked with current session key for re-encryption into Room
        check(authRepository.isUnlocked()) { "Unlock vault before importing" }

        val credentials = payload.credentials.map {
            Credential(
                id = it.id,
                name = it.name,
                username = it.username,
                email = it.email,
                password = it.password,
                url = it.url,
                categoryId = it.categoryId,
                notes = it.notes,
                isFavorite = it.isFavorite,
                createdAt = it.createdAt,
                updatedAt = it.updatedAt
            )
        }
        val categories = payload.categories.map {
            CredentialCategory(it.id, it.name, isCustom = it.isCustom)
        }

        credentialRepository.replaceAll(credentials, categories)
        cryptoService.secureWipe(masterPassword)
        cryptoService.secureWipe(plaintext)
    }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = {
            cryptoService.secureWipe(masterPassword)
            Result.failure(it)
        }
    )
}
