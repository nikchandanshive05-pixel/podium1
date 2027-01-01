package app.podiumpodcasts.podium.utils.rss

import app.podiumpodcasts.podium.api.db.model.PodcastEpisodeModel
import app.podiumpodcasts.podium.api.db.model.PodcastModel
import app.podiumpodcasts.podium.ui.parseItunesDuration
import app.podiumpodcasts.podium.ui.parsePubDate
import app.podiumpodcasts.podium.utils.sha256
import com.prof18.rssparser.model.RssChannel
import com.prof18.rssparser.model.RssItem

enum class PodcastLanguage(
    val code: String,
    val displayName: String,
    val nativeName: String,
    val searchKeyword: String
) {
    ALL("", "All", "All languages", ""),
    HINDI("hi", "Hindi", "हिन्दी", "Hindi"),
    ENGLISH("en", "English", "English", "English"),
    MARATHI("mr", "Marathi", "मराठी", "Marathi"),
    TAMIL("ta", "Tamil", "தமிழ்", "Tamil"),
    TELUGU("te", "Telugu", "తెలుగు", "Telugu"),
    KANNADA("kn", "Kannada", "ಕನ್ನಡ", "Kannada"),
    MALAYALAM("ml", "Malayalam", "മലയാളം", "Malayalam"),
    BENGALI("bn", "Bengali", "বাংলা", "Bengali"),
    GUJARATI("gu", "Gujarati", "ગુજરાતી", "Gujarati"),
    PUNJABI("pa", "Punjabi", "ਪੰਜਾਬੀ", "Punjabi"),
    URDU("ur", "Urdu", "اردو", "Urdu"),
    ODIA("or", "Odia", "ଓଡ଼ିଆ", "Odia"),
    ASSAMESE("as", "Assamese", "অসমীয়া", "Assamese");

    companion object {
        fun fromCode(code: String): PodcastLanguage {
            return entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ALL
        }
    }
}

fun detectLanguageCode(
    rssLanguage: String?,
    title: String,
    description: String
): String {
    val trimmedLang = rssLanguage?.trim()
    if(!trimmedLang.isNullOrBlank()) {
        val prefix = trimmedLang.substringBefore('-').substringBefore('_').lowercase()
        if(prefix.isNotBlank()) return prefix
    }

    val sample = "$title $description"
    for(ch in sample) {
        when(ch.code) {
            in 0x0900..0x097F -> return "hi" // Devanagari
            in 0x0B80..0x0BFF -> return "ta" // Tamil
            in 0x0C00..0x0C7F -> return "te" // Telugu
            in 0x0C80..0x0CFF -> return "kn" // Kannada
            in 0x0D00..0x0D7F -> return "ml" // Malayalam
            in 0x0980..0x09FF -> return "bn" // Bengali
            in 0x0A80..0x0AFF -> return "gu" // Gujarati
            in 0x0A00..0x0A7F -> return "pa" // Gurmukhi (Punjabi)
            in 0x0B00..0x0B7F -> return "or" // Odia
            in 0x0600..0x06FF -> return "ur" // Arabic (Urdu)
        }
    }

    return "unknown"
}

fun RssChannel.toPodcast(
    origin: String,
    fileSize: Long,
    oldPodcast: PodcastModel?
): PodcastModel {
    return PodcastModel(
        origin = origin,
        link = link ?: "",
        title = title ?: "",
        description = description ?: "",
        author = itunesChannelData?.author ?: "",
        imageUrl = image?.url ?: "",
        imageSeedColor = oldPodcast?.imageSeedColor ?: 0,
        languageCode = detectLanguageCode(
            rssLanguage = null,
            title = title ?: "",
            description = description ?: ""
        ),
        fileSize = fileSize,

        overrideTitle = oldPodcast?.overrideTitle ?: "",
        skipBeginning = oldPodcast?.skipBeginning ?: 0,
        skipEnding = oldPodcast?.skipEnding ?: 0
    )
}

fun RssItem.computeEpisodeId(origin: String): String {
    val audioUrl = audio ?: video ?: ""
    val episodeIdentifier = guid?.takeIf { it.isNotBlank() }
        ?: link?.takeIf { it.isNotBlank() }
        ?: audioUrl.takeIf { it.isNotBlank() }
        ?: "${title.orEmpty()}\u0000${pubDate.orEmpty()}\u0000$audioUrl".sha256()

    return "$origin:$episodeIdentifier"
}

fun RssItem.toPodcastEpisode(
    podcast: PodcastModel,
    new: Boolean = false
): PodcastEpisodeModel {
    val audioUrl = audio ?: video ?: ""

    return PodcastEpisodeModel(
        id = computeEpisodeId(podcast.origin),
        guid = guid ?: "",
        origin = podcast.origin,
        link = link ?: "",
        title = title ?: "",
        description = description ?: "",
        imageUrl = (itunesItemData?.image ?: image ?: "").ifBlank { podcast.imageUrl },
        author = author ?: "",
        pubDate = parsePubDate(pubDate ?: ""),
        duration = itunesItemData?.duration?.let {
            parseItunesDuration(it)
        } ?: -1,
        audioUrl = audioUrl,
        podcastTitle = podcast.title,
        imageSeedColor = podcast.imageSeedColor,
        new = new
    )
}