//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.metadata.providers

import okhttp3.HttpUrl
import org.json.JSONObject
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataProvider
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataResult
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataTextUtils
import xyz.andrewmichaelpowell.taigastream.metadata.NetworkClient

class KcrwProvider : MetadataProvider {
    override val pollInterval: Long = 15

    override fun matches(streamUrl: HttpUrl): Boolean {
        if (!streamUrl.host.lowercase().contains("kcrw")) return false
        return !streamUrl.toString().lowercase().contains("news24")
    }

    private fun apiUrl(streamUrl: HttpUrl): String {
        val s = streamUrl.toString().lowercase()
        return if (s.contains("e24") || s.contains("eclectic")) {
            "https://tracklist-api.kcrw.com/Music"
        } else {
            "https://tracklist-api.kcrw.com/Simulcast"
        }
    }

    override fun poll(streamUrl: HttpUrl, onResult: (MetadataResult) -> Unit) {
        NetworkClient.fetchBody(NetworkClient.get(apiUrl(streamUrl))) { body ->
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@fetchBody
            val artist = if (json.isNull("artist")) "" else json.optString("artist").trim()
            val title = if (json.isNull("title")) "" else json.optString("title").trim()
            if (title.isEmpty() || MetadataTextUtils.isJunkMetadata(title)) return@fetchBody

            val artworkUrl = listOf("albumImageLarge", "albumImage")
                .map { if (json.isNull(it)) "" else json.optString(it).trim() }
                .firstOrNull { it.isNotEmpty() }

            onResult(MetadataResult(artist, title, artworkUrl))
        }
    }
}
