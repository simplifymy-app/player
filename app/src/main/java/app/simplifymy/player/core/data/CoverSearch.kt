package app.simplifymy.player.core.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class CoverHit(val title: String, val artist: String, val url: String, val thumbnail: ByteArray?)

class CoverSearch {

    suspend fun search(query: String): List<CoverHit> = withContext(Dispatchers.IO) {
        val term = URLEncoder.encode(query.trim(), "UTF-8")
        val body = get("$ENDPOINT?term=$term&media=music&entity=album&limit=$LIMIT").decodeToString()
        val hits = Json.parseToJsonElement(body).jsonObject["results"]?.jsonArray.orEmpty().mapNotNull { element ->
            val result = element.jsonObject
            val art = result["artworkUrl100"]?.jsonPrimitive?.content ?: return@mapNotNull null
            Triple(
                result["collectionName"]?.jsonPrimitive?.content.orEmpty(),
                result["artistName"]?.jsonPrimitive?.content.orEmpty(),
                art,
            )
        }
        coroutineScope {
            hits.map { (title, artist, art) ->
                async {
                    CoverHit(title, artist, art.replace("100x100bb", FULL_SIZE), runCatching { get(art) }.getOrNull())
                }
            }.awaitAll()
        }
    }

    suspend fun download(url: String): ByteArray = withContext(Dispatchers.IO) { get(url) }

    private fun get(url: String): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        return try {
            connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val ENDPOINT = "https://itunes.apple.com/search"
        const val LIMIT = 18
        const val FULL_SIZE = "1200x1200bb"
        const val TIMEOUT_MS = 10_000
    }
}
