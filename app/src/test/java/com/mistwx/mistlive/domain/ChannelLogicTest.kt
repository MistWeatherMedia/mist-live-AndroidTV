package com.mistwx.mistlive.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelLogicTest {

    @Test
    fun `stripMarkdown removes formatting and preserves line breaks and in-word underscores`() {
        val raw = "# Header\n**Bold** and *italic* and __also__ and ~~old~~ `code`\nWatch [Mist](https://mistlive.tv) on ch_01_live"
        val expected = "Header\nBold and italic and also and old code\nWatch Mist on ch_01_live"
        assertEquals(expected, stripMarkdown(raw))
    }

    @Test
    fun `buildRow without favorites has no divider and ends with AddTile`() {
        val channels = listOf(
            sampleChannel("z", "Zebra"),
            sampleChannel("a", "Alpha")
        )
        val row = buildRow(channels, emptySet())
        assertEquals(
            listOf("ch_a", "ch_z", "__add__"),
            row.map { it.key }
        )
    }

    @Test
    fun `buildRow with favorites puts favorites first, then divider, then all channels, then AddTile`() {
        val channels = listOf(
            sampleChannel("b", "Beta"),
            sampleChannel("a", "Alpha"),
            sampleChannel("c", "Gamma")
        )
        val row = buildRow(channels, setOf("c", "a"))
        assertEquals(
            listOf("fav_a", "fav_c", "divider", "ch_a", "ch_b", "ch_c", "__add__"),
            row.map { it.key }
        )
        assertTrue((row[0] as RowItem.Favorite).channel.isFavorite)
        assertTrue((row[3] as RowItem.Normal).channel.isFavorite)
        assertFalse((row[4] as RowItem.Normal).channel.isFavorite)
    }

    @Test
    fun `buildRow ignores offline favorite IDs and omits divider`() {
        val channels = listOf(sampleChannel("a", "Alpha"))
        val row = buildRow(channels, setOf("offline_fav"))
        assertEquals(listOf("ch_a", "__add__"), row.map { it.key })
    }

    @Test
    fun `cleanChannelId and validateChannelId handle valid and invalid inputs`() {
        assertEquals("wlce", cleanChannelId("  WLCE "))
        assertTrue(validateChannelId("wlce"))
        assertTrue(validateChannelId("njtwentyfour-ch01_a"))
        assertFalse(validateChannelId(""))
        assertFalse(validateChannelId("bad id"))
        assertFalse(validateChannelId("bad/id"))
        assertFalse(validateChannelId("BAD"))
    }

    private fun sampleChannel(id: String, title: String) = Channel(
        id = id,
        title = title,
        viewers = 5,
        description = "",
        iconUrl = null,
        thumbnailUrl = "https://capture.mistlive.tv/$id.hq.webp?v=1",
        streamUrl = "https://watch.mistlive.tv/hls/$id/playlist.m3u8"
    )
}
