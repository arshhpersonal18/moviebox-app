package com.arshhispro.moviebox.data

import android.content.Context
import android.content.SharedPreferences
import coil.Coil
import coil.annotation.ExperimentalCoilApi
import com.arshhispro.moviebox.ui.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

object Store {

    private const val PREFS = "moviebox"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteKeys(ctx: Context): Set<String> =
        prefs(ctx).getStringSet("favorites", emptySet()) ?: emptySet()

    fun isFavorite(ctx: Context, type: String, id: Int): Boolean =
        favoriteKeys(ctx).contains("$type:$id")

    fun toggleFavorite(ctx: Context, type: String, id: Int): Boolean {
        val key = "$type:$id"
        val current = favoriteKeys(ctx).toMutableSet()
        val added = if (current.contains(key)) current.remove(key) else current.add(key)
        prefs(ctx).edit().putStringSet("favorites", current).apply()
        return added
    }

    fun removeFavorite(ctx: Context, type: String, id: Int) {
        val key = "$type:$id"
        val current = favoriteKeys(ctx).toMutableSet()
        if (current.remove(key)) {
            prefs(ctx).edit().putStringSet("favorites", current).apply()
        }
    }

    fun history(ctx: Context): List<HistoryEntry> {
        val raw = prefs(ctx).getString("history", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                HistoryEntry(
                    type = o.getString("type"),
                    id = o.getInt("id"),
                    title = o.getString("title"),
                    posterPath = if (o.isNull("poster")) null else o.optString("poster").ifEmpty { null },
                    timestamp = o.getLong("ts"),
                    backdropPath = if (o.isNull("backdrop")) null else o.optString("backdrop").ifEmpty { null },
                    seasonNumber = if (o.has("season") && !o.isNull("season")) o.optInt("season", 0).takeIf { it > 0 } else null,
                    episodeNumber = if (o.has("episode") && !o.isNull("episode")) o.optInt("episode", 0).takeIf { it > 0 } else null,
                    episodeName = if (o.has("epName") && !o.isNull("epName")) o.optString("epName").ifEmpty { null } else null
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addHistory(
        ctx: Context,
        type: String,
        id: Int,
        title: String,
        posterPath: String?,
        backdropPath: String? = null,
        seasonNumber: Int? = null,
        episodeNumber: Int? = null,
        episodeName: String? = null
    ) {
        val existing = history(ctx).firstOrNull { it.type == type && it.id == id }
        val entries = history(ctx).filterNot { it.type == type && it.id == id }.toMutableList()
        entries.add(
            0,
            HistoryEntry(
                type = type,
                id = id,
                title = title,
                posterPath = posterPath ?: existing?.posterPath,
                timestamp = System.currentTimeMillis(),
                backdropPath = backdropPath ?: existing?.backdropPath,
                seasonNumber = seasonNumber ?: existing?.seasonNumber,
                episodeNumber = episodeNumber ?: existing?.episodeNumber,
                episodeName = episodeName ?: existing?.episodeName
            )
        )
        saveHistoryList(ctx, entries)
    }

    fun removeHistory(ctx: Context, type: String, id: Int) {
        val entries = history(ctx).filterNot { it.type == type && it.id == id }
        saveHistoryList(ctx, entries)
    }

    private fun saveHistoryList(ctx: Context, entries: List<HistoryEntry>) {
        val arr = JSONArray()
        entries.take(40).forEach { e ->
            arr.put(JSONObject().apply {
                put("type", e.type)
                put("id", e.id)
                put("title", e.title)
                if (e.posterPath == null) put("poster", JSONObject.NULL) else put("poster", e.posterPath)
                put("ts", e.timestamp)
                if (e.backdropPath == null) put("backdrop", JSONObject.NULL) else put("backdrop", e.backdropPath)
                if (e.seasonNumber == null) put("season", JSONObject.NULL) else put("season", e.seasonNumber)
                if (e.episodeNumber == null) put("episode", JSONObject.NULL) else put("episode", e.episodeNumber)
                if (e.episodeName == null) put("epName", JSONObject.NULL) else put("epName", e.episodeName)
            })
        }
        prefs(ctx).edit().putString("history", arr.toString()).apply()
    }

    fun clearHistory(ctx: Context) {
        prefs(ctx).edit().remove("history").apply()
    }

    fun defaultServerId(ctx: Context): String =
        prefs(ctx).getString("server", "vidlink") ?: "vidlink"

    fun setDefaultServerId(ctx: Context, id: String) {
        prefs(ctx).edit().putString("server", id).apply()
    }

    fun themeMode(ctx: Context): ThemeMode =
        ThemeMode.fromKey(prefs(ctx).getString("theme_mode", ThemeMode.DARK.key))

    fun setThemeMode(ctx: Context, mode: ThemeMode) {
        prefs(ctx).edit().putString("theme_mode", mode.key).apply()
    }

    fun lastQueries(ctx: Context): List<String> {
        val raw = prefs(ctx).getString("queries", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    fun addQuery(ctx: Context, query: String) {
        val q = query.trim()
        if (q.length < 2) return
        val list = lastQueries(ctx).filterNot { it.equals(q, ignoreCase = true) }.toMutableList()
        list.add(0, q)
        val arr = JSONArray()
        list.take(10).forEach { arr.put(it) }
        prefs(ctx).edit().putString("queries", arr.toString()).apply()
    }

    fun clearQueries(ctx: Context) {
        prefs(ctx).edit().remove("queries").apply()
    }

    fun clearFavorites(ctx: Context) {
        prefs(ctx).edit().remove("favorites").apply()
    }

    @OptIn(ExperimentalCoilApi::class)
    fun clearImageCache(ctx: Context) {
        runCatching {
            val loader = Coil.imageLoader(ctx)
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
    }
}
