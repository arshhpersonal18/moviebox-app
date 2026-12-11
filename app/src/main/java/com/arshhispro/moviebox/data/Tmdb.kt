package com.arshhispro.moviebox.data

import com.arshhispro.moviebox.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Tmdb {

    const val IMG = "https://image.tmdb.org/t/p/w500"
    const val IMG_ORIGINAL = "https://image.tmdb.org/t/p/original"
    const val IMG_W185 = "https://image.tmdb.org/t/p/w185"

    private const val BASE = "https://api.themoviedb.org/3"
    private const val TTL_MS = 30 * 60 * 1000L

    private val cache = object : LinkedHashMap<String, Pair<Long, String>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, String>>) =
            size > 150
    }

    private fun endpoint(
        path: String,
        params: Map<String, String> = emptyMap()
    ): String {
        val sb = StringBuilder(BASE)
        sb.append(path)
        sb.append("?api_key=").append(BuildConfig.TMDB_API_KEY)
        sb.append("&language=en-US")
        for ((k, v) in params) {
            sb.append('&').append(k).append('=').append(URLEncoder.encode(v, "UTF-8"))
        }
        return sb.toString()
    }

    private fun fetch(path: String, params: Map<String, String> = emptyMap()): JSONObject {
        val url = endpoint(path, params)
        val now = System.currentTimeMillis()
        synchronized(cache) {
            cache[url]?.let { (ts, body) ->
                if (now - ts < TTL_MS) return JSONObject(body)
            }
        }

        var lastError: Exception? = null
        var delayMs = 500L
        repeat(3) { attempt ->
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.setRequestProperty("Accept", "application/json")
                val code = conn.responseCode
                if (code == 429) {
                    conn.disconnect()
                    Thread.sleep(delayMs)
                    delayMs *= 2
                    return@repeat
                }
                if (code !in 200..299) {
                    conn.disconnect()
                    throw IllegalStateException("TMDB HTTP $code")
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                synchronized(cache) { cache[url] = System.currentTimeMillis() to body }
                return JSONObject(body)
            } catch (e: Exception) {
                lastError = e
                if (attempt < 2) {
                    Thread.sleep(delayMs)
                    delayMs *= 2
                }
            }
        }
        throw lastError ?: IllegalStateException("TMDB request failed")
    }

    suspend fun fetchJson(
        path: String,
        params: Map<String, String> = emptyMap()
    ): JSONObject = withContext(Dispatchers.IO) { fetch(path, params) }

    private fun parseItem(o: JSONObject, defaultType: String?): MediaItem {
        val mediaType = o.optString("media_type").ifEmpty { defaultType ?: "movie" }
        val title = if (mediaType == "tv") {
            o.optString("name").ifEmpty { o.optString("original_name") }
        } else {
            o.optString("title").ifEmpty { o.optString("original_title") }
        }
        val date = if (mediaType == "tv") {
            o.optString("first_air_date").ifEmpty { null }
        } else {
            o.optString("release_date").ifEmpty { null }
        }
        val genreIds = o.optJSONArray("genre_ids")?.let { arr ->
            (0 until arr.length()).map { arr.getInt(it) }
        } ?: emptyList()
        return MediaItem(
            id = o.getInt("id"),
            type = mediaType,
            title = title.ifEmpty { "Untitled" },
            overview = o.optString("overview"),
            posterPath = o.optString("poster_path").ifEmpty { null },
            backdropPath = o.optString("backdrop_path").ifEmpty { null },
            voteAverage = o.optDouble("vote_average", 0.0),
            date = date,
            genreIds = genreIds
        )
    }

    private fun parseResults(obj: JSONObject, defaultType: String? = null): List<MediaItem> {
        val arr = obj.optJSONArray("results") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.getJSONObject(i)
            if (o.optString("media_type") == "person") return@mapNotNull null
            parseItem(o, defaultType)
        }
    }

    suspend fun trending(type: String = "all", timeWindow: String = "day"): List<MediaItem> =
        parseResults(fetchJson("/trending/$type/$timeWindow"))

    suspend fun popularMovies(): List<MediaItem> =
        parseResults(fetchJson("/movie/popular"), "movie")

    suspend fun topRatedMovies(): List<MediaItem> =
        parseResults(fetchJson("/movie/top_rated"), "movie")

    suspend fun nowPlaying(): List<MediaItem> =
        parseResults(fetchJson("/movie/now_playing"), "movie")

    suspend fun popularTv(): List<MediaItem> =
        parseResults(fetchJson("/tv/popular"), "tv")

    suspend fun topRatedTv(): List<MediaItem> =
        parseResults(fetchJson("/tv/top_rated"), "tv")

    suspend fun discover(type: String, genreId: Int, page: Int = 1): List<MediaItem> =
        parseResults(
            fetchJson("/discover/$type", mapOf("with_genres" to genreId.toString(), "page" to page.toString())),
            type
        )

    suspend fun search(query: String, page: Int = 1): List<MediaItem> =
        parseResults(fetchJson("/search/multi", mapOf("query" to query, "page" to page.toString())))

    suspend fun genres(type: String): List<Pair<Int, String>> {
        val obj = fetchJson("/genre/$type/list")
        val arr = obj.optJSONArray("genres") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val g = arr.getJSONObject(i)
            g.getInt("id") to g.getString("name")
        }
    }

    suspend fun details(type: String, id: Int): MediaDetails {
        val o = fetchJson(
            "/$type/$id",
            mapOf("append_to_response" to "credits,similar")
        )
        val item = parseItem(o, type)
        val genres = o.optJSONArray("genres")?.let { arr ->
            (0 until arr.length()).map { arr.getJSONObject(it).getString("name") }
        } ?: emptyList()
        val runtime = if (type == "movie") o.optInt("runtime", 0).takeIf { it > 0 } else null
        val tagline = o.optString("tagline").ifEmpty { null }

        val seasons = if (type == "tv") {
            o.optJSONArray("seasons")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val s = arr.getJSONObject(i)
                    val n = s.optInt("season_number", -1)
                    if (n < 1) return@mapNotNull null
                    Season(
                        number = n,
                        name = s.optString("name").ifEmpty { "Season $n" },
                        episodeCount = s.optInt("episode_count", 0)
                    )
                }
            } ?: emptyList()
        } else emptyList()

        val cast = o.optJSONObject("credits")?.optJSONArray("cast")?.let { arr ->
            (0 until minOf(arr.length(), 15)).map { i ->
                val c = arr.getJSONObject(i)
                CastMember(
                    name = c.getString("name"),
                    character = c.optString("character"),
                    profilePath = c.optString("profile_path").ifEmpty { null }
                )
            }
        } ?: emptyList()

        val similar = o.optJSONObject("similar")?.let { parseResults(it, type) } ?: emptyList()

        return MediaDetails(item, genres, runtime, tagline, seasons, cast, similar)
    }

    suspend fun seasonEpisodes(tvId: Int, season: Int): List<Episode> {
        val o = fetchJson("/tv/$tvId/season/$season")
        val arr = o.optJSONArray("episodes") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val e = arr.getJSONObject(i)
            Episode(
                id = e.optInt("id", 0),
                number = e.optInt("episode_number", i + 1),
                name = e.optString("name").ifEmpty { "Episode ${i + 1}" },
                overview = e.optString("overview"),
                stillPath = e.optString("still_path").ifEmpty { null },
                airDate = e.optString("air_date").ifEmpty { null }
            )
        }
    }
}
