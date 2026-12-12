//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.metadata.providers

import okhttp3.HttpUrl
import org.json.JSONObject
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataProvider
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataResult
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataTextUtils
import xyz.andrewmichaelpowell.taigastream.metadata.NetworkClient

class KexpProvider : MetadataProvider {
    override val pollInterval: Long = 15

    override fun matches(streamUrl: HttpUrl): Boolean =
        streamUrl.host.lowercase().contains("kexp")

    override fun poll(streamUrl: HttpUrl, onResult: (MetadataResult) -> Unit) {
        NetworkClient.fetchBody(
            NetworkClient.get("https://api.kexp.org/v2/plays/?limit=5")
        ) { body ->
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@fetchBody
            val results = json.optJSONArray("results") ?: return@fetchBody
            var play: JSONObject? = null
            for (i in 0 until results.length()) {
                val entry = results.optJSONObject(i) ?: continue
                if (entry.optString("play_type") == "trackplay") {
                    play = entry
                    break
                }
            }
            if (play == null) return@fetchBody

            val artist = if (play.isNull("artist")) "" else play.optString("artist").trim()
            val title = if (play.isNull("song")) "" else play.optString("song").trim()
            if (title.isEmpty() || MetadataTextUtils.isJunkMetadata(title)) return@fetchBody

            val artworkUrl = listOf("image_uri", "thumbnail_uri")
                .map { if (play.isNull(it)) "" else play.optString(it).trim() }
                .firstOrNull { it.isNotEmpty() }

            onResult(MetadataResult(artist, title, artworkUrl))
        }
    }
}
