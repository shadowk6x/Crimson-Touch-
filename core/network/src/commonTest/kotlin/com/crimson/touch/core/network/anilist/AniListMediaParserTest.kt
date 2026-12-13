package com.crimson.touch.core.network.anilist

import com.crimson.touch.core.model.MediaRelationType
import com.crimson.touch.core.model.ExternalMediaId
import com.crimson.touch.core.model.MediaIdProvider
import com.crimson.touch.core.model.MediaStatus
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AniListMediaParserTest {
    @Test
    fun parsesRelationTargetFields() {
        val media = parseMedia("""
            {
              "id": 10,
              "relations": {
                "edges": [{
                  "relationType": "SEQUEL",
                  "node": {"id": 20, "format": "TV", "status": "RELEASING"}
                }]
              }
            }
        """)

        val relation = media.relations.single()
        assertEquals(MediaRelationType.SEQUEL, relation.relationType)
        assertEquals("SEQUEL", relation.relationTypeRaw)
        assertEquals(20L, relation.media.id)
        assertEquals("TV", relation.media.format)
        assertEquals(MediaStatus.RELEASING, relation.media.status)
    }

    @Test
    fun preservesUnknownRelationType() {
        val relation = parseMedia("""
            {"relations":{"edges":[{"relationType":"FUTURE_RELATION","node":{"id":42}}]}}
        """).relations.single()

        assertEquals(MediaRelationType.UNKNOWN, relation.relationType)
        assertEquals("FUTURE_RELATION", relation.relationTypeRaw)
        assertEquals(42L, relation.media.id)
    }

    @Test
    fun missingRelationFieldsRemainNull() {
        val media = parseMedia("""
            {"relations":{"edges":[{"relationType":"PREQUEL","node":{}}]}}
        """)

        val relation = media.relations.single()
        assertEquals(MediaRelationType.PREQUEL, relation.relationType)
        assertNull(relation.media.id)
        assertNull(relation.media.format)
        assertNull(relation.media.status)
    }

    @Test
    fun incompleteAiringDataDoesNotUseZeroSentinels() {
        val schedule = parseMedia("""
            {"nextAiringEpisode":{"airingAt":1700000000,"episode":4}}
        """).nextAiringEpisode

        assertEquals(1700000000L, schedule?.airingAt)
        assertNull(schedule?.timeUntilAiring)
        assertEquals(4, schedule?.episode)
    }

    @Test
    fun absentAiringDataAndRelationsStayEmpty() {
        val media = parseMedia("{}")

        assertNull(media.nextAiringEpisode)
        assertTrue(media.relations.isEmpty())
    }

    @Test
    fun recordsOnlyProviderIdsActuallyReturnedByAniList() {
        val media = parseMedia("""{"id":10,"idMal":20}""")
        assertEquals(
            setOf(
                ExternalMediaId(MediaIdProvider.ANILIST, 10),
                ExternalMediaId(MediaIdProvider.MYANIMELIST, 20)
            ),
            media.externalIds
        )
        assertTrue(parseMedia("{}").externalIds.isEmpty())
    }

    @Test
    fun parsesTagsAndIdentifiesSpoilersAndAdult() {
        val media = parseMedia("""
            {
              "id": 100,
              "tags": [
                {"id": 1, "name": "Magic", "rank": 90, "isMediaSpoiler": false, "isGeneralSpoiler": false, "isAdult": false},
                {"id": 2, "name": "Major Plot Twist", "rank": 80, "isMediaSpoiler": true, "isGeneralSpoiler": false, "isAdult": false},
                {"id": 3, "name": "Explicit", "rank": 70, "isMediaSpoiler": false, "isGeneralSpoiler": false, "isAdult": true}
              ]
            }
        """)

        assertEquals(3, media.tags.size)
        assertEquals("Magic", media.tags[0].name)
        assertEquals(90, media.tags[0].rank)
        assertTrue(!media.tags[0].isMediaSpoiler)
        assertTrue(media.tags[1].isMediaSpoiler)
        assertTrue(media.tags[2].isAdult)
    }

    private fun parseMedia(json: String) =
        parseMediaItem(Json.parseToJsonElement(json).jsonObject)
}
