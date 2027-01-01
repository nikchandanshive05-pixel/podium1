package app.podiumpodcasts.podium.ui.vm

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.podiumpodcasts.podium.api.NetworkClient
import app.podiumpodcasts.podium.api.apple.ApplePodcastClient
import app.podiumpodcasts.podium.api.db.AppDatabase
import app.podiumpodcasts.podium.api.db.model.PodcastEpisodeModel
import app.podiumpodcasts.podium.api.db.model.PodcastModel
import app.podiumpodcasts.podium.api.rss.FetchPodcastClient
import app.podiumpodcasts.podium.api.rss.FetchPodcastClientResult
import app.podiumpodcasts.podium.manager.AddPodcastResult
import app.podiumpodcasts.podium.manager.PodcastManager
import app.podiumpodcasts.podium.utils.rss.toPodcast
import app.podiumpodcasts.podium.utils.rss.toPodcastEpisode
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

interface AddPodcastState {
    data object Idle : AddPodcastState
    data object Loading : AddPodcastState
    open class Preview(
        val imageUrl: String,
        val podcast: PodcastModel,
        val episodes: List<PodcastEpisodeModel>
    ) : AddPodcastState

    open class Done(
        val podcast: PodcastModel
    ) : AddPodcastState

    open class Duplicate(
        val duplicate: PodcastModel
    ) : AddPodcastState

    open class Error(
        val reason: String
    ) : AddPodcastState
}

class AddPodcastViewModel(
    val db: AppDatabase
) : ViewModel() {

    val podcastManager = PodcastManager(db)

    val fetchPodcastClient = FetchPodcastClient()
    val applePodcastClient = ApplePodcastClient()

    var state by mutableStateOf<AddPodcastState>(AddPodcastState.Idle)

    var origin by mutableStateOf("")
    var seedColor by mutableStateOf<Color?>(null)

    private var fetchJob: Job? = null

    private suspend fun resolveSpotifyShowToRss(targetOrigin: String): String? {
        val showId = SPOTIFY_SHOW_URI_REGEX.find(targetOrigin)?.groupValues?.get(1)
            ?: SPOTIFY_SHOW_URL_REGEX.find(targetOrigin)?.groupValues?.get(1)
            ?: return null

        val normalizedUrl = "https://open.spotify.com/show/$showId"
        val oembedUrl = "https://open.spotify.com/oembed?url=${Uri.encode(normalizedUrl)}"
        val oembedBody = try {
            NetworkClient.baseKtorClient.get(oembedUrl).body<String>()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        }

        val showTitle = try {
            Json.parseToJsonElement(oembedBody)
                .jsonObject["title"]
                ?.jsonPrimitive
                ?.contentOrNull
                ?.trim()
        } catch (_: Exception) {
            null
        }
        if (showTitle.isNullOrBlank()) return null

        val results = try {
            applePodcastClient.search.search(showTitle, "in")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return null
        }

        val match = results.firstOrNull {
            it.fetchUrl.isNotBlank() && it.title.equals(showTitle, ignoreCase = true)
        } ?: results.firstOrNull { it.fetchUrl.isNotBlank() }
            ?: return null

        val candidateUrl = match.fetchUrl
        return if (candidateUrl.startsWith(ITUNES_LOOKUP_PREFIX)) {
            applePodcastClient.lookup.getRssFeedUrl(candidateUrl.removePrefix(ITUNES_LOOKUP_PREFIX))
        } else {
            candidateUrl
        }.takeIf { it.isNotBlank() }
    }

    fun fetchRssPodcast() {
        val targetOrigin = origin.trim()
        if (targetOrigin.isBlank()) return
        origin = targetOrigin

        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            state = AddPodcastState.Loading

            try {
                val lowerUrl = targetOrigin.lowercase()

                if (lowerUrl.contains("youtube.com") || lowerUrl.contains("youtu.be")) {
                    state = AddPodcastState.Error(
                        "YouTube doesn't provide direct audio RSS feeds. Use an RSS bridge (like Podsync or RSSHub) to convert a channel/playlist URL to RSS and paste it here."
                    )
                    return@launch
                }

                val resolvedOrigin = when {
                    lowerUrl.contains("podcasts.apple.com") -> {
                        val appleId = APPLE_ID_REGEX.find(targetOrigin)?.groupValues?.get(1)
                            ?: throw Exception("Could not extract an Apple Podcasts ID from this URL.")
                        val feedUrl = applePodcastClient.lookup.getRssFeedUrl(appleId)
                        if (feedUrl.isBlank()) {
                            throw Exception("Could not find an RSS feed URL for this Apple Podcasts show.")
                        }
                        feedUrl
                    }

                    lowerUrl.contains("open.spotify.com/show/") || lowerUrl.startsWith("spotify:show:") -> {
                        resolveSpotifyShowToRss(targetOrigin) ?: run {
                            state = AddPodcastState.Error(
                                "This Spotify show appears to be exclusive with no public RSS feed."
                            )
                            return@launch
                        }
                    }

                    else -> targetOrigin
                }

                origin = resolvedOrigin

                val response = fetchPodcastClient.fetchNoCache(resolvedOrigin)

                if (response !is FetchPodcastClientResult.Success)
                    throw Exception(response.toString())

                val (podcast, episodes) = withContext(Dispatchers.Default) {
                    val parsedPodcast =
                        response.rssChannel.toPodcast(resolvedOrigin, response.fileSize, null)
                    val parsedEpisodes =
                        response.rssChannel.items.map { it.toPodcastEpisode(podcast = parsedPodcast) }
                    parsedPodcast to parsedEpisodes
                }

                seedColor = null
                state = AddPodcastState.Preview(
                    imageUrl = response.rssChannel.image?.url ?: "",
                    podcast = podcast,
                    episodes = episodes
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                state = AddPodcastState.Error(
                    reason = e.toString()
                )
            }
        }
    }

    companion object {
        private const val ITUNES_LOOKUP_PREFIX = "itunes-lookup:"
        private val APPLE_ID_REGEX = Regex("""/id(\d+)""")
        private val SPOTIFY_SHOW_URL_REGEX = Regex("""open\.spotify\.com/show/([A-Za-z0-9]+)""")
        private val SPOTIFY_SHOW_URI_REGEX = Regex("""spotify:show:([A-Za-z0-9]+)""")
    }

    fun addPodcast() {
        viewModelScope.launch {
            if(state is AddPodcastState.Preview) {
                try {
                    val podcast = (state as AddPodcastState.Preview).podcast
                    val episodes = (state as AddPodcastState.Preview).episodes

                    val result = podcastManager.addPodcast(
                        podcast = podcast,
                        episodes = episodes,
                        seedColor = seedColor
                    )

                    state = when(result) {
                        is AddPodcastResult.Duplicate ->
                            AddPodcastState.Duplicate(result.duplicate)

                        is AddPodcastResult.Created ->
                            AddPodcastState.Done(result.podcast)

                        else ->
                            AddPodcastState.Error("UNHANDLED_RESPONSE")
                    }
                } catch(e: Exception) {
                    e.printStackTrace()
                    state = AddPodcastState.Error(
                        reason = e.toString()
                    )
                }
            }
        }
    }

}