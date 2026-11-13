package com.example.aiagent.di

import com.example.aiagent.data.provider.impl.CustomOpenAiProvider
import com.example.aiagent.data.provider.local.ModelRepositoryImpl
import com.example.aiagent.data.provider.local.OnboardingRepositoryImpl
import com.example.aiagent.data.provider.local.ProviderRepositoryImpl
import com.example.aiagent.data.provider.local.appDataStore
import com.example.aiagent.data.provider.registry.ProviderRegistryImpl
import com.example.aiagent.data.provider.security.SecureCredentialStorage
import com.example.aiagent.domain.provider.repository.ModelRepository
import com.example.aiagent.domain.provider.repository.OnboardingRepository
import com.example.aiagent.domain.provider.repository.ProviderRegistry
import com.example.aiagent.domain.provider.repository.ProviderRepository
import com.example.aiagent.domain.provider.usecase.DiscoverModelsUseCase
import com.example.aiagent.domain.provider.usecase.GetOnboardingStatusUseCase
import com.example.aiagent.domain.provider.usecase.SaveProviderSetupUseCase
import com.example.aiagent.domain.provider.usecase.ValidateConnectionUseCase
import com.example.aiagent.presentation.main.MainViewModel
import com.example.aiagent.presentation.onboarding.viewmodel.OnboardingViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module
import java.util.concurrent.TimeUnit

val appModule = module {
    // Coroutine Dispatchers
    single<CoroutineDispatcher>(named("IO")) { Dispatchers.IO }
    single<CoroutineDispatcher>(named("Default")) { Dispatchers.Default }
    single<CoroutineDispatcher>(named("Main")) { Dispatchers.Main }

    // JSON Serialization
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            prettyPrint = true
            encodeDefaults = true
        }
    }

    // Networking Foundation
    single {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS // Avoid logging sensitive body/credentials
        }

        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    // Local Storage & Security
    single { SecureCredentialStorage(androidContext()) }
    single { androidContext().appDataStore }

    // Provider Implementations
    single {
        CustomOpenAiProvider(
            httpClient = get(),
            json = get(),
            ioDispatcher = get(named("IO"))
        )
    }

    // Provider Registry
    single {
        ProviderRegistryImpl(
            providers = listOf(get<CustomOpenAiProvider>())
        )
    } bind ProviderRegistry::class

    // Repositories
    single {
        ProviderRepositoryImpl(
            dataStore = get(),
            secureCredentialStorage = get()
        )
    } bind ProviderRepository::class

    single {
        ModelRepositoryImpl(
            dataStore = get(),
            json = get()
        )
    } bind ModelRepository::class

    single {
        OnboardingRepositoryImpl(
            dataStore = get()
        )
    } bind OnboardingRepository::class

    // Use Cases
    factory { ValidateConnectionUseCase(get()) }
    factory { DiscoverModelsUseCase(get()) }
    factory { SaveProviderSetupUseCase(get(), get(), get()) }
    factory { GetOnboardingStatusUseCase(get()) }

    // ViewModels
    viewModel {
        OnboardingViewModel(
            validateConnectionUseCase = get(),
            discoverModelsUseCase = get(),
            saveProviderSetupUseCase = get()
        )
    }

    viewModel {
        MainViewModel(
            getOnboardingStatusUseCase = get(),
            providerRepository = get(),
            modelRepository = get(),
            onboardingRepository = get()
        )
    }
}
