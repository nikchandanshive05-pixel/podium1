package app.podiumpodcasts.podium.ui.vm.discover

import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.api.apple.ApplePodcastClient
import app.podiumpodcasts.podium.api.apple.model.Genre
import app.podiumpodcasts.podium.api.model.PodcastPreviewModel
import app.podiumpodcasts.podium.ui.dialog.bottomsheet.PodcastPreviewBottomSheetState
import app.podiumpodcasts.podium.utils.rss.PodcastLanguage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class Topics(
    @StringRes val label: Int,
    val genre: Genre?
) {
    ALL(R.string.topic_all, null),
    NEWS(R.string.topic_news, Genre.NEWS),
    CULTURE(R.string.topic_culture, Genre.CULTURE),
    EDUCATION(R.string.topic_education, Genre.EDUCATION),
    COMEDY(R.string.topic_comedy, Genre.COMEDY),
    TECHNOLOGY(R.string.topic_technology, Genre.TECHNOLOGY),
    SCIENCE(R.string.topic_science, Genre.SCIENCE),
    TRUE_CRIME(R.string.topic_true_crime, Genre.TRUE_CRIME),
    HEALTH_AND_FITNESS(R.string.topic_health_and_fitness, Genre.HEALTH_AND_FITNESS),
    BUSINESS(R.string.topic_business, Genre.BUSINESS),
    DOCUMENTARY(R.string.topic_documentary, Genre.DOCUMENTARY),
    HISTORY(R.string.topic_history, Genre.HISTORY),
    PLACES_AND_TRAVEL(R.string.topic_places_and_travel, Genre.PLACES_AND_TRAVEL),
    FOOD(R.string.topic_food, Genre.FOOD),
    ARTS(R.string.topic_arts, Genre.ARTS),
    MUSIC(R.string.topic_music, Genre.MUSIC),
    BOOKS(R.string.topic_books, Genre.BOOKS),
    SPORTS(R.string.topic_sports, Genre.SPORTS),
    TV_AND_FILM(R.string.topic_tv_and_film, Genre.TV_AND_FILM),
    MENTAL_HEALTH(R.string.topic_mental_health, Genre.MENTAL_HEALTH),
    SELF_IMPROVEMENT(R.string.topic_self_improvement, Genre.SELF_IMPROVEMENT),
    RELATIONSHIPS(R.string.topic_relationships, Genre.RELATIONSHIPS),
    RELIGION_AND_SPIRITUALITY(
        R.string.topic_religion_and_spirituality,
        Genre.RELIGION_AND_SPIRITUALITY
    ),
    KIDS_AND_FAMILY(R.string.topic_kids_and_family, Genre.KIDS_AND_FAMILY)
}

interface State {
    data object Loading : State
    data class Done(
        val result: List<PodcastPreviewModel>,
        val countryCode: String,
        val languageCode: String = ""
    ) : State

    data class Error(val error: String) : State
}

class DiscoverViewModel : ViewModel() {

    val applePodcastClient = ApplePodcastClient()

    val previewBottomSheetState = PodcastPreviewBottomSheetState()

    val states = mutableStateMapOf<Int, State>()

    private var activeCountryCode: String? = null
    private var activeLanguageCode: String = ""
    private var activeCacheKey: String? = null
    private val inFlightJobs = mutableMapOf<Int, Job>()
    private val resolvedFeedUrls = mutableMapOf<String, String>()
    private var lookupJob: Job? = null

    fun clickPodcastPreview(
        preview: PodcastPreviewModel
    ) {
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

    fun updateCountryCode(
        countryCode: String,
        currentPage: Int,
        languageCode: String = activeLanguageCode
    ) {
        val cacheKey = "$countryCode:$languageCode"
        if(activeCacheKey == cacheKey) {
            updatePage(countryCode, currentPage, languageCode, prefetchNext = true)
            return
        }
        activeCountryCode = countryCode
        activeLanguageCode = languageCode
        activeCacheKey = cacheKey
        resetStates()
        updatePage(countryCode, currentPage, languageCode, prefetchNext = true)
    }

    fun resetStates() {
        inFlightJobs.values.forEach { it.cancel() }
        inFlightJobs.clear()
        Topics.entries.forEachIndexed { index, _ ->
            states[index] = State.Loading
        }
    }

    fun updatePage(
        countryCode: String,
        index: Int,
        languageCode: String = activeLanguageCode,
        prefetchNext: Boolean = false
    ) {
        if(index !in Topics.entries.indices) return
        val cacheKey = "$countryCode:$languageCode"
        val state = states[index]
        if(state is State.Done && state.countryCode == countryCode && state.languageCode == languageCode) return
        if(inFlightJobs[index]?.isActive == true && activeCacheKey == cacheKey) return

        activeCountryCode = countryCode
        activeLanguageCode = languageCode
        activeCacheKey = cacheKey
        inFlightJobs[index]?.cancel()
        inFlightJobs[index] = viewModelScope.launch {
            val topic = Topics.entries[index]

            val nextState = try {
                val elements = if(languageCode.isBlank()) {
                    applePodcastClient.topPodcasts.load(
                        countryCode = countryCode,
                        genre = topic.genre
                    )
                } else {
                    val language = PodcastLanguage.fromCode(languageCode)
                    val keyword = language.searchKeyword.ifBlank { languageCode }
                    val query = if(topic == Topics.ALL) {
                        "$keyword podcast"
                    } else {
                        "$keyword ${topic.name.lowercase().replace('_', ' ')} podcast"
                    }
                    applePodcastClient.search.search(
                        query = query,
                        countryCode = countryCode
                    )
                }

                State.Done(
                    result = elements,
                    countryCode = countryCode,
                    languageCode = languageCode
                )
            } catch(e: CancellationException) {
                throw e
            } catch(e: Exception) {
                e.printStackTrace()
                State.Error(e.toString())
            }

            if(activeCacheKey == cacheKey) {
                states[index] = nextState
                if(prefetchNext && nextState is State.Done && index + 1 < Topics.entries.size) {
                    updatePage(countryCode, index + 1, languageCode, prefetchNext = false)
                }
            }
        }
    }
}