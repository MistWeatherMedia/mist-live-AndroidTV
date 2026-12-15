package com.mistwx.mistlive.domain

import com.mistwx.mistlive.data.MistHosts

private val LINK_REGEX = Regex("""\[([^\]]+)]\([^)]+\)""")
private val HEADING_REGEX = Regex("""(?m)^#{1,6}\s+""")
private val BOLD_ASTERISK_REGEX = Regex("""\*\*(.+?)\*\*""")
private val BOLD_UNDERSCORE_REGEX = Regex("""__(.+?)__""")
private val STRIKE_REGEX = Regex("""~~(.+?)~~""")
private val CODE_REGEX = Regex("""`([^`]+)`""")
private val ITALIC_ASTERISK_REGEX = Regex("""(?<!\w)\*([^*]+?)\*(?!\w)""")
private val ITALIC_UNDERSCORE_REGEX = Regex("""(?<!\w)_([^_]+?)_(?!\w)""")

private val CHANNEL_ID_REGEX = Regex("^[a-z0-9_-]+$")
fun stripMarkdown(input: String): String {
    if (input.isEmpty()) return ""
    var result = input
    result = LINK_REGEX.replace(result, "$1")
    result = HEADING_REGEX.replace(result, "")
    result = BOLD_ASTERISK_REGEX.replace(result, "$1")
    result = BOLD_UNDERSCORE_REGEX.replace(result, "$1")
    result = STRIKE_REGEX.replace(result, "$1")
    result = CODE_REGEX.replace(result, "$1")
    result = ITALIC_ASTERISK_REGEX.replace(result, "$1")
    result = ITALIC_UNDERSCORE_REGEX.replace(result, "$1")
    return result
}

fun buildRow(channels: List<Channel>, favoriteIds: Set<String>): List<RowItem> {
    val sorted = channels.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    val items = ArrayList<RowItem>(sorted.size * 2 + 2)

    val favorites = sorted.filter { it.id in favoriteIds }
    if (favorites.isNotEmpty()) {
        favorites.forEach { items.add(RowItem.Favorite(it.copy(isFavorite = true))) }
        items.add(RowItem.Divider)
    }

    sorted.forEach { ch ->
        items.add(RowItem.Normal(ch.copy(isFavorite = ch.id in favoriteIds)))
    }
    items.add(RowItem.AddTile)
    return items
}

fun cleanChannelId(raw: String): String = raw.trim().lowercase()

fun validateChannelId(id: String): Boolean = CHANNEL_ID_REGEX.matches(id)

fun createPrivateChannel(id: String, cacheBuster: Long = 0L): Channel = Channel(
    id = id,
    title = id,
    viewers = null,
    description = "",
    iconUrl = null,
    thumbnailUrl = MistHosts.thumbnailUrl(id, cacheBuster),
    streamUrl = MistHosts.streamUrl(id),
    isFavorite = false
)
