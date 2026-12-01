package dev.andresfrias.vaultkey.core.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dev.andresfrias.vaultkey.data.repository.AuthRepositoryImpl
import dev.andresfrias.vaultkey.data.repository.BackupRepositoryImpl
import dev.andresfrias.vaultkey.data.repository.CredentialRepositoryImpl
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import dev.andresfrias.vaultkey.domain.repository.BackupRepository
import dev.andresfrias.vaultkey.domain.repository.CredentialRepository
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindCredentialRepository(impl: CredentialRepositoryImpl): CredentialRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}
