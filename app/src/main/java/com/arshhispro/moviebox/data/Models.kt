package com.arshhispro.moviebox.data

data class MediaItem(
    val id: Int,
    val type: String,
    val title: String,
    val overview: String,
    val posterPath: String?,
    val backdropPath: String?,
    val voteAverage: Double,
    val date: String?,
    val genreIds: List<Int>
) {
    val year: String?
        get() = date?.take(4)?.takeIf { it.length == 4 }
}

data class CastMember(
    val name: String,
    val character: String,
    val profilePath: String?
)

data class Season(
    val number: Int,
    val name: String,
    val episodeCount: Int
)

data class Episode(
    val id: Int,
    val number: Int,
    val name: String,
    val overview: String,
    val stillPath: String?,
    val airDate: String?
)

data class MediaDetails(
    val item: MediaItem,
    val genres: List<String>,
    val runtime: Int?,
    val tagline: String?,
    val seasons: List<Season>,
    val cast: List<CastMember>,
    val similar: List<MediaItem>
)

data class HistoryEntry(
    val type: String,
    val id: Int,
    val title: String,
    val posterPath: String?,
    val timestamp: Long,
    val backdropPath: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val episodeName: String? = null
)

data class PaginatedResult(
    val items: List<MediaItem>,
    val page: Int,
    val totalPages: Int
) {
    val hasMore: Boolean get() = page < totalPages
}
