package app.podiumpodcasts.podium.ui.vm.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.podiumpodcasts.podium.api.apple.ApplePodcastClient
import app.podiumpodcasts.podium.api.db.AppDatabase
import app.podiumpodcasts.podium.api.model.PodcastPreviewModel
import app.podiumpodcasts.podium.ui.dialog.bottomsheet.PodcastPreviewBottomSheetState
import app.podiumpodcasts.podium.utils.rss.PodcastLanguage
import app.podiumpodcasts.podium.utils.rss.detectLanguageCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val GENERIC_SEED_WORDS = setOf(
    "the", "and", "for", "with", "from", "into", "about", "your", "this", "that",
    "podcast", "podcasts", "show", "shows", "radio", "daily", "news", "talk",
    "talks", "episode", "episodes", "audio", "official", "india", "indian"
)

class HomeSuggestionsViewModel(
    val db: AppDatabase
) : ViewModel() {

    val applePodcastClient = ApplePodcastClient()

    val previewBottomSheetState = PodcastPreviewBottomSheetState()

    var suggestions by mutableStateOf<List<PodcastPreviewModel>>(emptyList())
        private set

    var isLoading by mutableStateOf(false)
        private set

    private var loadedKey: String? = null
    private var fetchJob: Job? = null
    private var lookupJob: Job? = null
    private val resolvedFeedUrls = mutableMapOf<String, String>()

    fun loadSuggestions(
        countryCode: String,
        languageCode: String,
        force: Boolean = false
    ) {
        val key = "$countryCode:$languageCode"
        if(!force && loadedKey == key && suggestions.isNotEmpty()) return

        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            isLoading = true
            try {
                val (query, subscribedOrigins, subscribedTitles) = withContext(Dispatchers.IO) {
                    val subscriptions = db.podcastSubscriptions().allSortedByLastUpdate()
                    val origins = subscriptions.map { normalizeUrl(it.podcast.origin) }.toHashSet()
                    val titles = subscriptions.map { it.podcast.fetchTitle().trim().lowercase() }.toHashSet()

                    val preferredLanguage = if(languageCode.isNotBlank()) {
                        PodcastLanguage.fromCode(languageCode)
                    } else {
                        subscriptions.firstNotNullOfOrNull { sub ->
                            val detected = sub.podcast.languageCode.takeIf { it.isNotBlank() && it != "unknown" }
                                ?: detectLanguageCode(null, sub.podcast.fetchTitle(), sub.podcast.description)
                            PodcastLanguage.fromCode(detected).takeIf { it != PodcastLanguage.ALL }
                        } ?: PodcastLanguage.ALL
                    }

                    val seedWord = subscriptions.firstNotNullOfOrNull { sub ->
                        extractSeedWord(sub.podcast.fetchTitle())
                            ?: extractSeedWord(sub.podcast.author)
                    }

                    val langKeyword = preferredLanguage.searchKeyword
                    val builtQuery = when {
                        langKeyword.isNotBlank() && seedWord != null -> "$langKeyword $seedWord podcast"
                        langKeyword.isNotBlank() -> "$langKeyword podcast"
                        seedWord != null -> "$seedWord podcast"
                        else -> "top podcasts"
                    }

                    Triple(builtQuery, origins, titles)
                }

                val results = applePodcastClient.search.search(
                    query = query,
                    countryCode = countryCode
                )

                val seenUrls = HashSet<String>()
                val seenTitles = HashSet<String>()
                val filtered = results.filter { item ->
                    val normalizedUrl = normalizeUrl(item.fetchUrl)
                    val normalizedTitle = item.title.trim().lowercase()
                    if(normalizedUrl in subscribedOrigins || normalizedTitle in subscribedTitles) {
                        false
                    } else if(!seenUrls.add(normalizedUrl) || !seenTitles.add(normalizedTitle)) {
                        false
                    } else {
                        true
                    }
                }.take(10)

                loadedKey = key
                suggestions = filtered
            } catch(e: CancellationException) {
                throw e
            } catch(e: Exception) {
                e.printStackTrace()
            } finally {
                isLoading = false
            }
        }
    }

    fun clickSuggestion(preview: PodcastPreviewModel) {
        val lookupKey = preview.fetchUrl
        if(lookupKey.startsWith("itunes-lookup:")) {
            val cachedUrl = resolvedFeedUrls[lookupKey]
            if(cachedUrl != null) {
                previewBottomSheetState.show(preview.copy(fetchUrl = cachedUrl))
                return
            }

            lookupJob?.cancel()
            lookupJob = viewModelScope.launch {
                try {
                    val rssUrl = applePodcastClient.lookup.getRssFeedUrl(
                        id = lookupKey.removePrefix("itunes-lookup:")
                    )
                    resolvedFeedUrls[lookupKey] = rssUrl
                    previewBottomSheetState.show(preview.copy(fetchUrl = rssUrl))
                } catch(e: CancellationException) {
                    throw e
                } catch(e: Exception) {
                    e.printStackTrace()
                }
            }
        } else {
            previewBottomSheetState.show(preview)
        }
    }

    private fun extractSeedWord(text: String): String? {
        return text
            .split(Regex("[^\\p{L}0-9]+"))
            .map { it.trim() }
            .firstOrNull { word ->
                word.length >= 4 && word.lowercase() !in GENERIC_SEED_WORDS && word.any { it.isLetter() }
            }
    }

    private fun normalizeUrl(url: String): String {
        return url.trim().lowercase().trimEnd('/')
    }
}
