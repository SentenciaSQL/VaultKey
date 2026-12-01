package dev.andresfrias.vaultkey.domain.repository

import java.io.File
import java.io.InputStream

interface BackupRepository {
    suspend fun exportEncryptedBackup(destination: File, masterPassword: CharArray): Result<File>
    suspend fun importEncryptedBackup(input: InputStream, masterPassword: CharArray): Result<Unit>
}
