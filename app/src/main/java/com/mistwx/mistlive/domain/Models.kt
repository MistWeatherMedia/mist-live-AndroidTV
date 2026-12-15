package com.mistwx.mistlive.domain

data class Channel(
    val id: String,
    val title: String,
    val viewers: Int?,
    val description: String,
    val iconUrl: String?,
    val thumbnailUrl: String,
    val streamUrl: String,
    val isFavorite: Boolean = false
)

data class Program(
    val title: String,
    val subtitle: String,
    val startSec: Long,
    val endSec: Long,
    val durationSec: Long,
    val rating: String? = null,
    val description: String? = null
)

sealed interface RowItem {
    val key: String

    data class Favorite(val channel: Channel) : RowItem {
        override val key: String get() = "fav_${channel.id}"
    }

    data object Divider : RowItem {
        override val key: String get() = "divider"
    }

    data class Normal(val channel: Channel) : RowItem {
        override val key: String get() = "ch_${channel.id}"
    }

    data object AddTile : RowItem {
        override val key: String get() = "__add__"
    }
}
