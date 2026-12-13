package eu.kanade.tachiyomi.animesource

import eu.kanade.tachiyomi.animesource.model.AnimeRelation
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SAnimeEpisodeUpdate
import eu.kanade.tachiyomi.animesource.model.SAnimeSeasonUpdate
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video

interface AnimeSource {
    val id: Long
    val name: String
    val lang: String get() = ""
    val supportsRelatedAnime: Boolean get() = false

    suspend fun getRelatedAnimeList(anime: SAnime): List<AnimeRelation> = emptyList()
    suspend fun getAnimeDetails(anime: SAnime): SAnime = anime
    suspend fun getEpisodeList(anime: SAnime): List<SEpisode> = emptyList()
    suspend fun getSeasonList(anime: SAnime): List<SAnime> = emptyList()
    suspend fun getHosterList(episode: SEpisode): List<Hoster> = emptyList()
    suspend fun getVideoList(hoster: Hoster): List<Video> = emptyList()
    suspend fun getVideoList(episode: SEpisode): List<Video> = emptyList()
    suspend fun resolveVideo(video: Video): Video? = video
    suspend fun getVideoUrl(video: Video): String? = video.videoUrl

    suspend fun getAnimeEpisodeUpdate(
        anime: SAnime,
        episodes: List<SEpisode>,
        fetchDetails: Boolean,
        fetchEpisodes: Boolean
    ): SAnimeEpisodeUpdate {
        val updatedAnime = if (fetchDetails) getAnimeDetails(anime) else anime
        val updatedEpisodes = if (fetchEpisodes) getEpisodeList(anime) else episodes
        return SAnimeEpisodeUpdate(updatedAnime, updatedEpisodes)
    }

    suspend fun getAnimeSeasonUpdate(
        anime: SAnime,
        seasons: List<SAnime>,
        fetchDetails: Boolean,
        fetchSeasons: Boolean
    ): SAnimeSeasonUpdate {
        val updatedAnime = if (fetchDetails) getAnimeDetails(anime) else anime
        val updatedSeasons = if (fetchSeasons) getSeasonList(anime) else seasons
        return SAnimeSeasonUpdate(updatedAnime, updatedSeasons)
    }
}
