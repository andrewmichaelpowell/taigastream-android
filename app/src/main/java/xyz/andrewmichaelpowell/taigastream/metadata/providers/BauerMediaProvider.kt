//  Taiga Stream (Android)
//  github.com/andrewmichaelpowell

package xyz.andrewmichaelpowell.taigastream.metadata.providers

import okhttp3.HttpUrl
import org.json.JSONObject
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataProvider
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataResult
import xyz.andrewmichaelpowell.taigastream.metadata.MetadataTextUtils
import xyz.andrewmichaelpowell.taigastream.metadata.NetworkClient

class BauerMediaProvider : MetadataProvider {
    override val pollInterval: Long = 15

    override fun matches(streamUrl: HttpUrl): Boolean {
        val host = streamUrl.host.lowercase()
        val isBauerHost = host.contains("hellorayo.co.uk") ||
            host.contains("planetradio.co.uk") ||
            (host.contains("sharp-stream.com") && host.contains("bauer"))
        if (!isBauerHost) return false
        return stationCode(streamUrl) != null
    }

    private fun stationCode(streamUrl: HttpUrl): String? {
        for (i in 0 until streamUrl.querySize) {
            if (streamUrl.queryParameterName(i).equals("stationcode", ignoreCase = true)) {
                val value = streamUrl.queryParameterValue(i)?.trim().orEmpty()
                if (value.isNotEmpty()) return value.lowercase()
            }
        }

        val path = streamUrl.encodedPath.lowercase()
        val key = SORTED_KEYS.firstOrNull { path.contains(it) } ?: return null
        return MOUNT_TO_CODE[key]
    }

    override fun poll(streamUrl: HttpUrl, onResult: (MetadataResult) -> Unit) {
        val code = stationCode(streamUrl) ?: return
        val apiUrl = "https://listenapi.planetradio.co.uk/api9.2/nowplaying/$code"

        NetworkClient.fetchBody(NetworkClient.get(apiUrl)) { body ->
            val json = runCatching { JSONObject(body) }.getOrNull() ?: return@fetchBody
            if (json.optString("EventType") != "S") return@fetchBody

            val artist = if (json.isNull("ArtistName")) "" else json.optString("ArtistName").trim()
            val title = if (json.isNull("TrackTitle")) "" else json.optString("TrackTitle").trim()
            if (title.isEmpty() || MetadataTextUtils.isJunkMetadata(title)) return@fetchBody

            val artworkUrl = if (json.isNull("EventImageUrl")) {
                null
            } else {
                json.optString("EventImageUrl").trim().ifEmpty { null }
            }

            onResult(MetadataResult(artist, title, artworkUrl))
        }
    }

    companion object {
        private val MOUNT_TO_CODE: Map<String, String> = mapOf(
            "absoluteclassicrock" to "abc",
            "absolutecountry" to "abk",
            "absoluteradio" to "abr",
            "absolute70s" to "ab7",
            "absolute80s" to "ab8",
            "absolute90s" to "ab9",
            "absolute00s" to "ab0",
            "absolute10s" to "ab1",
            "magicatthemusicals" to "mmu",
            "magicmusicals" to "mmu",
            "magicchristmas" to "mca",
            "magicchilled" to "hch",
            "magicmellow" to "mel",
            "magicnational" to "mag",
            "magicradio" to "mag",
            "magicsoul" to "mso",
            "kisstoryrb" to "ktb",
            "kissnational" to "ki1",
            "kissfresh" to "ki3",
            "kissdance" to "ki5",
            "kisstory" to "ki2",
            "hitsradiopride" to "hi4",
            "hitsradio90s" to "h90",
            "hitsradio00s" to "h00",
            "planetrock" to "pln",
            "downtowncountry" to "dco",
            "downtown" to "dra",
            "northsound1" to "no1",
            "kerrang" to "ker",
            "clyde1" to "cl1",
            "coolfm" to "coo",
            "forth1" to "fo1",
            "ghr60s" to "g6s",
            "ghr70s" to "70s",
            "ghr80s" to "80s",
            "mfrfm" to "mf1",
            "scala" to "mrs",
            "tayfm" to "ta1",
            "heat" to "htr",
            "jazz" to "jaz",
            "net2" to "gh0",
            "net1" to "hit",
        )

        private val SORTED_KEYS = MOUNT_TO_CODE.keys.sortedByDescending { it.length }
    }
}
