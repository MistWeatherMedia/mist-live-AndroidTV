package com.mistwx.mistlive.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class ChannelAndScheduleRepositoryTest {

    @Test
    fun `live-shaped channel JSON parses, filters offline, strips markdown, and sorts alphabetically`() = runTest {
        val channelsJson = """
            [
              {
                "id": "wlce",
                "title": "24/7 Music & Weather | WiderScan: Oregon, Ohio",
                "number": 12,
                "icon": "0e99a45f-4a97-4dc9-8f7e-ba61d4638e42",
                "banner": null,
                "background": "32162374-e418-47a9-8742-eff467ec5126",
                "color": "#000000",
                "categories": ["Weather"],
                "viewership": 14,
                "online": true
              },
              {
                "id": "offline-ch",
                "title": "AAA Offline",
                "icon": null,
                "viewership": 0,
                "online": false
              },
              {
                "id": "asrn",
                "title": "ASRN",
                "icon": null,
                "viewership": 3,
                "online": true
              }
            ]
        """.trimIndent()
        val descriptionsJson = """
            [
              { "channel_id": "wlce", "channel_description": "**Live** weather & [music](https://mistlive.tv)\nLine 2" }
            ]
        """.trimIndent()

        val channelsDto = OkHttpMistApi.DefaultJson.decodeFromString<List<ChannelDto>>(channelsJson)
        val descDto = OkHttpMistApi.DefaultJson.decodeFromString<List<PublicChannelDescriptionDto>>(descriptionsJson)

        val api = FakeMistApi(channels = channelsDto, descriptions = descDto)
        val repo = ChannelRepository(api = api, timeProviderMs = { 1_700_000_000_000L })

        val result = repo.loadChannels().getOrThrow()
        assertEquals(2, result.size)
        assertEquals("wlce", result[0].id)
        assertEquals("Live weather & music\nLine 2", result[0].description)
        assertEquals(
            "https://api.mistlive.tv/api/v1.5/image/0e99a45f-4a97-4dc9-8f7e-ba61d4638e42?width=256&height=256&fit=inside&format=png",
            result[0].iconUrl
        )
        assertEquals("https://capture.mistlive.tv/wlce.hq.webp?v=1700000000", result[0].thumbnailUrl)
        assertEquals("https://watch.mistlive.tv/hls/wlce/playlist.m3u8", result[0].streamUrl)

        assertEquals("asrn", result[1].id)
        assertNull(result[1].iconUrl)
        assertEquals("", result[1].description)
    }

    @Test
    fun `channel repository falls back to cache on network failure`() = runTest {
        val fakeCache = InMemoryChannelCache()
        val dto = ChannelDto(id = "wlce", title = "WLCE", icon = null, viewership = 1, online = true)
        fakeCache.save(listOf(dto), emptyList())

        val failingApi = FakeMistApi(throwOnChannels = true)
        val repo = ChannelRepository(api = failingApi, cache = fakeCache, timeProviderMs = { 5000L })

        val loaded = repo.loadChannels().getOrThrow()
        assertEquals(1, loaded.size)
        assertEquals("wlce", loaded[0].id)
    }

    @Test
    fun `schedule repository caches empty and non-empty results for 10 minutes`() = runTest {
        var now = 1_000_000L
        var fetchCount = 0
        val scheduleDto = ScheduleProgramDto(
            title = "Show",
            subtitle = "Sub",
            start = "2026-10-25T17:58:56Z",
            end = "2026-10-25T18:23:27Z",
            duration = 1471
        )
        val api = object : FakeMistApi() {
            override suspend fun fetchSchedule(channelId: String): List<ScheduleProgramDto> {
                fetchCount++
                return if (channelId == "wilb-tv") listOf(scheduleDto) else emptyList()
            }
        }
        val repo = ScheduleRepository(api = api, nowMs = { now })

        val first = repo.getSchedule("wilb-tv")
        assertEquals(1, first.size)
        assertEquals(1, fetchCount)

        now += 5 * 60 * 1000L
        repo.getSchedule("wilb-tv")
        assertEquals(1, fetchCount)

        // Empty result is also cached
        assertTrue(repo.getSchedule("no-sched").isEmpty())
        assertEquals(2, fetchCount)
        assertTrue(repo.getSchedule("no-sched").isEmpty())
        assertEquals(2, fetchCount)

        // After 10 minutes, refetches
        now += 6 * 60 * 1000L
        repo.getSchedule("wilb-tv")
        assertEquals(3, fetchCount)
    }

    private open class FakeMistApi(
        private val channels: List<ChannelDto> = emptyList(),
        private val descriptions: List<PublicChannelDescriptionDto> = emptyList(),
        private val throwOnChannels: Boolean = false
    ) : MistApi {
        override suspend fun fetchChannels(): List<ChannelDto> {
            if (throwOnChannels) throw IOException("Network down")
            return channels
        }

        override suspend fun fetchDescriptions(): List<PublicChannelDescriptionDto> = descriptions

        override suspend fun fetchSchedule(channelId: String): List<ScheduleProgramDto> = emptyList()

        override suspend fun checkPrivateChannelExists(channelId: String): Boolean = false
    }

    private class InMemoryChannelCache : ChannelCache {
        private var stored: Pair<List<ChannelDto>, List<PublicChannelDescriptionDto>>? = null
        override suspend fun save(
            channels: List<ChannelDto>,
            descriptions: List<PublicChannelDescriptionDto>
        ) {
            stored = channels to descriptions
        }

        override suspend fun load(): Pair<List<ChannelDto>, List<PublicChannelDescriptionDto>>? = stored
    }
}
