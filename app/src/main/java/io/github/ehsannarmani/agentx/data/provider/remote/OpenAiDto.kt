package io.github.ehsannarmani.agentx.data.provider.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OpenAiModelDto(
    @SerialName("id")
    val id: String,
    @SerialName("object")
    val objectType: String? = null,
    @SerialName("created")
    val created: Long? = null,
    @SerialName("owned_by")
    val ownedBy: String? = null
)

@Serializable
data class OpenAiModelListResponseDto(
    @SerialName("object")
    val objectType: String? = null,
    @SerialName("data")
    val data: List<OpenAiModelDto> = emptyList()
)
