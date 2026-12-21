package com.mistwx.mistlive.ui.player

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mistwx.mistlive.data.FavoritesStore
import com.mistwx.mistlive.data.OkHttpMistApi
import com.mistwx.mistlive.data.ScheduleRepository
import com.mistwx.mistlive.domain.Program
import com.mistwx.mistlive.domain.formatNextLine
import com.mistwx.mistlive.domain.formatNowLine
import com.mistwx.mistlive.domain.formatTime
import com.mistwx.mistlive.domain.nowNext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

@Immutable
data class StreamInfoSnapshot(
    val channelId: String = "",
    val stateText: String = "idle",
    val resolutionText: String = "-",
    val frameRateText: String = "-",
    val bitrateText: String = "-",
    val bandwidthText: String = "-",
    val memoryText: String = "normal",
    val uptimeText: String = "0s",
    val deviceText: String = "",
    val appText: String = ""
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    private val scheduleRepository = ScheduleRepository(OkHttpMistApi())
    private val favoritesStore = FavoritesStore(application)

    private val _osdState = MutableStateFlow(
        PlayerOsdState(
            visible = true,
            clockText = formatTime(System.currentTimeMillis() / 1000L)
        )
    )
    val osdState: StateFlow<PlayerOsdState> = _osdState.asStateFlow()

    private val _streamInfo = MutableStateFlow(StreamInfoSnapshot())
    val streamInfo: StateFlow<StreamInfoSnapshot> = _streamInfo.asStateFlow()

    private val _sleepExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sleepExpired: SharedFlow<Unit> = _sleepExpired.asSharedFlow()

    private var activeChannelId: String = ""
    private var playbackStartedAtMs: Long = 0L
    private var idleJob: Job? = null
    private var clockJob: Job? = null
    private var scheduleJob: Job? = null
    private var favoritesJob: Job? = null
    private var sleepJob: Job? = null
    private var cachedPrograms: List<Program> = emptyList()

    private val appVersionName: String by lazy {
        runCatching {
            val pkgInfo = application.packageManager.getPackageInfo(application.packageName, 0)
            pkgInfo.versionName ?: "1.0.0"
        }.getOrElse { "1.0.0" }
    }

    private val deviceLine: String = "Device: ${Build.MODEL}   OS ${Build.VERSION.RELEASE}"
    private val appLine: String by lazy { "App: v$appVersionName" }

    fun startSession(channelId: String, showOverlayInitially: Boolean = true) {
        activeChannelId = channelId
        playbackStartedAtMs = System.currentTimeMillis()
        cachedPrograms = emptyList()

        _osdState.update {
            it.copy(
                visible = showOverlayInitially,
                focusedControl = null,
                settingsOpen = false,
                settingsRow = 0,
                sleepMinutes = 0,
                sleepRemainingSec = 0,
                sleepBannerVisible = false,
                captionStatus = "",
                clockText = formatTime(System.currentTimeMillis() / 1000L),
                nowLine = null,
                nextLine = null
            )
        }
        _streamInfo.value = StreamInfoSnapshot(
            channelId = "Channel: $channelId",
            deviceText = deviceLine,
            appText = appLine
        )

        if (showOverlayInitially) {
            restartIdleTimer()
        }
        startClockTick()
        startScheduleLoop(channelId)
        observeFavorites(channelId)
    }

    fun onKey(key: OsdKey): OsdAction {
        val (nextState, action) = reduceOsdKey(_osdState.value, key)
        _osdState.value = nextState

        when (action) {
            is OsdAction.ToggleFavorite -> {
                val id = activeChannelId
                if (id.isNotEmpty()) {
                    viewModelScope.launch { favoritesStore.toggleFavorite(id) }
                }
            }
            is OsdAction.StepSleepTimer -> stepSleepTimer(action.delta)
            is OsdAction.CancelSleepTimer -> cancelSleepTimer()
            is OsdAction.ToggleStreamInfo -> {
                _osdState.update { it.copy(streamInfoOn = !it.streamInfoOn) }
            }
            else -> Unit
        }

        val current = _osdState.value
        if (current.visible && !current.settingsOpen) {
            restartIdleTimer()
        } else if (current.settingsOpen) {
            idleJob?.cancel()
        }
        return action
    }

    fun setCaptionStatus(status: String) {
        _osdState.update { it.copy(captionStatus = status) }
    }

    fun wakeOrRestartOsd() {
        val current = _osdState.value
        if (current.sleepBannerVisible) {
            cancelSleepTimer()
            return
        }
        _osdState.update { it.copy(visible = true) }
        if (!_osdState.value.settingsOpen) {
            restartIdleTimer()
        }
    }

    fun toggleSettingsFromTouch() {
        _osdState.update {
            val open = !it.settingsOpen
            it.copy(
                visible = true,
                focusedControl = if (open) OsdControl.COG else it.focusedControl,
                settingsOpen = open,
                settingsRow = 0
            )
        }
        if (_osdState.value.settingsOpen) {
            idleJob?.cancel()
        } else {
            restartIdleTimer()
        }
    }

    fun activateSettingsRow(row: Int) {
        val clamped = row.coerceIn(0, 2)
        _osdState.update { it.copy(settingsRow = clamped, visible = true, settingsOpen = true) }
        when (clamped) {
            0 -> {
                val id = activeChannelId
                if (id.isNotEmpty()) {
                    viewModelScope.launch { favoritesStore.toggleFavorite(id) }
                }
            }
            1 -> stepSleepTimer(1)
            2 -> _osdState.update { it.copy(streamInfoOn = !it.streamInfoOn) }
        }
    }

    fun dismissSleepBanner() {
        cancelSleepTimer()
    }

    fun updatePlayerStats(
        playbackStateLabel: String,
        bufferedPercent: Int?,
        videoWidth: Int,
        videoHeight: Int,
        videoFrameRate: Float,
        videoBitrateBps: Int,
        bandwidthBps: Long
    ) {
        val stateLine = if (bufferedPercent != null) {
            "State: $playbackStateLabel (buffering $bufferedPercent%)"
        } else {
            "State: $playbackStateLabel"
        }
        val resLine = if (videoWidth > 0 && videoHeight > 0) {
            "Resolution: ${videoWidth}x$videoHeight"
        } else {
            "Resolution: -"
        }
        val fpsLine = "Frame rate: ${formatFrameRate(videoFrameRate)}"
        val bitrateLine = "Bitrate: ${formatBitrate(videoBitrateBps.toLong())}"
        val bandwidthLine = "Measured bandwidth: ${formatBitrate(bandwidthBps)}"
        val memoryLine = "Memory: ${readMemoryStatus()}"
        val uptimeSec = ((System.currentTimeMillis() - playbackStartedAtMs) / 1000L).coerceAtLeast(0L)
        val uptimeLine = "Uptime: ${formatUptime(uptimeSec)}"

        _streamInfo.value = StreamInfoSnapshot(
            channelId = "Channel: $activeChannelId",
            stateText = stateLine,
            resolutionText = resLine,
            frameRateText = fpsLine,
            bitrateText = bitrateLine,
            bandwidthText = bandwidthLine,
            memoryText = memoryLine,
            uptimeText = uptimeLine,
            deviceText = deviceLine,
            appText = appLine
        )
    }

    fun onOsdFadeFinished() {
        if (!_osdState.value.visible) {
            _osdState.update {
                it.copy(focusedControl = null, captionStatus = "")
            }
        }
    }

    fun stopSession() {
        idleJob?.cancel()
        clockJob?.cancel()
        scheduleJob?.cancel()
        favoritesJob?.cancel()
        sleepJob?.cancel()
    }

    private fun observeFavorites(channelId: String) {
        favoritesJob?.cancel()
        favoritesJob = viewModelScope.launch {
            favoritesStore.favoriteIds.collectLatest { ids ->
                _osdState.update { it.copy(isFavorite = channelId in ids) }
            }
        }
    }

    private fun stepSleepTimer(delta: Int) {
        val currentMin = _osdState.value.sleepMinutes
        val currentIdx = SLEEP_TIMER_VALUES_MIN.indexOf(currentMin).let { if (it < 0) 0 else it }
        val size = SLEEP_TIMER_VALUES_MIN.size
        val nextIdx = (currentIdx + delta % size + size) % size
        val nextMin = SLEEP_TIMER_VALUES_MIN[nextIdx]

        sleepJob?.cancel()
        if (nextMin == 0) {
            _osdState.update {
                it.copy(sleepMinutes = 0, sleepRemainingSec = 0, sleepBannerVisible = false)
            }
            return
        }

        val totalSec = nextMin * 60
        _osdState.update {
            it.copy(sleepMinutes = nextMin, sleepRemainingSec = totalSec, sleepBannerVisible = false)
        }
        sleepJob = viewModelScope.launch {
            var remaining = totalSec
            while (remaining > 0 && isActive) {
                delay(1_000L)
                remaining--
                _osdState.update {
                    it.copy(
                        sleepRemainingSec = remaining,
                        sleepBannerVisible = remaining in 1..30
                    )
                }
            }
            if (remaining <= 0 && isActive) {
                _sleepExpired.tryEmit(Unit)
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepJob?.cancel()
        _osdState.update {
            it.copy(sleepMinutes = 0, sleepRemainingSec = 0, sleepBannerVisible = false)
        }
    }

    private fun restartIdleTimer() {
        idleJob?.cancel()
        idleJob = viewModelScope.launch {
            delay(OSD_IDLE_MS)
            if (!_osdState.value.settingsOpen) {
                _osdState.update { it.copy(visible = false) }
            }
        }
    }

    private fun startClockTick() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            var tickCount = 0
            while (isActive) {
                val nowSec = System.currentTimeMillis() / 1000L
                val clock = formatTime(nowSec)
                if (tickCount % 30 == 0) {
                    val (now, next) = nowNext(cachedPrograms, nowSec)
                    _osdState.update {
                        it.copy(
                            clockText = clock,
                            nowLine = now?.let { p -> formatNowLine(p) },
                            nextLine = next?.let { p -> formatNextLine(p) }
                        )
                    }
                } else {
                    _osdState.update { it.copy(clockText = clock) }
                }
                tickCount++
                delay(1_000L)
            }
        }
    }

    private fun startScheduleLoop(channelId: String) {
        scheduleJob?.cancel()
        scheduleJob = viewModelScope.launch {
            while (isActive) {
                cachedPrograms = scheduleRepository.getSchedule(channelId, forceRefresh = true)
                val nowSec = System.currentTimeMillis() / 1000L
                val (now, next) = nowNext(cachedPrograms, nowSec)
                _osdState.update {
                    it.copy(
                        nowLine = now?.let { p -> formatNowLine(p) },
                        nextLine = next?.let { p -> formatNextLine(p) }
                    )
                }
                delay(SCHEDULE_REFETCH_MS)
            }
        }
    }

    private fun readMemoryStatus(): String {
        val am = getApplication<Application>().getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return "normal"
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return if (info.lowMemory) "low" else "normal"
    }

    private fun formatFrameRate(fps: Float): String {
        if (fps <= 0f) return "-"
        val rounded = fps.toInt()
        return if (kotlin.math.abs(fps - rounded) < 0.05f) {
            "$rounded fps"
        } else {
            String.format(Locale.US, "%.2f fps", fps)
        }
    }

    private fun formatBitrate(bps: Long): String {
        if (bps <= 0L) return "-"
        val kbps = bps / 1000.0
        return if (kbps >= 1000.0) {
            String.format(Locale.US, "%.1f Mbps", kbps / 1000.0)
        } else {
            String.format(Locale.US, "%d kbps", kbps.toInt())
        }
    }

    private fun formatUptime(totalSec: Long): String {
        val hours = totalSec / 3600
        val minutes = (totalSec % 3600) / 60
        val seconds = totalSec % 60
        return String.format(Locale.US, "%dh %02dm %02ds", hours, minutes, seconds)
    }

    companion object {
        const val OSD_IDLE_MS = 4_000L
        private const val SCHEDULE_REFETCH_MS = 30 * 60 * 1_000L
    }
}
