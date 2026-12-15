package com.mistwx.mistlive.data

import com.mistwx.mistlive.domain.Program
import com.mistwx.mistlive.domain.parseIsoUtcSeconds
import java.util.concurrent.ConcurrentHashMap

class ScheduleRepository(
    private val api: MistApi,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
    private val cacheTtlMs: Long = TEN_MINUTES_MS
) {
    private data class CacheEntry(
        val programs: List<Program>,
        val fetchedAtMs: Long
    )

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    fun getCachedSchedule(channelId: String): List<Program>? {
        val cached = cache[channelId] ?: return null
        return if (nowMs() - cached.fetchedAtMs < cacheTtlMs) cached.programs else null
    }

    suspend fun getSchedule(channelId: String, forceRefresh: Boolean = false): List<Program> {
        val currentMs = nowMs()
        if (!forceRefresh) {
            val cached = cache[channelId]
            if (cached != null && currentMs - cached.fetchedAtMs < cacheTtlMs) {
                return cached.programs
            }
        }

        val programs = try {
            api.fetchSchedule(channelId)
                .mapNotNull { dto ->
                    val startSec = parseIsoUtcSeconds(dto.start) ?: return@mapNotNull null
                    val endSec = parseIsoUtcSeconds(dto.end) ?: return@mapNotNull null
                    Program(
                        title = dto.title,
                        subtitle = dto.subtitle.orEmpty(),
                        startSec = startSec,
                        endSec = endSec,
                        durationSec = dto.duration,
                        rating = dto.rating,
                        description = dto.description
                    )
                }
                .sortedBy { it.startSec }
        } catch (_: Throwable) {
            emptyList()
        }

        cache[channelId] = CacheEntry(programs = programs, fetchedAtMs = currentMs)
        return programs
    }

    companion object {
        const val TEN_MINUTES_MS = 10 * 60 * 1000L
    }
}
