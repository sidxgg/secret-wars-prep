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
data class TmdbVideoItem(
    val key: String = "",
    val site: String = "",
    val type: String = "",
    val name: String = "",
    val official: Boolean = false
)

@Serializable
data class TmdbVideosBlock(
    val results: List<TmdbVideoItem> = emptyList()
)

@Serializable
data class TmdbCastRaw(
    val name: String = "",
    val character: String = "",
    @SerialName("profile_path") val profilePath: String? = null,
    val order: Int = 999
)

@Serializable
data class TmdbCreditsBlock(
    val cast: List<TmdbCastRaw> = emptyList()
)

@Serializable
data class TmdbDetailsResponse(
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double? = null,
    @SerialName("vote_count") val voteCount: Int? = null,
    val videos: TmdbVideosBlock? = null,
    val credits: TmdbCreditsBlock? = null
)

data class TmdbCastMember(
    val characterName: String,
    val actorName: String,
    val profileUrl: String?
)

data class VerifiedTmdbEnrichment(
    val posterUrl: String?,
    val rating: Double?,
    val voteCount: Int?,
    val youtubeTrailerId: String?,
    val trailerTitle: String?,
    val cast: List<TmdbCastMember> = emptyList()
)

class TmdbMetadataClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    fun effectiveApiKey(userOverrideKey: String): String =
        userOverrideKey.trim().ifBlank { BuildConfig.TMDB_API_KEY.trim() }

    suspend fun fetchEnrichment(
        tmdbId: Int,
        mediaType: String,
        userOverrideKey: String = ""
    ): VerifiedTmdbEnrichment? {
        val apiKey = effectiveApiKey(userOverrideKey)
        if (apiKey.isBlank() || tmdbId <= 0) return null
        val typeSegment = if (mediaType == "tv") "tv" else "movie"
        val url = "https://api.themoviedb.org/3/$typeSegment/$tmdbId?api_key=$apiKey&append_to_response=videos,credits"

        return withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    val parsed = json.decodeFromString<TmdbDetailsResponse>(body)
                    val videos = parsed.videos?.results.orEmpty()
                    val bestTrailer = videos.firstOrNull {
                        it.site.equals("YouTube", true) && it.type.equals("Trailer", true) && it.official && it.key.length == 11
                    } ?: videos.firstOrNull {
                        it.site.equals("YouTube", true) && it.type.equals("Trailer", true) && it.key.length == 11
                    } ?: videos.firstOrNull {
                        it.site.equals("YouTube", true) && it.type.equals("Teaser", true) && it.official && it.key.length == 11
                    }
                    val cast = parsed.credits?.cast.orEmpty()
                        .sortedBy { it.order }
                        .filter { it.name.isNotBlank() }
                        .take(10)
                        .map { raw ->
                            TmdbCastMember(
                                characterName = raw.character.ifBlank { raw.name },
                                actorName = raw.name,
                                profileUrl = raw.profilePath?.let { "https://image.tmdb.org/t/p/w185$it" }
                            )
                        }
                    VerifiedTmdbEnrichment(
                        posterUrl = parsed.posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
                        rating = parsed.voteAverage?.takeIf { it > 0.0 },
                        voteCount = parsed.voteCount?.takeIf { it > 0 },
                        youtubeTrailerId = bestTrailer?.key,
                        trailerTitle = bestTrailer?.name,
                        cast = cast
                    )
                }
            }.getOrNull()
        }
    }
}
