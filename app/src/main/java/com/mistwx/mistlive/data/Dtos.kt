package com.mistwx.mistlive.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChannelDto(
    val id: String,
    val title: String,
    val icon: String? = null,
    val viewership: Int? = null,
    val online: Boolean = false
)

@Serializable
data class PublicChannelDescriptionDto(
    @SerialName("channel_id")
    val channelId: String,
    @SerialName("channel_description")
    val channelDescription: String? = null
)

@Serializable
data class ScheduleProgramDto(
    val title: String,
    val subtitle: String? = null,
    val start: String,
    val end: String,
    val duration: Long = 0L,
    val rating: String? = null,
    val description: String? = null
)
