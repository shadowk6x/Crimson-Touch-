package eu.kanade.tachiyomi.animesource.model

data class AnimesPage(
    val animes: List<SAnime>,
    val hasNextPage: Boolean
)

class AnimeFilterList(val list: List<AnimeFilter<*>> = emptyList()) : List<AnimeFilter<*>> by list {
    constructor(vararg filters: AnimeFilter<*>) : this(filters.toList())
}
