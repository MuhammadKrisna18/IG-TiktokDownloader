package com.portofolio.mediagrabber.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FastDlResponseDto(
    @SerialName("status") val status: String? = null,
    @SerialName("mess") val message: String? = null,
    @SerialName("data") val data: String? = null
)
