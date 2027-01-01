package app.podiumpodcasts.podium.ui.route.content

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.ui.component.common.BackButton
import app.podiumpodcasts.podium.ui.component.media.FloatingMediaPlayerSpacer
import app.podiumpodcasts.podium.ui.component.model.PodcastCard
import app.podiumpodcasts.podium.ui.helper.LocalDatabase
import app.podiumpodcasts.podium.ui.vm.home.SubscriptionsViewModel
import app.podiumpodcasts.podium.utils.rss.PodcastLanguage
import app.podiumpodcasts.podium.utils.rss.detectLanguageCode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SubscriptionsRoute(
    onClickPodcast: (origin: String) -> Unit,
    onBack: () -> Unit
) {
    val db = LocalDatabase.current
    val vm = viewModel { SubscriptionsViewModel(db) }

    val subscriptions = vm.subscriptions.collectAsLazyPagingItems()
    val emptyGridState = rememberLazyGridState()
    var selectedLanguageCode by remember { mutableStateOf("") }

    val snapshotItems = subscriptions.itemSnapshotList.items
    val availableLanguages = remember(snapshotItems) {
        val codes = snapshotItems.map { item ->
            item.podcast.languageCode.takeIf { it.isNotBlank() && it != "unknown" }
                ?: detectLanguageCode(null, item.podcast.title, item.podcast.description)
        }.filter { it.isNotBlank() && it != "unknown" }.toSet()

        listOf(PodcastLanguage.ALL) + PodcastLanguage.entries.filter {
            it != PodcastLanguage.ALL && it.code in codes
        }
    }

    val filteredItems = remember(snapshotItems, selectedLanguageCode) {
        if(selectedLanguageCode.isBlank()) {
            emptyList()
        } else {
            snapshotItems.filter { item ->
                val detected = item.podcast.languageCode.takeIf { it.isNotBlank() && it != "unknown" }
                    ?: detectLanguageCode(null, item.podcast.title, item.podcast.description)
                detected.equals(selectedLanguageCode, ignoreCase = true)
            }
        }
    }

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    Scaffold(
        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CenterAlignedTopAppBar(
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    BackButton { onBack() }
                },
                title = {
                    Text(stringResource(R.string.route_subscriptions))
                }
            )
        }
    ) { inset ->
        Column(
            modifier = Modifier
                .padding(inset)
                .fillMaxSize()
        ) {
            if(availableLanguages.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(availableLanguages, key = { it.code.ifEmpty { "all" } }) { lang ->
                        val selected = selectedLanguageCode == lang.code
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if(selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if(selected) {
                                null
                            } else {
                                BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            },
                            onClick = { selectedLanguageCode = lang.code }
                        ) {
                            Text(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                text = if(lang == PodcastLanguage.ALL) lang.displayName else lang.nativeName,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if(selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if(selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            LazyVerticalGrid(
                state = when {
                    selectedLanguageCode.isNotBlank() -> emptyGridState
                    subscriptions.itemCount == 0 -> emptyGridState
                    else -> vm.lazyGridState
                },
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if(selectedLanguageCode.isBlank()) {
                    items(
                        count = subscriptions.itemCount,
                        key = { subscriptions[it]?.podcast?.origin ?: "sub_$it" }
                    ) {
                        val item = subscriptions[it] ?: return@items

                        PodcastCard(
                            modifier = Modifier.fillMaxWidth(),
                            podcast = item.podcast,
                            fillWidth = true,
                            badge = {
                                if(item.subscription.newEpisodes > 0) Badge(
                                    Modifier.offset((-5).dp, 5.dp)
                                ) {
                                    Text(
                                        text = item.subscription.newEpisodes.toString()
                                    )
                                }
                            },
                            onClick = { onClickPodcast(item.podcast.origin) }
                        )
                    }
                } else {
                    items(
                        items = filteredItems,
                        key = { it.podcast.origin }
                    ) { item ->
                        PodcastCard(
                            modifier = Modifier.fillMaxWidth(),
                            podcast = item.podcast,
                            fillWidth = true,
                            badge = {
                                if(item.subscription.newEpisodes > 0) Badge(
                                    Modifier.offset((-5).dp, 5.dp)
                                ) {
                                    Text(
                                        text = item.subscription.newEpisodes.toString()
                                    )
                                }
                            },
                            onClick = { onClickPodcast(item.podcast.origin) }
                        )
                    }
                }

                item(span = { GridItemSpan(maxLineSpan) }) {
                    FloatingMediaPlayerSpacer()
                }
            }
        }
    }
}