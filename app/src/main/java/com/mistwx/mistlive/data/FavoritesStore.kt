package com.mistwx.mistlive.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.mistDataStore: DataStore<Preferences> by preferencesDataStore(name = "mist_live_prefs")

class FavoritesStore(private val context: Context) {
    private val favoritesKey = stringSetPreferencesKey("favorite_channel_ids")
    private val cachedChannelsKey = stringPreferencesKey("cached_channels_json")
    private val cachedDescriptionsKey = stringPreferencesKey("cached_descriptions_json")

    val favoriteIds: Flow<Set<String>> = context.mistDataStore.data.map { prefs ->
        prefs[favoritesKey] ?: emptySet()
    }

    suspend fun toggleFavorite(channelId: String) {
        context.mistDataStore.edit { prefs ->
            val current = prefs[favoritesKey] ?: emptySet()
            prefs[favoritesKey] = if (channelId in current) current - channelId else current + channelId
        }
    }

    suspend fun setFavorite(channelId: String, isFavorite: Boolean) {
        context.mistDataStore.edit { prefs ->
            val current = prefs[favoritesKey] ?: emptySet()
            prefs[favoritesKey] = if (isFavorite) current + channelId else current - channelId
        }
    }

    suspend fun saveChannelCache(channelsJson: String, descriptionsJson: String) {
        context.mistDataStore.edit { prefs ->
            prefs[cachedChannelsKey] = channelsJson
            prefs[cachedDescriptionsKey] = descriptionsJson
        }
    }

    suspend fun loadChannelCache(): Pair<String?, String?> {
        val prefs = context.mistDataStore.data.first()
        return prefs[cachedChannelsKey] to prefs[cachedDescriptionsKey]
    }
}
