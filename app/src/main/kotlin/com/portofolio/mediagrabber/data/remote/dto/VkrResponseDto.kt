package com.portofolio.mediagrabber.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VkrResponseDto(
    @SerialName("success") val success: Boolean = false,
    @SerialName("data") val data: VkrDataDto? = null
)

@Serializable
data class VkrDataDto(
    @SerialName("title") val title: String? = null,
    @SerialName("thumbnail") val thumbnail: String? = null,
    @SerialName("downloads") val downloads: List<VkrDownloadDto> = emptyList()
)

@Serializable
data class VkrDownloadDto(
    @SerialName("url") val url: String? = null,
    @SerialName("quality") val quality: String? = null,
    @SerialName("ext") val ext: String? = null
)
