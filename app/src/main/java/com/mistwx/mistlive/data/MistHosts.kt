package com.mistwx.mistlive.data

object MistHosts {
    const val API_BASE = "https://api.mistlive.tv"
    const val CAPTURE_BASE = "https://capture.mistlive.tv"
    const val WATCH_BASE = "https://watch.mistlive.tv"

    const val CHANNELS_URL = "$API_BASE/api/v1.5/channels"
    const val PUBLIC_CHANNELS_URL = "$API_BASE/api/public-channels"

    fun iconUrl(uuid: String): String =
        "$API_BASE/api/v1.5/image/$uuid?width=256&height=256&fit=inside&format=png"

    fun thumbnailUrl(channelId: String, cacheBuster: Long): String =
        "$CAPTURE_BASE/$channelId.hq.webp?v=$cacheBuster"

    fun streamUrl(channelId: String): String =
        "$WATCH_BASE/hls/$channelId/playlist.m3u8"

    fun scheduleUrl(channelId: String): String =
        "$API_BASE/api/v1.5/channel/$channelId/schedule"
}
