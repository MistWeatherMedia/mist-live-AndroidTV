package com.mistwx.mistlive.data

import com.mistwx.mistlive.domain.Channel
import com.mistwx.mistlive.domain.stripMarkdown
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json

interface ChannelCache {
    suspend fun save(channels: List<ChannelDto>, descriptions: List<PublicChannelDescriptionDto>)
    suspend fun load(): Pair<List<ChannelDto>, List<PublicChannelDescriptionDto>>?
}

class DataStoreChannelCache(
    private val store: FavoritesStore,
    private val json: Json = OkHttpMistApi.DefaultJson
) : ChannelCache {
    override suspend fun save(
        channels: List<ChannelDto>,
        descriptions: List<PublicChannelDescriptionDto>
    ) {
        store.saveChannelCache(
            channelsJson = json.encodeToString(channels),
            descriptionsJson = json.encodeToString(descriptions)
        )
    }

    override suspend fun load(): Pair<List<ChannelDto>, List<PublicChannelDescriptionDto>>? {
        val (channelsStr, descStr) = store.loadChannelCache()
        if (channelsStr.isNullOrBlank()) return null
        return try {
            val channels = json.decodeFromString<List<ChannelDto>>(channelsStr)
            val descriptions = if (descStr.isNullOrBlank()) {
                emptyList()
            } else {
                json.decodeFromString<List<PublicChannelDescriptionDto>>(descStr)
            }
            channels to descriptions
        } catch (_: Exception) {
            null
        }
    }
}

class ChannelRepository(
    private val api: MistApi,
    private val cache: ChannelCache? = null,
    private val timeProviderMs: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun loadChannels(): Result<List<Channel>> {
        val cacheBuster = timeProviderMs() / 1000L
        return try {
            val (channelDtos, descriptionDtos) = coroutineScope {
                val channelsDeferred = async { api.fetchChannels() }
                val descriptionsDeferred = async {
                    runCatching { api.fetchDescriptions() }.getOrElse { emptyList() }
                }
                channelsDeferred.await() to descriptionsDeferred.await()
            }
            cache?.save(channelDtos, descriptionDtos)
            Result.success(buildChannels(channelDtos, descriptionDtos, cacheBuster))
        } catch (t: Throwable) {
            val cached = cache?.load()
            if (cached != null) {
                Result.success(buildChannels(cached.first, cached.second, cacheBuster))
            } else {
                Result.failure(t)
            }
        }
    }

    internal fun buildChannels(
        channelDtos: List<ChannelDto>,
        descriptionDtos: List<PublicChannelDescriptionDto>,
        cacheBuster: Long
    ): List<Channel> {
        val descById = descriptionDtos.associate { it.channelId to (it.channelDescription ?: "") }
        return channelDtos
            .asSequence()
            .filter { it.online }
            .map { dto ->
                val rawDesc = descById[dto.id].orEmpty()
                Channel(
                    id = dto.id,
                    title = dto.title,
                    viewers = dto.viewership,
                    description = stripMarkdown(rawDesc),
                    iconUrl = dto.icon?.takeIf { it.isNotBlank() }?.let { MistHosts.iconUrl(it) },
                    thumbnailUrl = MistHosts.thumbnailUrl(dto.id, cacheBuster),
                    streamUrl = MistHosts.streamUrl(dto.id)
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
            .toList()
    }
}
