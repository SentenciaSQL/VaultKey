package dev.andresfrias.vaultkey.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import dev.andresfrias.vaultkey.core.database.dao.CategoryDao
import dev.andresfrias.vaultkey.core.database.dao.CredentialDao
import dev.andresfrias.vaultkey.core.database.entity.CategoryEntity
import dev.andresfrias.vaultkey.core.database.entity.CredentialEntity

@Database(
    entities = [CredentialEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VaultKeyDatabase : RoomDatabase() {
    abstract fun credentialDao(): CredentialDao
    abstract fun categoryDao(): CategoryDao
}
