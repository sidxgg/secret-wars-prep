package com.beyond.companion.data.remote

import com.beyond.companion.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class TmdbDetailsResponse(
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null
)

data class VerifiedTmdbEnrichment(
    val posterUrl: String?,
    val rating: Double?,
    val voteCount: Int?
)

/**
 * Fetches verified official poster URLs and community ratings from TMDB v3 API
 * ONLY when a valid TMDB_API_KEY is configured in local.properties.
 * Never fabricates or substitutes unverified artwork URLs.
 */
class TmdbMetadataClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    val isConfigured: Boolean
        get() = BuildConfig.TMDB_API_KEY.isNotBlank()

    suspend fun fetchEnrichment(tmdbId: Int, mediaType: String): VerifiedTmdbEnrichment? {
        if (!isConfigured || tmdbId <= 0) return null
        val typeSegment = if (mediaType == "tv") "tv" else "movie"
        val url = "https://api.themoviedb.org/3/$typeSegment/$tmdbId?api_key=${BuildConfig.TMDB_API_KEY}"

        return withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    val parsed = json.decodeFromString<TmdbDetailsResponse>(body)
                    VerifiedTmdbEnrichment(
                        posterUrl = parsed.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                        rating = parsed.voteAverage?.takeIf { it > 0.0 },
                        voteCount = parsed.voteCount?.takeIf { it > 0 }
                    )
                }
            }.getOrNull()
        }
    }
}
