package com.zoneofyourown.solar.location

import com.zoneofyourown.solar.core.Coordinates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.ZoneId

fun interface PlaceTimeZoneClient {
    suspend fun resolve(coordinates: Coordinates): String
}

/** Resolve only the selected search result; do not send device fixes or all saved places. */
class TimeApiPlaceTimeZoneClient : PlaceTimeZoneClient {
    private val requests = Mutex()
    private val cache = linkedMapOf<Coordinates, String>()

    override suspend fun resolve(coordinates: Coordinates): String = requests.withLock {
        cache[coordinates]?.let { return@withLock it }
        val zone = withContext(Dispatchers.IO) {
            val connection = URL("$ENDPOINT?latitude=${coordinates.latitude}&longitude=${coordinates.longitude}")
                .openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "AZoneOfYourOwn/0.6.1 (https://tarheels.live/zoneofyourown/)")
                if (connection.responseCode != 200) throw IOException("Time zone lookup unavailable")
                val response = connection.inputStream.use { input ->
                    val buffer = ByteArray(32_001)
                    var size = 0
                    while (size < buffer.size) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer, size, buffer.size - size)
                        if (count < 0) break
                        size += count
                    }
                    if (size > 32_000) throw IOException("Time zone response exceeds the size limit")
                    String(buffer, 0, size, Charsets.UTF_8)
                }
                parsePlaceTimeZone(response)
            } finally {
                connection.disconnect()
            }
        }
        currentCoroutineContext().ensureActive()
        cache[coordinates] = zone
        if (cache.size > 40) cache.remove(cache.keys.first())
        zone
    }

    companion object {
        const val ENDPOINT = "https://timeapi.io/api/v1/timezone/coordinate"
    }
}

internal fun parsePlaceTimeZone(json: String): String {
    val name = JSONObject(json).optString("timezone").trim()
    // Keep the named zone, not today's UTC offset: previews may cross DST changes.
    if (name !in ZoneId.getAvailableZoneIds()) throw IOException("Unknown time zone")
    return ZoneId.of(name).id
}
