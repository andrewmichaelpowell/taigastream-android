//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.metadata.providers

import okhttp3.HttpUrl
import org.json.JSONObject
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataProvider
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataResult
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataTextUtils
import xyz.andrewmichaelpowell.taigastream.metadata.NetworkClient

class RadioParadiseProvider : MetadataProvider {
    override val pollInterval: Long = 15

    override fun matches(streamUrl: HttpUrl): Boolean =
        streamUrl.host.lowercase().contains("radioparadise.com")

    private fun channelId(streamUrl: HttpUrl): String {
        val segments = streamUrl.pathSegments
        val chanIndex = segments.indexOf("chan")
        if (chanIndex >= 0 && chanIndex + 1 < segments.size && segments[chanIndex + 1].toIntOrNull() != null) {
            return segments[chanIndex + 1]
        }

        val path = streamUrl.encodedPath.lowercase()
        val match = SLUG_TO_CHANNEL.firstOrNull { path.contains(it.first) }
        return match?.second ?: "0"
    }

    override fun poll(streamUrl: HttpUrl, onResult: (MetadataResult) -> Unit) {
        val channel = channelId(streamUrl)
        val apiUrl = "https://api.radioparadise.com/api/now_playing?chan=$channel"

        NetworkClient.fetchBody(NetworkClient.get(apiUrl)) { body ->
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@fetchBody
            val artist = if (json.isNull("artist")) "" else json.optString("artist").trim()
            val title = if (json.isNull("title")) "" else json.optString("title").trim()
            if (title.isEmpty() || MetadataTextUtils.isJunkMetadata(title)) return@fetchBody

            val cover = if (json.isNull("cover")) "" else json.optString("cover").trim()
            val artworkUrl = if (cover.isNotEmpty() && !cover.endsWith("/0.jpg")) cover else null

            onResult(MetadataResult(artist, title, artworkUrl))
        }
    }

    companion object {
        private val SLUG_TO_CHANNEL: List<Pair<String, String>> = listOf(
            "world-etc" to "3",
            "parasoul" to "13",
            "serenity" to "42",
            "mellow" to "1",
            "global" to "3",
            "beyond" to "5",
            "velvet" to "9",
            "rock" to "2",
            "kfat" to "945",
        )
    }
}
