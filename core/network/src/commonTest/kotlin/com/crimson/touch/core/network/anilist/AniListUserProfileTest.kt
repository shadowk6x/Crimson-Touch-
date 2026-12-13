package com.crimson.touch.core.network.anilist

import com.crimson.touch.core.model.UserStats
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class AniListUserProfileTest {
    @Test
    fun mapsPublicProfileWithoutInventingStatsOrAuthenticatedState() {
        val user = parseUserProfile(
            Json.parseToJsonElement(
                """{
                    "id": 41,
                    "name": "sample-user",
                    "about": "Anime fan",
                    "avatar": {"large": "https://example.invalid/avatar.png"},
                    "bannerImage": "https://example.invalid/banner.jpg",
                    "unreadNotificationCount": 3
                }"""
            ).jsonObject
        )

        assertEquals(41L, user.id)
        assertEquals("sample-user", user.name)
        assertEquals("Anime fan", user.about)
        assertEquals("https://example.invalid/avatar.png", user.avatar)
        assertEquals("https://example.invalid/banner.jpg", user.banner)
        assertEquals(3, user.unreadNotificationCount)
        assertFalse(user.isLoggedIn)
        assertNull(user.stats)
    }

    @Test
    fun unavailableStatValuesDoNotDefaultToZero() {
        val stats = UserStats()

        assertNull(stats.episodesWatched)
        assertNull(stats.daysWatched)
        assertNull(stats.animeMeanScore)
        assertNull(stats.animeCount)
        assertNull(stats.chaptersRead)
        assertNull(stats.volumesRead)
        assertNull(stats.mangaMeanScore)
        assertNull(stats.mangaCount)
        assertNull(stats.formatBreakdown)
    }
}
