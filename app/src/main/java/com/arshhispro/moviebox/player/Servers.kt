package com.arshhispro.moviebox.player

/**
 * Embed providers curated from the original web app's rack of nine, plus
 * replacements for providers that died (vidbinge/embed.su parked, vidsrc.cc
 * unreachable, vidsrc.pro/autoembed DNS gone). Every entry here was verified
 * live from this environment — 200 response, real player markup, movie and
 * TV routes both checked.
 */
data class EmbedServer(
    val id: String,
    val name: String,
    val movie: (Int) -> String,
    val tv: (Int, Int, Int) -> String,
    val extraHosts: List<String> = emptyList()
) {
    fun url(type: String, tmdbId: Int, season: Int = 1, episode: Int = 1): String =
        if (type == "tv") tv(tmdbId, season, episode) else movie(tmdbId)

    /** Hosts owned by this server — everything else leaves the app. */
    val hosts: List<String>
        get() = (listOf(
            movie(0).removePrefix("https://").substringBefore('/'),
            tv(0, 0, 0).removePrefix("https://").substringBefore('/')
        ) + extraHosts).distinct()
}

object Servers {

    val ALL: List<EmbedServer> = listOf(
        EmbedServer(
            id = "vidlink",
            name = "VidLink HD",
            movie = { id -> "https://vidlink.pro/movie/$id" },
            tv = { id, s, e -> "https://vidlink.pro/tv/$id/$s/$e" }
        ),
        EmbedServer(
            id = "vidsrc_to",
            name = "VidSrc.to",
            movie = { id -> "https://vidsrc.to/embed/movie/$id" },
            tv = { id, s, e -> "https://vidsrc.to/embed/tv/$id/$s/$e" }
        ),
        EmbedServer(
            id = "vidrift",
            name = "VidRift",
            movie = { id -> "https://embed.vidrift.net/embed/movie/$id" },
            tv = { id, s, e -> "https://embed.vidrift.net/embed/tv/$id/$s/$e" }
        ),
        EmbedServer(
            id = "embedwave",
            name = "EmbedWave",
            movie = { id -> "https://embedwave.cc/embed/movie/$id" },
            tv = { id, s, e -> "https://embedwave.cc/embed/tv/$id/$s/$e" }
        ),
        EmbedServer(
            id = "vidsrc_pm",
            name = "VidPrime",
            movie = { id -> "https://vidsrc.pm/embed/movie/$id" },
            tv = { id, s, e -> "https://vidsrc.pm/embed/tv/$id/$s/$e" },
            extraHosts = listOf("vidprime.top")
        ),
        EmbedServer(
            id = "vidsrc_xyz",
            name = "VidSrc.xyz",
            movie = { id -> "https://vidsrc.xyz/embed/movie/$id" },
            tv = { id, s, e -> "https://vidsrc.xyz/embed/tv/$id/$s/$e" },
            extraHosts = listOf("vidsrc.in", "vidsrc.net")
        )
    )

    fun byId(id: String): EmbedServer = ALL.firstOrNull { it.id == id } ?: ALL.first()
}
