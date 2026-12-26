package com.cocode.babakcast.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.cocode.babakcast.BuildConfig
import com.cocode.babakcast.data.local.SecureStorage
import com.cocode.babakcast.data.local.SettingsRepository
import com.cocode.babakcast.data.repository.AppUpdateRepository
import com.cocode.babakcast.data.repository.latestAppVersion
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

private val Context.appUpdateStore: DataStore<Preferences> by preferencesDataStore(name = "app_update")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideSecureStorage(@ApplicationContext context: Context): SecureStorage {
        return SecureStorage(context)
    }

    @Provides
    @Singleton
    fun provideSettingsRepository(@ApplicationContext context: Context): SettingsRepository {
        return SettingsRepository(context)
    }

    @Provides
    @Named("installedVersionName")
    fun provideInstalledVersionName(): String = BuildConfig.VERSION_NAME

    @Provides
    @Singleton
    fun provideAppUpdateRepository(
        @ApplicationContext context: Context,
        client: OkHttpClient,
        @Named("installedVersionName") installed: String
    ): AppUpdateRepository = AppUpdateRepository(
        store = context.appUpdateStore,
        installed = installed,
        enabled = BuildConfig.APP_UPDATE_CHECK,
        fetchLatest = { latestAppVersion(client) }
    )
}
