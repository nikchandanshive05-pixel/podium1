package app.podiumpodcasts.podium.utils.rss

import app.podiumpodcasts.podium.api.db.model.PodcastEpisodeModel
import app.podiumpodcasts.podium.api.db.model.PodcastModel
import app.podiumpodcasts.podium.ui.parseItunesDuration
import app.podiumpodcasts.podium.ui.parsePubDate
import app.podiumpodcasts.podium.utils.sha256
import com.prof18.rssparser.model.RssChannel
import com.prof18.rssparser.model.RssItem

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
        languageCode = "unknown",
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