package com.mistwx.mistlive.data

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface MistApi {
    suspend fun fetchChannels(): List<ChannelDto>
    suspend fun fetchDescriptions(): List<PublicChannelDescriptionDto>
    suspend fun fetchSchedule(channelId: String): List<ScheduleProgramDto>
    suspend fun checkPrivateChannelExists(channelId: String): Boolean
}

class OkHttpMistApi(
    private val client: OkHttpClient = OkHttpClient(),
    private val json: Json = DefaultJson
) : MistApi {

    override suspend fun fetchChannels(): List<ChannelDto> {
        val body = getText(MistHosts.CHANNELS_URL)
        return json.decodeFromString(body)
    }

    override suspend fun fetchDescriptions(): List<PublicChannelDescriptionDto> {
        val body = getText(MistHosts.PUBLIC_CHANNELS_URL)
        return json.decodeFromString(body)
    }

    override suspend fun fetchSchedule(channelId: String): List<ScheduleProgramDto> {
        val body = getText(MistHosts.scheduleUrl(channelId))
        return json.decodeFromString(body)
    }

    override suspend fun checkPrivateChannelExists(channelId: String): Boolean {
        val request = Request.Builder()
            .url(MistHosts.streamUrl(channelId))
            .get()
            .build()
        return executeCall(request) { response ->
            if (!response.isSuccessful) return@executeCall false
            val prefix = response.body.source().readUtf8LineStrictOrPrefix(64)
            prefix.contains("#EXTM3U")
        }
    }

    private suspend fun getText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .get()
            .build()
        return executeCall(request) { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} for $url")
            }
            response.body.string()
        }
    }

    private suspend fun <T> executeCall(
        request: Request,
        parser: (Response) -> T
    ): T = suspendCancellableCoroutine { cont ->
        val call = client.newCall(request)
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) cont.resumeWithException(e)
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    try {
                        val result = parser(res)
                        if (cont.isActive) cont.resume(result)
                    } catch (t: Throwable) {
                        if (cont.isActive) cont.resumeWithException(t)
                    }
                }
            }
        })
    }

    companion object {
        val DefaultJson = Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
}

private fun okio.BufferedSource.readUtf8LineStrictOrPrefix(maxBytes: Long): String {
    request(maxBytes)
    val count = minOf(buffer.size, maxBytes)
    return buffer.clone().readUtf8(count)
}
