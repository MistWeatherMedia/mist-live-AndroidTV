package com.mistwx.mistlive.ui.home

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import com.mistwx.mistlive.data.ChannelRepository
import com.mistwx.mistlive.data.DataStoreChannelCache
import com.mistwx.mistlive.data.FavoritesStore
import com.mistwx.mistlive.data.OkHttpMistApi
import com.mistwx.mistlive.data.ScheduleRepository
import com.mistwx.mistlive.domain.Channel
import com.mistwx.mistlive.domain.Program
import com.mistwx.mistlive.domain.RowItem
import com.mistwx.mistlive.domain.buildRow
import com.mistwx.mistlive.domain.cleanChannelId
import com.mistwx.mistlive.domain.createPrivateChannel
import com.mistwx.mistlive.domain.formatNextLine
import com.mistwx.mistlive.domain.formatNowLine
import com.mistwx.mistlive.domain.nowNext
import com.mistwx.mistlive.domain.validateChannelId
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class HomeScheduleLines(
    val nowLine: String? = null,
    val nextLine: String? = null
)

@Immutable
data class PrivateDialogState(
    val isOpen: Boolean = false,
    val inputText: String = "",
    val message: String = DEFAULT_PRIVATE_MSG,
    val isChecking: Boolean = false
) {
    companion object {
        const val DEFAULT_PRIVATE_MSG = "Type a channel's ID to watch a private/unlisted channel."
    }
}

@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val focusableItems: List<RowItem> = emptyList(),
    val hasFavorites: Boolean = false,
    val focusedIndex: Int = 0,
    val scheduleLines: HomeScheduleLines = HomeScheduleLines(),
    val privateDialog: PrivateDialogState = PrivateDialogState()
) {
    val focusedItem: RowItem?
        get() = focusableItems.getOrNull(focusedIndex)
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val api = OkHttpMistApi()
    private val favoritesStore = FavoritesStore(application)
    private val repository = ChannelRepository(
        api = api,
        cache = DataStoreChannelCache(favoritesStore)
    )
    private val scheduleRepository = ScheduleRepository(api = api)

    private val channelsState = MutableStateFlow<List<Channel>?>(null)
    private val isLoadingState = MutableStateFlow(true)
    private val errorState = MutableStateFlow<String?>(null)
    private val focusedIndexState = MutableStateFlow(0)
    private val scheduleLinesState = MutableStateFlow(HomeScheduleLines())
    private val privateDialogState = MutableStateFlow(PrivateDialogState())

    private val _playChannelEvents = MutableSharedFlow<Channel>(extraBufferCapacity = 4)
    val playChannelEvents: SharedFlow<Channel> = _playChannelEvents.asSharedFlow()

    private var scheduleJob: Job? = null
    private var pendingDeepLinkId: String? = null

    val uiState: StateFlow<HomeUiState> = combine(
        channelsState,
        favoritesStore.favoriteIds,
        isLoadingState,
        errorState,
        focusedIndexState,
        scheduleLinesState,
        privateDialogState
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val channels = values[0] as List<Channel>?
        @Suppress("UNCHECKED_CAST")
        val favoriteIds = values[1] as Set<String>
        val isLoading = values[2] as Boolean
        val error = values[3] as String?
        val focusedIndex = values[4] as Int
        val scheduleLines = values[5] as HomeScheduleLines
        val privateDialog = values[6] as PrivateDialogState

        if (channels == null) {
            HomeUiState(
                isLoading = isLoading,
                errorMessage = error,
                privateDialog = privateDialog
            )
        } else {
            val row = buildRow(channels, favoriteIds)
            val hasFavorites = row.any { it is RowItem.Divider }
            val focusable = row.filterNot { it is RowItem.Divider }
            val clampedIndex = focusedIndex.coerceIn(0, (focusable.size - 1).coerceAtLeast(0))
            HomeUiState(
                isLoading = false,
                errorMessage = null,
                focusableItems = focusable,
                hasFavorites = hasFavorites,
                focusedIndex = clampedIndex,
                scheduleLines = scheduleLines,
                privateDialog = privateDialog
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(isLoading = true)
    )

    init {
        loadChannels()
        observeFocusedSchedule()
    }

    fun loadChannels() {
        viewModelScope.launch {
            isLoadingState.value = true
            errorState.value = null
            repository.loadChannels()
                .onSuccess { list ->
                    channelsState.value = list
                    isLoadingState.value = false
                    prefetchIcons(list)
                    consumePendingDeepLink(list)
                }
                .onFailure { err ->
                    isLoadingState.value = false
                    errorState.value = err.message ?: "Unable to load channels"
                    consumePendingDeepLink(emptyList())
                }
        }
    }

    fun handleDeepLink(uri: Uri?) {
        if (uri == null) return
        val rawId = when {
            uri.scheme == "mistlive" && uri.host == "channel" -> uri.pathSegments.firstOrNull()
            else -> uri.pathSegments.lastOrNull()
        } ?: return

        val cleaned = cleanChannelId(rawId)
        if (!validateChannelId(cleaned)) return

        val loaded = channelsState.value
        if (loaded == null) {
            pendingDeepLinkId = cleaned
        } else {
            launchDeepLinkChannel(cleaned, loaded)
        }
    }

    private fun consumePendingDeepLink(loaded: List<Channel>) {
        val pending = pendingDeepLinkId ?: return
        pendingDeepLinkId = null
        launchDeepLinkChannel(pending, loaded)
    }

    private fun launchDeepLinkChannel(id: String, loaded: List<Channel>) {
        val matched = loaded.firstOrNull { it.id.equals(id, ignoreCase = true) }
        val channel = matched ?: createPrivateChannel(id)
        _playChannelEvents.tryEmit(channel)
    }

    fun openPrivateChannelDialog() {
        privateDialogState.value = PrivateDialogState(
            isOpen = true,
            inputText = "",
            message = PrivateDialogState.DEFAULT_PRIVATE_MSG,
            isChecking = false
        )
    }

    fun dismissPrivateChannelDialog() {
        privateDialogState.update { it.copy(isOpen = false, isChecking = false) }
    }

    fun updatePrivateChannelInput(text: String) {
        privateDialogState.update { it.copy(inputText = text) }
    }

    fun submitPrivateChannelId() {
        val current = privateDialogState.value
        if (current.isChecking) return

        val cleaned = cleanChannelId(current.inputText)
        if (cleaned.isEmpty() || !validateChannelId(cleaned)) {
            privateDialogState.value = current.copy(
                inputText = cleaned,
                message = "Channel IDs only use letters, numbers, - and _."
            )
            return
        }

        val existing = channelsState.value?.firstOrNull { it.id.equals(cleaned, ignoreCase = true) }
        if (existing != null) {
            privateDialogState.update { it.copy(isOpen = false, isChecking = false) }
            _playChannelEvents.tryEmit(existing)
            return
        }

        privateDialogState.value = current.copy(
            inputText = cleaned,
            isChecking = true,
            message = "Checking channel '$cleaned'..."
        )
        viewModelScope.launch {
            val exists = runCatching { api.checkPrivateChannelExists(cleaned) }.getOrDefault(false)
            if (exists) {
                privateDialogState.update { it.copy(isOpen = false, isChecking = false) }
                _playChannelEvents.tryEmit(createPrivateChannel(cleaned))
            } else {
                privateDialogState.value = PrivateDialogState(
                    isOpen = true,
                    inputText = cleaned,
                    message = "No channel found for '$cleaned'. Check the ID and try again.",
                    isChecking = false
                )
            }
        }
    }

    private fun prefetchIcons(channels: List<Channel>) {
        val app = getApplication<Application>()
        val imageLoader = SingletonImageLoader.get(app)
        for (channel in channels) {
            val url = channel.iconUrl ?: continue
            imageLoader.enqueue(
                ImageRequest.Builder(app)
                    .data(url)
                    .size(256, 256)
                    .build()
            )
        }
    }

    private fun observeFocusedSchedule() {
        viewModelScope.launch {
            uiState
                .map { state ->
                    when (val item = state.focusedItem) {
                        is RowItem.Favorite -> item.channel.id
                        is RowItem.Normal -> item.channel.id
                        else -> null
                    }
                }
                .distinctUntilChanged()
                .collect { channelId ->
                    scheduleJob?.cancel()
                    if (channelId == null) {
                        scheduleLinesState.value = HomeScheduleLines()
                        return@collect
                    }

                    val cached = scheduleRepository.getCachedSchedule(channelId)
                    if (cached != null) {
                        scheduleLinesState.value = buildScheduleLines(cached)
                        return@collect
                    }

                    scheduleLinesState.value = HomeScheduleLines()
                    scheduleJob = viewModelScope.launch {
                        delay(SCHEDULE_DEBOUNCE_MS)
                        val programs = scheduleRepository.getSchedule(channelId)
                        scheduleLinesState.value = buildScheduleLines(programs)
                    }
                }
        }
    }

    private fun buildScheduleLines(programs: List<Program>): HomeScheduleLines {
        if (programs.isEmpty()) return HomeScheduleLines()
        val nowSec = System.currentTimeMillis() / 1000L
        val (now, next) = nowNext(programs, nowSec)
        return HomeScheduleLines(
            nowLine = now?.let { formatNowLine(it) },
            nextLine = next?.let { formatNextLine(it) }
        )
    }

    fun moveFocus(delta: Int) {
        val count = uiState.value.focusableItems.size
        if (count == 0) return
        val next = (focusedIndexState.value + delta).coerceIn(0, count - 1)
        focusedIndexState.value = next
    }

    fun setFocusedIndex(index: Int) {
        val count = uiState.value.focusableItems.size
        if (count == 0) return
        focusedIndexState.value = index.coerceIn(0, count - 1)
    }

    fun focusChannel(channelId: String) {
        val items = uiState.value.focusableItems
        val idx = items.indexOfFirst { item ->
            (item is RowItem.Favorite && item.channel.id == channelId) ||
                (item is RowItem.Normal && item.channel.id == channelId)
        }
        if (idx >= 0) {
            focusedIndexState.value = idx
        }
    }

    companion object {
        private const val SCHEDULE_DEBOUNCE_MS = 350L
    }
}
