package com.arshhispro.moviebox.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object Store {

    private const val PREFS = "moviebox"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // --- favorites ---------------------------------------------------------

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

    // --- history (recently played) ----------------------------------------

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
                    posterPath = if (o.isNull("poster")) null else o.getString("poster"),
                    timestamp = o.getLong("ts")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addHistory(ctx: Context, type: String, id: Int, title: String, posterPath: String?) {
        val entries = history(ctx).filterNot { it.type == type && it.id == id }.toMutableList()
        entries.add(0, HistoryEntry(type, id, title, posterPath, System.currentTimeMillis()))
        val arr = JSONArray()
        entries.take(40).forEach { e ->
            arr.put(JSONObject().apply {
                put("type", e.type)
                put("id", e.id)
                put("title", e.title)
                if (e.posterPath == null) put("poster", JSONObject.NULL)
                else put("poster", e.posterPath)
                put("ts", e.timestamp)
            })
        }
        prefs(ctx).edit().putString("history", arr.toString()).apply()
    }

    fun clearHistory(ctx: Context) {
        prefs(ctx).edit().remove("history").apply()
    }

    // --- settings ----------------------------------------------------------

    fun defaultServerId(ctx: Context): String =
        prefs(ctx).getString("server", "vidlink") ?: "vidlink"

    fun setDefaultServerId(ctx: Context, id: String) {
        prefs(ctx).edit().putString("server", id).apply()
    }

    // --- search history ----------------------------------------------------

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
        list.take(8).forEach { arr.put(it) }
        prefs(ctx).edit().putString("queries", arr.toString()).apply()
    }

    fun clearQueries(ctx: Context) {
        prefs(ctx).edit().remove("queries").apply()
    }

    fun clearFavorites(ctx: Context) {
        prefs(ctx).edit().remove("favorites").apply()
    }
}
