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
    const val IMG_W780 = "https://image.tmdb.org/t/p/w780"
    const val IMG_ORIGINAL = "https://image.tmdb.org/t/p/original"
    const val IMG_W185 = "https://image.tmdb.org/t/p/w185"

    private const val BASE = "https://api.themoviedb.org/3"
    private const val TTL_MS = 30 * 60 * 1000L

    private val cache = object : LinkedHashMap<String, Pair<Long, String>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pair<Long, String>>) =
            size > 200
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
        } ?: o.optJSONArray("genres")?.let { arr ->
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optInt("id")?.takeIf { id -> id > 0 } }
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

    private fun parsePaged(obj: JSONObject, defaultType: String? = null): PaginatedResult =
        PaginatedResult(
            items = parseResults(obj, defaultType),
            page = obj.optInt("page", 1),
            totalPages = obj.optInt("total_pages", 1).coerceAtLeast(1)
        )

    suspend fun trending(type: String = "all", timeWindow: String = "day", page: Int = 1): List<MediaItem> =
        parseResults(fetchJson("/trending/$type/$timeWindow", mapOf("page" to page.toString())), if (type == "all") null else type)

    suspend fun popularMovies(page: Int = 1): List<MediaItem> =
        parseResults(fetchJson("/movie/popular", mapOf("page" to page.toString())), "movie")

    suspend fun topRatedMovies(page: Int = 1): List<MediaItem> =
        parseResults(fetchJson("/movie/top_rated", mapOf("page" to page.toString())), "movie")

    suspend fun nowPlaying(page: Int = 1): List<MediaItem> =
        parseResults(fetchJson("/movie/now_playing", mapOf("page" to page.toString())), "movie")

    suspend fun upcomingMovies(page: Int = 1): List<MediaItem> {
        val today = java.time.LocalDate.now().toString()
        val tomorrow = java.time.LocalDate.now().plusDays(1).toString()
        return parseResults(
            fetchJson(
                "/discover/movie",
                mapOf(
                    "primary_release_date.gte" to tomorrow,
                    "sort_by" to "popularity.desc",
                    "page" to page.toString()
                )
            ),
            "movie"
        ).filter { item ->
            val d = item.date
            d != null && d > today
        }
    }

    suspend fun popularTv(page: Int = 1): List<MediaItem> =
        parseResults(fetchJson("/tv/popular", mapOf("page" to page.toString())), "tv")

    suspend fun topRatedTv(page: Int = 1): List<MediaItem> =
        parseResults(fetchJson("/tv/top_rated", mapOf("page" to page.toString())), "tv")

    /**
     * Japanese Animation discovery using TMDB's Animation genre (16) + original_language=ja
     * to avoid classifying Western animated titles as Anime.
     */
    suspend fun animeSeries(page: Int = 1, sortBy: String = "popularity.desc"): PaginatedResult =
        parsePaged(
            fetchJson(
                "/discover/tv",
                mapOf(
                    "with_genres" to "16",
                    "with_original_language" to "ja",
                    "sort_by" to sortBy,
                    "page" to page.toString()
                )
            ),
            "tv"
        )

    suspend fun animeMovies(page: Int = 1, sortBy: String = "popularity.desc"): PaginatedResult =
        parsePaged(
            fetchJson(
                "/discover/movie",
                mapOf(
                    "with_genres" to "16",
                    "with_original_language" to "ja",
                    "sort_by" to sortBy,
                    "page" to page.toString()
                )
            ),
            "movie"
        )

    suspend fun discover(type: String, genreId: Int, page: Int = 1): List<MediaItem> =
        parseResults(
            fetchJson("/discover/$type", mapOf("with_genres" to genreId.toString(), "page" to page.toString())),
            type
        )

    suspend fun discoverPaged(
        type: String,
        genreId: Int? = null,
        sortBy: String = "popularity.desc",
        page: Int = 1
    ): PaginatedResult {
        val params = buildMap {
            put("sort_by", sortBy)
            put("page", page.toString())
            if (genreId != null) put("with_genres", genreId.toString())
            if (sortBy.startsWith("vote_average")) put("vote_count.gte", "200")
        }
        return parsePaged(fetchJson("/discover/$type", params), type)
    }

    suspend fun search(query: String, page: Int = 1): List<MediaItem> =
        parseResults(fetchJson("/search/multi", mapOf("query" to query, "page" to page.toString())))

    suspend fun searchPaged(
        query: String,
        type: String = "multi",
        page: Int = 1
    ): PaginatedResult {
        val path = when (type) {
            "movie" -> "/search/movie"
            "tv" -> "/search/tv"
            else -> "/search/multi"
        }
        val defaultType = if (type == "movie" || type == "tv") type else null
        return parsePaged(fetchJson(path, mapOf("query" to query, "page" to page.toString())), defaultType)
    }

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
            mapOf("append_to_response" to "credits,similar,recommendations")
        )
        val item = parseItem(o, type)
        val genres = o.optJSONArray("genres")?.let { arr ->
            (0 until arr.length()).map { arr.getJSONObject(it).getString("name") }
        } ?: emptyList()
        val runtime = if (type == "movie") {
            o.optInt("runtime", 0).takeIf { it > 0 }
        } else {
            o.optJSONArray("episode_run_time")?.optInt(0)?.takeIf { it > 0 }
        }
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
            (0 until minOf(arr.length(), 18)).map { i ->
                val c = arr.getJSONObject(i)
                CastMember(
                    name = c.getString("name"),
                    character = c.optString("character"),
                    profilePath = c.optString("profile_path").ifEmpty { null }
                )
            }
        } ?: emptyList()

        val recs = o.optJSONObject("recommendations")?.let { parseResults(it, type) }.orEmpty()
        val sim = o.optJSONObject("similar")?.let { parseResults(it, type) }.orEmpty()
        val combinedRelated = (recs + sim).distinctBy { "${it.type}:${it.id}" }

        return MediaDetails(item, genres, runtime, tagline, seasons, cast, combinedRelated)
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
