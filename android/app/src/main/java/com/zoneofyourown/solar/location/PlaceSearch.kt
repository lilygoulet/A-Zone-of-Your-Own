package com.zoneofyourown.solar.location

import android.os.SystemClock
import com.zoneofyourown.solar.core.Coordinates
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class PlaceMatch(
    val id: String,
    val name: String,
    val region: String,
    val coordinates: Coordinates,
    val zoneId: String? = null,
)

fun interface PlaceSearchClient {
    suspend fun search(query: String): List<PlaceMatch>
}

class PlaceSearchException(message: String) : IOException(message)

/** Explicit searches only. The public Photon service has no availability guarantee. */
class PhotonPlaceSearchClient : PlaceSearchClient {
    private val requests = Mutex()
    private val cache = linkedMapOf<String, List<PlaceMatch>>()
    private var lastRequestAt = 0L

    override suspend fun search(query: String): List<PlaceMatch> = requests.withLock {
        val key = query.trim().lowercase(Locale.ROOT)
        cache[key]?.let { return@withLock it }
        delay((1_000 - (SystemClock.elapsedRealtime() - lastRequestAt)).coerceAtLeast(0))
        currentCoroutineContext().ensureActive()
        lastRequestAt = SystemClock.elapsedRealtime()
        val results = withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val connection = URL("$ENDPOINT?q=$encoded&limit=8&lang=en").openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "AZoneOfYourOwn/0.6.1 (https://tarheels.live/zoneofyourown/)")
                val status = connection.responseCode
                if (status == 429) throw PlaceSearchException("Search is busy. Wait a moment and try again.")
                if (status != 200) throw PlaceSearchException("Place search is unavailable right now. Please try again.")
                val response = connection.inputStream.use { input ->
                    val buffer = ByteArray(512_001)
                    var size = 0
                    while (size < buffer.size) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer, size, buffer.size - size)
                        if (count < 0) break
                        size += count
                    }
                    if (size > 512_000) throw IOException("Search response exceeds the size limit")
                    String(buffer, 0, size, Charsets.UTF_8)
                }
                parsePhotonPlaces(response)
            } finally {
                connection.disconnect()
            }
        }
        cache[key] = results
        if (cache.size > 20) cache.remove(cache.keys.first())
        results
    }

    companion object {
        const val ENDPOINT = "https://photon.komoot.io/api/"
    }
}

internal fun parsePhotonPlaces(json: String): List<PlaceMatch> {
    val root = JSONObject(json)
    require(root.optString("type") == "FeatureCollection") { "Unexpected search response" }
    val features = root.getJSONArray("features")
    return (0 until features.length()).mapNotNull { index ->
        // One incomplete map record must not hide the other usable matches.
        runCatching {
            val feature = features.getJSONObject(index)
            val geometry = feature.getJSONObject("geometry")
            if (geometry.optString("type") != "Point") return@runCatching null
            val point = geometry.getJSONArray("coordinates")
            val longitude = point.getDouble(0)
            val latitude = point.getDouble(1)
            if (!Coordinates.isValid(latitude, longitude)) return@runCatching null
            val properties = feature.getJSONObject("properties")
            fun field(key: String) = properties.optString(key).trim().takeUnless { it == "null" }.orEmpty()
            val street = listOf(field("housenumber"), field("street")).filter { it.isNotBlank() }.joinToString(" ")
            val name = listOf(field("name"), street, field("city"), field("district"), field("state"), field("country"))
                .firstOrNull { it.isNotBlank() } ?: return@runCatching null
            val region = listOf(street, field("district"), field("city"), field("county"), field("state"), field("country"))
                .filter { it.isNotBlank() && !it.equals(name, ignoreCase = true) }.distinct().joinToString(", ")
            val osmType = field("osm_type")
            val osmId = field("osm_id")
            val id = if (osmType.isNotEmpty() && osmId.isNotEmpty()) "osm:$osmType:$osmId" else "point:$latitude:$longitude:$name"
            PlaceMatch(id, name, region, Coordinates(latitude, longitude))
        }.getOrNull()
    }.distinctBy { it.id }.take(8)
}
