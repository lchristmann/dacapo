package com.lchristmann.dacapo.domain

import java.net.URI
import java.net.URISyntaxException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class LinkKind {
    @SerialName("sheet")
    SHEET,

    @SerialName("tabs")
    TABS,

    @SerialName("lyrics")
    LYRICS,

    @SerialName("video")
    VIDEO,

    @SerialName("other")
    OTHER

    ;

    companion object {
        private val hosts = mapOf(
            SHEET to listOf("musescore.com", "imslp.org", "sheetmusicplus.com", "musicnotes.com", "flat.io"),
            TABS to listOf("ultimate-guitar.com", "songsterr.com", "chordify.net", "guitaretab.com"),
            LYRICS to listOf("songtexte.com", "genius.com", "azlyrics.com", "musixmatch.com", "lyrics.com"),
            VIDEO to listOf("youtube.com", "youtu.be", "vimeo.com", "tiktok.com")
        )

        /** Nobody should have to say that a YouTube link is a video. */
        fun guess(url: String): LinkKind {
            val host = hostOf(url)
            return hosts.entries
                .firstOrNull { (_, known) -> known.any { host == it || host.endsWith(".$it") } }
                ?.key ?: OTHER
        }
    }
}

/** `https://www.youtube.com/watch?v=x` becomes `youtube.com`; text that is no URL is returned as it is. */
fun hostOf(url: String): String = try {
    URI(url.trim()).host?.removePrefix("www.")?.lowercase() ?: url.trim()
} catch (_: URISyntaxException) {
    url.trim().substringAfter("://").substringBefore('/').removePrefix("www.").lowercase()
}

/** Adds the scheme people leave out when typing. Only http(s) survives, so a link can never open anything else. */
fun normalizeUrl(input: String): String? {
    val text = input.trim()
    return when {
        text.isEmpty() || text.any(Char::isWhitespace) -> null
        text.startsWith("http://", ignoreCase = true) || text.startsWith("https://", ignoreCase = true) -> text
        "://" in text || '.' !in text -> null
        else -> "https://$text"
    }
}

/** What another app handed over through Android's share sheet. */
data class SharedLink(val url: String, val title: String) {
    companion object {
        private val urlPattern = Regex("""https?://\S+""")

        fun parse(text: String?, subject: String?): SharedLink? {
            val url = urlPattern.find(text.orEmpty())?.value ?: return null
            val rest = text.orEmpty().replace(url, "").trim()
            return SharedLink(url, subject?.trim().orEmpty().ifEmpty { rest.lineSequence().first().trim() })
        }
    }
}
