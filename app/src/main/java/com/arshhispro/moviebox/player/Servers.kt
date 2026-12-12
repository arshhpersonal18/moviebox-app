package com.arshhispro.moviebox.player

data class EmbedServer(
    val id: String,
    val name: String,
    val movie: (Int) -> String,
    val tv: (Int, Int, Int) -> String,
    val extraHosts: List<String> = emptyList()
) {
    fun url(type: String, tmdbId: Int, season: Int = 1, episode: Int = 1): String =
        if (type == "tv") tv(tmdbId, season, episode) else movie(tmdbId)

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
        ),
        EmbedServer(
            id = "vidapi",
            name = "VidAPI",
            movie = { id -> "https://vidapi.xyz/embed/movie/$id" },
            tv = { id, s, e -> "https://vidapi.xyz/embed/tv/$id/$s/$e" }
        ),
        EmbedServer(
            id = "autoembed",
            name = "AutoEmbed",
            movie = { id -> "https://player.autoembed.cc/embed/movie/$id" },
            tv = { id, s, e -> "https://player.autoembed.cc/embed/tv/$id/$s/$e" }
        ),
        EmbedServer(
            id = "multiembed",
            name = "MultiEmbed",
            movie = { id -> "https://multiembed.mov/?video_id=$id&tmdb=1" },
            tv = { id, s, e -> "https://multiembed.mov/?video_id=$id&tmdb=1&s=$s&e=$e" }
        ),
        EmbedServer(
            id = "twoembed",
            name = "2Embed",
            movie = { id -> "https://www.2embed.cc/embed/$id" },
            tv = { id, s, e -> "https://www.2embed.cc/embedtv/$id&s=$s&e=$e" }
        ),
        EmbedServer(
            id = "moviesapi",
            name = "MoviesAPI",
            movie = { id -> "https://moviesapi.club/movie/$id" },
            tv = { id, s, e -> "https://moviesapi.club/tv/$id-$s-$e" }
        ),
        EmbedServer(
            id = "nontongo",
            name = "Nontongo",
            movie = { id -> "https://www.nontongo.win/embed/movie/$id" },
            tv = { id, s, e -> "https://www.nontongo.win/embed/tv/$id/$s/$e" }
        )
    )

    fun byId(id: String): EmbedServer = ALL.firstOrNull { it.id == id } ?: ALL.first()
}
