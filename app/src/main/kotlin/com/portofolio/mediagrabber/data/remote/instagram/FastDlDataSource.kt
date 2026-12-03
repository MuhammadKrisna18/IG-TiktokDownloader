package com.portofolio.mediagrabber.data.remote.instagram

import com.portofolio.mediagrabber.BuildConfig
import com.portofolio.mediagrabber.core.result.Resource
import com.portofolio.mediagrabber.data.remote.dto.FastDlResponseDto
import com.portofolio.mediagrabber.domain.model.MediaItem
import com.portofolio.mediagrabber.domain.model.PlatformType
import kotlinx.serialization.json.Json
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.UUID

class FastDlDataSource(
    private val okHttpClient: OkHttpClient,
    private val baseUrl: String = BuildConfig.FASTDL_BASE_URL
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun extract(targetUrl: String): Resource<MediaItem> {
        return try {
            val tokens = fetchTokens()
            val formBuilder = FormBody.Builder()
                .add("q", targetUrl)
                .add("t", "media")
                .add("lang", "en")
                .add("v", "v2")

            if (tokens != null) {
                formBuilder.add("k_exp", tokens.kExp)
                formBuilder.add("k_token", tokens.kToken)
            }

            val cleanBase = baseUrl.trimEnd('/')
            val postRequest = Request.Builder()
                .url("$cleanBase/api/ajaxSearch")
                .post(formBuilder.build())
                .header("User-Agent", USER_AGENT)
                .header("Origin", cleanBase)
                .header("Referer", "$cleanBase/")
                .header("X-Requested-With", "XMLHttpRequest")
                .build()

            val responseBody = okHttpClient.newCall(postRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    return Resource.Error("HTTP ${response.code}")
                }
                response.body?.string() ?: ""
            }

            if (responseBody.isBlank()) {
                return Resource.Error("Empty response from FastDL")
            }

            val dto = json.decodeFromString<FastDlResponseDto>(responseBody)
            val dataHtml = dto.data
            if (dataHtml.isNullOrBlank()) {
                val errMsg = dto.message?.let { FastDlHtmlParser.stripHtml(it) }
                return Resource.Error(errMsg?.ifBlank { null } ?: "Could not extract Instagram media")
            }

            val parsed = FastDlHtmlParser.parseMediaHtml(dataHtml)
            if (parsed.options.isEmpty()) {
                return Resource.Error("No downloadable Instagram media found")
            }

            Resource.Success(
                MediaItem(
                    id = UUID.randomUUID().toString(),
                    originalUrl = targetUrl,
                    title = "Instagram Media",
                    author = "Instagram",
                    coverUrl = parsed.thumbnailUrl,
                    durationSeconds = 0L,
                    platform = PlatformType.INSTAGRAM,
                    downloadOptions = parsed.options
                )
            )
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to extract Instagram media", e)
        }
    }

    private fun fetchTokens(): FastDlTokens? {
        return runCatching {
            val cleanBase = baseUrl.trimEnd('/')
            val request = Request.Builder()
                .url("$cleanBase/en")
                .get()
                .header("User-Agent", USER_AGENT)
                .build()
            okHttpClient.newCall(request).execute().use { response ->
                val html = response.body?.string() ?: return@use null
                FastDlHtmlParser.extractTokens(html)
            }
        }.getOrNull()
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
    }
}
