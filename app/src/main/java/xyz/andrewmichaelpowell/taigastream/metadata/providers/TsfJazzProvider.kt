//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.metadata.providers

import okhttp3.CacheControl
import okhttp3.HttpUrl
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataProvider
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataResult
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataTextUtils
import xyz.andrewmichaelpowell.taigastream.metadata.NetworkClient

class TsfJazzProvider : MetadataProvider {
    override val pollInterval: Long = 15

    override fun matches(streamUrl: HttpUrl): Boolean =
        streamUrl.host.lowercase().contains("tsfjazz.ice.infomaniak.ch")

    override fun poll(streamUrl: HttpUrl, onResult: (MetadataResult) -> Unit) {
        val request = Request.Builder()
            .url("https://www.tsfjazz.com/player/qect")
            .post(ByteArray(0).toRequestBody(null))
            .cacheControl(CacheControl.Builder().noCache().noStore().build())
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        NetworkClient.fetchBody(request) { body ->
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@fetchBody
            val current = json.optJSONObject("current") ?: return@fetchBody
            val artist = if (current.isNull("artist")) "" else current.optString("artist").trim()
            val title = if (current.isNull("title")) "" else current.optString("title").trim()
            if (title.isEmpty() || MetadataTextUtils.isJunkMetadata(title)) return@fetchBody

            val artworkUrl = if (current.isNull("cover")) {
                null
            } else {
                current.optString("cover").trim().ifEmpty { null }
            }

            onResult(MetadataResult(artist, title, artworkUrl))
        }
    }
}
