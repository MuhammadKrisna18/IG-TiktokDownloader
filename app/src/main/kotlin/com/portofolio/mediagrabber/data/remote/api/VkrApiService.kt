package com.portofolio.mediagrabber.data.remote.api

import com.portofolio.mediagrabber.data.remote.dto.VkrResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface VkrApiService {
    @GET("server/")
    suspend fun extractMedia(
        @Query("api_key") apiKey: String,
        @Query("vkr") url: String
    ): VkrResponseDto
}
