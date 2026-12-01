package dev.andresfrias.vaultkey.core.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.andresfrias.vaultkey.core.common.Constants
import dev.andresfrias.vaultkey.core.database.VaultKeyDatabase
import dev.andresfrias.vaultkey.core.database.dao.CategoryDao
import dev.andresfrias.vaultkey.core.database.dao.CredentialDao
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): VaultKeyDatabase =
        Room.databaseBuilder(
            context,
            VaultKeyDatabase::class.java,
            Constants.DATABASE_NAME
        )
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideCredentialDao(db: VaultKeyDatabase): CredentialDao = db.credentialDao()

    @Provides
    fun provideCategoryDao(db: VaultKeyDatabase): CategoryDao = db.categoryDao()
}
