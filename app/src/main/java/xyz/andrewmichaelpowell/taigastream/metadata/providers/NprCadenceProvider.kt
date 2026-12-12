//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.metadata.providers

import okhttp3.HttpUrl
import org.json.JSONObject
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataProvider
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataResult
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataTextUtils
import xyz.andrewmichaelpowell.taigastream.metadata.NetworkClient

class NprCadenceProvider : MetadataProvider {
    override val pollInterval: Long = 15

    override fun matches(streamUrl: HttpUrl): Boolean {
        val s = streamUrl.toString().lowercase()
        return SORTED_KEYS.any { s.contains(it) }
    }

    private fun channelId(streamUrl: HttpUrl): String? {
        val s = streamUrl.toString().lowercase()
        val key = SORTED_KEYS.firstOrNull { s.contains(it) } ?: return null
        return STREAM_TO_CHANNEL[key]
    }

    override fun poll(streamUrl: HttpUrl, onResult: (MetadataResult) -> Unit) {
        val channelId = channelId(streamUrl) ?: return
        val apiUrl = "https://cadence.nprstations.org/api/cadence/widget/$channelId"

        NetworkClient.fetchBody(NetworkClient.get(apiUrl)) { body ->
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@fetchBody
            val song = json.optJSONObject("currentlyPlayingSong") ?: return@fetchBody

            val title = if (song.isNull("title")) "" else song.optString("title").trim()
            if (title.isEmpty() || MetadataTextUtils.isJunkMetadata(title)) return@fetchBody

            val artistArray = song.optJSONArray("artist")
            val artists = if (artistArray != null) {
                (0 until artistArray.length())
                    .mapNotNull { i ->
                        if (artistArray.isNull(i)) null else artistArray.optString(i).trim().ifEmpty { null }
                    }
            } else {
                emptyList()
            }
            val composer = if (song.isNull("composer")) "" else song.optString("composer").trim()
            val artist = if (artists.isNotEmpty()) artists.joinToString(", ") else composer

            val artworkUrl = if (song.isNull("artworkUrl")) {
                null
            } else {
                song.optString("artworkUrl").trim().ifEmpty { null }
            }

            onResult(MetadataResult(artist, title, artworkUrl))
        }
    }

    companion object {
        private val STREAM_TO_CHANNEL: Map<String, String> = mapOf(
            "streams.kut.org/4428" to "b90e054f-2565-42b1-aff5-c744bc8fc70d",
            "kut.streamguys1.com/kutx" to "b90e054f-2565-42b1-aff5-c744bc8fc70d",
            "wrti-live.streamguys1.com/classical" to "9064fc5b-5e49-461c-ba7a-046a3c4feb39",
            "wrti-live.streamguys1.com/jazz" to "de0b00b0-4f64-4461-a573-86fd4aa6dcc1",
            "cdnstream1.com/3629" to "cdfdb56e-fb92-4c34-adbc-3797f96e98b0",
            "wbgo.streamguys1.com/wbgo" to "cdfdb56e-fb92-4c34-adbc-3797f96e98b0",
            "securenetsystems.net/wmot" to "7a234791-0a81-4493-b0e7-d6a6d594dd3e",
            "streamtheworld.com/api/livestream-redirect/wmot" to
                "7a234791-0a81-4493-b0e7-d6a6d594dd3e",
            "streamtheworld.com/wmot" to "7a234791-0a81-4493-b0e7-d6a6d594dd3e",
            "wgbh-live.streamguys1.com/classical" to "3adfc9d0-293b-4f41-80b5-a6e9a1c71385",
            "wgbh.org/classical" to "3adfc9d0-293b-4f41-80b5-a6e9a1c71385",
            "cdnstream1.com/2557" to "d969d497-6e65-4dba-9da9-637bb8006c44",
            "wyep.org/stream" to "d969d497-6e65-4dba-9da9-637bb8006c44",
            "knkx-live-a.edge.audiocdn.com/6285" to "bb30d893-0fce-4f2a-aa51-f73eb2cdd8c7",
            "jazz24aac" to "bb30d893-0fce-4f2a-aa51-f73eb2cdd8c7",
            "knkx-live-a.edge.audiocdn.com/6284" to "0dec512e-f616-4d6e-a217-e81ae3bef37b",
        )

        private val SORTED_KEYS = STREAM_TO_CHANNEL.keys.sortedByDescending { it.length }
    }
}
