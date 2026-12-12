//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.metadata.providers

import okhttp3.HttpUrl
import org.json.JSONObject
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataProvider
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataResult
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataTextUtils
import xyz.andrewmichaelpowell.taigastream.metadata.NetworkClient

class RadioNovaProvider : MetadataProvider {
    override val pollInterval: Long = 15

    override fun matches(streamUrl: HttpUrl): Boolean {
        val s = streamUrl.toString().lowercase()
        return STREAM_TO_SLUG.keys.any { s.contains(it) }
    }

    private fun slug(streamUrl: HttpUrl): String? {
        val s = streamUrl.toString().lowercase()
        return STREAM_TO_SLUG.entries.firstOrNull { s.contains(it.key) }?.value
    }

    override fun poll(streamUrl: HttpUrl, onResult: (MetadataResult) -> Unit) {
        val slug = slug(streamUrl) ?: return

        NetworkClient.fetchBody(NetworkClient.get("https://www.nova.fr/api/tracks")) { body ->
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@fetchBody
            val station = json.optJSONObject(slug) ?: return@fetchBody
            val artist = if (station.isNull("artist")) "" else station.optString("artist").trim()
            val title = if (station.isNull("title")) "" else station.optString("title").trim()
            if (title.isEmpty() || MetadataTextUtils.isJunkMetadata(title)) return@fetchBody

            val artworkUrl = if (station.isNull("cover_url")) {
                null
            } else {
                station.optString("cover_url").trim().ifEmpty { null }
            }

            onResult(MetadataResult(artist, title, artworkUrl))
        }
    }

    companion object {
        private val STREAM_TO_SLUG: Map<String, String> = mapOf(
            "novazz.ice.infomaniak.ch" to "nova",
            "nova-vnt.ice.infomaniak.ch" to "nova-classics",
            "nova-nouvo.ice.infomaniak.ch" to "nouvo-nova",
            "nova-dance.ice.infomaniak.ch" to "nova-danse",
            "nova-reggae.ice.infomaniak.ch" to "nova-reggae",
            "nova-soul.ice.infomaniak.ch" to "nova-soul",
            "nova-odn.ice.infomaniak.ch" to "nova-hip-hop",
            "nova-ln.ice.infomaniak.ch" to "nova-lanuit",
            "novasanta.ice.infomaniak.ch" to "nova-santa",
            "nova-world.nova-infra.fr" to "nova-world",
        )
    }
}
