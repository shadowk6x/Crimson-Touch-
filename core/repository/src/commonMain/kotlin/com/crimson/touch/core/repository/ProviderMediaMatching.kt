package com.crimson.touch.core.repository

import com.crimson.touch.core.model.Media

data class ScoredProviderMedia(val media: Media, val score: Float)

sealed interface ProviderMatchDecision {
    data class Automatic(val match: ScoredProviderMedia) : ProviderMatchDecision
    data class Candidates(val matches: List<ScoredProviderMedia>) : ProviderMatchDecision
    data object NoMatch : ProviderMatchDecision
}

const val PROVIDER_MATCH_THRESHOLD = 0.75f

/** Builds an ordered search query set prioritizing English, Romaji, and Cleaned titles. */
fun providerSearchQueries(media: DetailMedia): List<String> = buildList {
    media.titleEnglish?.takeIf(String::isNotBlank)?.let(::add)
    media.titleRomaji?.takeIf(String::isNotBlank)?.let(::add)
    media.titleNative?.takeIf(String::isNotBlank)?.let(::add)
    media.displayTitle.takeIf(String::isNotBlank)?.let(::add)
    media.titleEnglish?.let(::cleanTitleForSearch)?.takeIf(String::isNotBlank)?.let(::add)
    media.titleRomaji?.let(::cleanTitleForSearch)?.takeIf(String::isNotBlank)?.let(::add)
    media.synonyms.asSequence().filter(String::isNotBlank).take(3).forEach(::add)
}.distinctBy { it.trim().lowercase() }.take(8)

fun providerSearchQueries(media: Media): List<String> = buildList {
    media.title.english?.takeIf(String::isNotBlank)?.let(::add)
    media.title.romaji?.takeIf(String::isNotBlank)?.let(::add)
    media.title.native?.takeIf(String::isNotBlank)?.let(::add)
    media.title.userPreferred.takeIf(String::isNotBlank)?.let(::add)
    media.title.english?.let(::cleanTitleForSearch)?.takeIf(String::isNotBlank)?.let(::add)
    media.title.romaji?.let(::cleanTitleForSearch)?.takeIf(String::isNotBlank)?.let(::add)
    media.synonyms.asSequence().filter(String::isNotBlank).take(3).forEach(::add)
}.distinctBy { it.trim().lowercase() }.take(8)

fun scoreProviderMedia(target: DetailMedia, candidate: Media): Float {
    if (target.anilistId > 0 && candidate.anilistId == target.anilistId) return 1f
    val targetTitles = listOfNotNull(target.titleEnglish, target.titleRomaji, target.titleNative) + target.synonyms
    val candidateTitles = listOfNotNull(candidate.title.english, candidate.title.romaji, candidate.title.userPreferred, candidate.title.native)
    return computeBestSimilarity(targetTitles, candidateTitles)
}

fun scoreProviderMedia(target: Media, candidate: Media): Float {
    if (target.anilistId != null && candidate.anilistId == target.anilistId && target.anilistId!! > 0) return 1f
    val targetTitles = listOfNotNull(target.title.english, target.title.romaji, target.title.userPreferred, target.title.native) + target.synonyms
    val candidateTitles = listOfNotNull(candidate.title.english, candidate.title.romaji, candidate.title.userPreferred, candidate.title.native)
    return computeBestSimilarity(targetTitles, candidateTitles)
}

fun decideProviderMatch(target: DetailMedia, candidates: List<Media>, threshold: Float = PROVIDER_MATCH_THRESHOLD): ProviderMatchDecision {
    val ranked = candidates
        .distinctBy { it.id }
        .map { ScoredProviderMedia(it, scoreProviderMedia(target, it)) }
        .sortedWith(compareByDescending<ScoredProviderMedia> { it.score }.thenBy { it.media.title.english ?: it.media.title.userPreferred })

    val top = ranked.firstOrNull() ?: return ProviderMatchDecision.NoMatch
    return when {
        top.score >= threshold -> ProviderMatchDecision.Automatic(top)
        else -> ProviderMatchDecision.Candidates(ranked.take(5))
    }
}

fun decideProviderMatch(target: Media, candidates: List<Media>, threshold: Float = PROVIDER_MATCH_THRESHOLD): ProviderMatchDecision {
    val ranked = candidates
        .distinctBy { it.id }
        .map { ScoredProviderMedia(it, scoreProviderMedia(target, it)) }
        .sortedWith(compareByDescending<ScoredProviderMedia> { it.score }.thenBy { it.media.title.english ?: it.media.title.userPreferred })

    val top = ranked.firstOrNull() ?: return ProviderMatchDecision.NoMatch
    return when {
        top.score >= threshold -> ProviderMatchDecision.Automatic(top)
        else -> ProviderMatchDecision.Candidates(ranked.take(5))
    }
}

fun selectManualProviderMedia(results: List<Media>, providerMediaId: String): Media? =
    results.firstOrNull { it.id == providerMediaId }

private fun computeBestSimilarity(targetTitles: List<String>, candidateTitles: List<String>): Float {
    var best = 0f
    for (t in targetTitles) {
        if (t.isBlank()) continue
        val tNorm = normalizeProviderTitle(t)
        val tSeason = seasonNumber(t)
        for (c in candidateTitles) {
            if (c.isBlank()) continue
            val cNorm = normalizeProviderTitle(c)
            val cSeason = seasonNumber(c)

            val baseSimilarity = if (tNorm == cNorm && tNorm.isNotEmpty()) 1f else titleSimilarity(tNorm, cNorm)
            val adjusted = when {
                tSeason == null || cSeason == null -> baseSimilarity
                tSeason == cSeason -> (baseSimilarity + 0.08f).coerceAtMost(1f)
                else -> (baseSimilarity - 0.35f).coerceAtLeast(0f)
            }
            if (adjusted > best) {
                best = adjusted
            }
        }
    }
    return best
}

private fun titleSimilarity(a: String, b: String): Float {
    if (a.isEmpty() || b.isEmpty()) return 0f
    if (a == b) return 1f

    val maxLength = maxOf(a.length, b.length)
    val editSimilarity = 1f - levenshtein(a, b).toFloat() / maxLength

    val aWords = a.split(' ').filter { it.isNotBlank() && it.length > 1 }.toSet()
    val bWords = b.split(' ').filter { it.isNotBlank() && it.length > 1 }.toSet()
    val dice = if (aWords.isEmpty() || bWords.isEmpty()) 0f else 2f * aWords.intersect(bWords).size / (aWords.size + bWords.size)

    return maxOf(editSimilarity, dice)
}

internal fun cleanTitleForSearch(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    return raw
        .replace(Regex("\\[.*?\\]"), " ")
        .replace(Regex("\\(.*?\\)"), " ")
        .replace(Regex("\\{.*?\\}"), " ")
        .replace(Regex("(?i)\\b(1080p|720p|4k|bd|bluray|uncensored|dual audio|multi-audio|repack|hevc|x264|x265)\\b"), " ")
        .replace(Regex("[^a-zA-Z0-9\\s]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

internal fun normalizeProviderTitle(value: String): String {
    val withoutSeason = value.lowercase()
        .replace(Regex("\\[.*?\\]"), " ")
        .replace(Regex("\\(.*?\\)"), " ")
        .replace(Regex("(?i)\\b(1080p|720p|4k|bd|bluray|uncensored|dual audio|multi-audio|repack|hevc|x264|x265)\\b"), " ")
        .replace(Regex("(?i)\\bseason\\s+\\d+\\b"), " ")
        .replace(Regex("(?i)\\b\\d+(st|nd|rd|th)\\s+season\\b"), " ")
        .replace(Regex("(?i)\\bs\\s*\\d+\\b"), " ")
        .replace(Regex("(?i)\\b(part|cour)\\s+\\d+\\b"), " ")
    return withoutSeason.filter { it.isLetterOrDigit() || it.isWhitespace() }
        .split(Regex("\\s+"))
        .filter(String::isNotBlank)
        .joinToString(" ")
}

private fun seasonNumber(value: String): Int? {
    val normalized = value.lowercase()
    val patterns = listOf(
        Regex("(?i)\\bseason\\s+(\\d+)\\b"),
        Regex("(?i)\\b(\\d+)(?:st|nd|rd|th)\\s+season\\b"),
        Regex("(?i)\\bs\\s*(\\d+)\\b"),
        Regex("(?i)\\bpart\\s+(\\d+)\\b"),
        Regex("(?i)\\bcour\\s+(\\d+)\\b")
    )
    return patterns.firstNotNullOfOrNull { it.find(normalized)?.groupValues?.getOrNull(1)?.toIntOrNull() }
}

private fun levenshtein(left: String, right: String): Int {
    var previous = IntArray(right.length + 1) { it }
    for (i in left.indices) {
        val current = IntArray(right.length + 1)
        current[0] = i + 1
        for (j in right.indices) {
            val substitution = previous[j] + if (left[i] == right[j]) 0 else 1
            current[j + 1] = minOf(current[j] + 1, previous[j + 1] + 1, substitution)
        }
        previous = current
    }
    return previous[right.length]
}
