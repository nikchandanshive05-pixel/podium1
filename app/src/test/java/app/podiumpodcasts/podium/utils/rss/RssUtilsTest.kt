package app.podiumpodcasts.podium.utils.rss

import app.podiumpodcasts.podium.api.db.model.PodcastModel
import com.prof18.rssparser.model.RssItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

class RssUtilsTest {

    private val samplePodcast = PodcastModel(
        origin = "https://example.com/feed.xml",
        link = "https://example.com",
        title = "Sample Podcast",
        description = "Description",
        author = "Author",
        imageUrl = "https://example.com/cover.jpg",
        imageSeedColor = 0,
        languageCode = "en",
        fileSize = 1024L
    )

    @Test
    fun toPodcastEpisode_usesGuidWhenPresent() {
        val item = RssItem(
            guid = "ep-123",
            title = "Episode 1",
            author = null,
            link = "https://example.com/ep1",
            pubDate = null,
            description = null,
            content = null,
            image = null,
            audio = "https://example.com/ep1.mp3",
            video = null,
            sourceName = null,
            sourceUrl = null,
            categories = emptyList(),
            itunesItemData = null,
            commentsUrl = null,
            youtubeItemData = null,
            rawEnclosure = null
        )

        val episode = item.toPodcastEpisode(samplePodcast)
        assertEquals("https://example.com/feed.xml:ep-123", episode.id)
        assertEquals("ep-123", episode.guid)
    }

    @Test
    fun toPodcastEpisode_doesNotCollideOnNullOrBlankGuid() {
        val itemNullGuid1 = RssItem(
            guid = null,
            title = "Episode A",
            author = null,
            link = "https://example.com/ep-a",
            pubDate = "Mon, 01 Jan 2024 00:00:00 GMT",
            description = null,
            content = null,
            image = null,
            audio = "https://example.com/ep-a.mp3",
            video = null,
            sourceName = null,
            sourceUrl = null,
            categories = emptyList(),
            itunesItemData = null,
            commentsUrl = null,
            youtubeItemData = null,
            rawEnclosure = null
        )

        val itemNullGuid2 = itemNullGuid1.copy(
            guid = "   ",
            title = "Episode B",
            link = "https://example.com/ep-b",
            audio = "https://example.com/ep-b.mp3"
        )

        val itemNoGuidNoLinkNoAudio1 = itemNullGuid1.copy(
            guid = null,
            link = null,
            audio = null,
            title = "Only Title 1",
            pubDate = "Mon, 01 Jan 2024 00:00:00 GMT"
        )

        val itemNoGuidNoLinkNoAudio2 = itemNoGuidNoLinkNoAudio1.copy(
            title = "Only Title 2"
        )

        val ep1 = itemNullGuid1.toPodcastEpisode(samplePodcast)
        val ep2 = itemNullGuid2.toPodcastEpisode(samplePodcast)
        val ep3 = itemNoGuidNoLinkNoAudio1.toPodcastEpisode(samplePodcast)
        val ep4 = itemNoGuidNoLinkNoAudio2.toPodcastEpisode(samplePodcast)

        assertFalse("ID must not end with :null", ep1.id.endsWith(":null"))
        assertFalse("ID must not be blank suffix", ep2.id.endsWith(":   "))
        assertNotEquals(ep1.id, ep2.id)
        assertNotEquals(ep3.id, ep4.id)
        assertEquals(
            "Fallback hash should be deterministic for identical metadata",
            ep3.id,
            itemNoGuidNoLinkNoAudio1.toPodcastEpisode(samplePodcast).id
        )
    }
}
