package io.github.ehsannarmani.agentx.data.provider.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.ehsannarmani.agentx.data.provider.security.SecureCredentialStorage
import io.github.ehsannarmani.agentx.domain.provider.model.ModelInfo
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderConfig
import io.github.ehsannarmani.agentx.domain.provider.model.ProviderType
import io.github.ehsannarmani.agentx.domain.provider.repository.ModelRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.OnboardingRepository
import io.github.ehsannarmani.agentx.domain.provider.repository.ProviderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_agent_preferences")

object PreferenceKeys {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val ACTIVE_PROVIDER_ID = stringPreferencesKey("active_provider_id")
    val PROVIDER_NAME = stringPreferencesKey("provider_name")
    val PROVIDER_TYPE = stringPreferencesKey("provider_type")
    val PROVIDER_BASE_URL = stringPreferencesKey("provider_base_url")
    val CONFIG_MODELS_PREFIX = "configured_models_"
}

class ProviderRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val secureCredentialStorage: SecureCredentialStorage
) : ProviderRepository {

    override fun getActiveProviderConfig(): Flow<ProviderConfig?> {
        return dataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .map { preferences ->
                val id = preferences[PreferenceKeys.ACTIVE_PROVIDER_ID] ?: return@map null
                val name = preferences[PreferenceKeys.PROVIDER_NAME] ?: "Custom Provider"
                val typeName = preferences[PreferenceKeys.PROVIDER_TYPE] ?: ProviderType.CUSTOM_OPENAI.name
                val type = runCatching { ProviderType.valueOf(typeName) }.getOrDefault(ProviderType.CUSTOM_OPENAI)
                val baseUrl = preferences[PreferenceKeys.PROVIDER_BASE_URL] ?: ""
                val apiKey = secureCredentialStorage.getApiKey(id) ?: ""

                ProviderConfig(
                    id = id,
                    name = name,
                    type = type,
                    baseUrl = baseUrl,
                    apiKey = apiKey
                )
            }
    }

    override suspend fun saveProviderConfig(config: ProviderConfig) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.ACTIVE_PROVIDER_ID] = config.id
            preferences[PreferenceKeys.PROVIDER_NAME] = config.name
            preferences[PreferenceKeys.PROVIDER_TYPE] = config.type.name
            preferences[PreferenceKeys.PROVIDER_BASE_URL] = config.baseUrl
        }
    }

    override suspend fun getApiKey(providerId: String): String? {
        return secureCredentialStorage.getApiKey(providerId)
    }

    override suspend fun saveApiKey(providerId: String, apiKey: String) {
        secureCredentialStorage.storeApiKey(providerId, apiKey)
    }
}

class ModelRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val json: Json
) : ModelRepository {

    override fun getConfiguredModels(providerId: String): Flow<List<ModelInfo>> {
        val key = stringPreferencesKey(PreferenceKeys.CONFIG_MODELS_PREFIX + providerId)
        return dataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .map { preferences ->
                val jsonString = preferences[key] ?: return@map emptyList()
                runCatching {
                    json.decodeFromString<List<ModelInfo>>(jsonString)
                }.getOrDefault(emptyList())
            }
    }

    override suspend fun saveConfiguredModels(providerId: String, models: List<ModelInfo>) {
        val key = stringPreferencesKey(PreferenceKeys.CONFIG_MODELS_PREFIX + providerId)
        val jsonString = json.encodeToString(models)
        dataStore.edit { preferences ->
            preferences[key] = jsonString
        }
    }
}

class OnboardingRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : OnboardingRepository {

    override fun isOnboardingCompleted(): Flow<Boolean> {
        return dataStore.data
            .catch { exception ->
                if (exception is IOException) emit(emptyPreferences()) else throw exception
            }
            .map { preferences ->
                preferences[PreferenceKeys.ONBOARDING_COMPLETED] ?: false
            }
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.ONBOARDING_COMPLETED] = completed
        }
    }
}
