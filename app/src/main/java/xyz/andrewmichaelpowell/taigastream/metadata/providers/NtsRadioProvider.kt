//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.metadata.providers

import okhttp3.HttpUrl
import org.json.JSONObject
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataProvider
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataResult
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataTextUtils
import xyz.andrewmichaelpowell.taigastream.metadata.NetworkClient

class NtsRadioProvider : MetadataProvider {
    override val pollInterval: Long = 30

    override fun matches(streamUrl: HttpUrl): Boolean {
        if (!streamUrl.host.lowercase().contains("ntslive.net")) return false
        val path = streamUrl.encodedPath.lowercase()
        return path == "/stream" || path == "/stream2" ||
            path.startsWith("/stream/") || path.startsWith("/stream2/")
    }

    private fun channelNumber(streamUrl: HttpUrl): String =
        if (streamUrl.encodedPath.lowercase().contains("stream2")) "2" else "1"

    override fun poll(streamUrl: HttpUrl, onResult: (MetadataResult) -> Unit) {
        val channel = channelNumber(streamUrl)

        NetworkClient.fetchBody(NetworkClient.get("https://www.nts.live/api/v2/live")) { body ->
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@fetchBody
            val results = json.optJSONArray("results") ?: return@fetchBody
            var now: JSONObject? = null
            for (i in 0 until results.length()) {
                val entry = results.optJSONObject(i) ?: continue
                if (entry.optString("channel_name") == channel) {
                    now = entry.optJSONObject("now")
                    break
                }
            }
            if (now == null) return@fetchBody

            val title = if (now.isNull("broadcast_title")) "" else now.optString("broadcast_title").trim()
            if (title.isEmpty() || MetadataTextUtils.isJunkMetadata(title)) return@fetchBody

            val artist = "NTS $channel"
            val media = now.optJSONObject("embeds")
                ?.optJSONObject("details")
                ?.optJSONObject("media")
            val artworkUrl = if (media != null) {
                listOf("picture_medium_large", "picture_large")
                    .map { if (media.isNull(it)) "" else media.optString(it).trim() }
                    .firstOrNull { it.isNotEmpty() }
            } else {
                null
            }

            onResult(MetadataResult(artist, title, artworkUrl))
        }
    }
}
