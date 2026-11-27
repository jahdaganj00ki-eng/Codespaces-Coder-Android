package com.codespacescoder.android.di

import com.codespacescoder.android.data.auth.DeviceFlowRepositoryImpl
import com.codespacescoder.android.data.repository.CodespacesRepositoryImpl
import com.codespacescoder.android.data.repository.ContentsRepositoryImpl
import com.codespacescoder.android.data.repository.RepoRepositoryImpl
import com.codespacescoder.android.data.repository.UserRepositoryImpl
import com.codespacescoder.android.data.settings.SettingsRepository
import com.codespacescoder.android.data.settings.SettingsRepositoryImpl
import com.codespacescoder.android.data.token.TokenDataStore
import com.codespacescoder.android.data.token.TokenStore
import com.codespacescoder.android.domain.repository.CodespacesRepository
import com.codespacescoder.android.domain.repository.ContentsRepository
import com.codespacescoder.android.domain.repository.DeviceFlowRepository
import com.codespacescoder.android.domain.repository.RepoRepository
import com.codespacescoder.android.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindDeviceFlowRepository(impl: DeviceFlowRepositoryImpl): DeviceFlowRepository

    @Binds
    @Singleton
    abstract fun bindTokenStore(impl: TokenDataStore): TokenStore

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds
    @Singleton
    abstract fun bindRepoRepository(impl: RepoRepositoryImpl): RepoRepository

    @Binds
    @Singleton
    abstract fun bindCodespacesRepository(impl: CodespacesRepositoryImpl): CodespacesRepository

    @Binds
    @Singleton
    abstract fun bindContentsRepository(impl: ContentsRepositoryImpl): ContentsRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}