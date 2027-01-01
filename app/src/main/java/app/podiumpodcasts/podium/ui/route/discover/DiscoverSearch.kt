package app.podiumpodcasts.podium.ui.route.discover

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AppBarWithSearch
import androidx.compose.material3.ExpandedFullScreenContainedSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.ui.component.common.CommonSearchInputField
import app.podiumpodcasts.podium.ui.component.common.PoweredByApplePodcastsBadge
import app.podiumpodcasts.podium.ui.component.layout.ErrorLayout
import app.podiumpodcasts.podium.ui.component.layout.InfoLayout
import app.podiumpodcasts.podium.ui.component.layout.LoadingLayout
import app.podiumpodcasts.podium.ui.component.model.PodcastPreviewCard
import app.podiumpodcasts.podium.ui.dialog.bottomsheet.PodcastPreviewBottomSheet
import app.podiumpodcasts.podium.ui.helper.LocalDatabase
import app.podiumpodcasts.podium.ui.helper.LocalSettingsRepository
import app.podiumpodcasts.podium.ui.vm.discover.DiscoverSearchState
import app.podiumpodcasts.podium.ui.vm.discover.DiscoverSearchViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DiscoverSearch(
    countryCode: String,

    searchBarState: SearchBarState = rememberSearchBarState(),
    textFieldState: TextFieldState = rememberTextFieldState(),
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable (RowScope.() -> Unit)? = null,

    onClickPodcast: (origin: String) -> Unit
) {
    val scope = rememberCoroutineScope()

    val db = LocalDatabase.current
    val settingsRepository = LocalSettingsRepository.current
    val searchHistory = settingsRepository.behavior.discoverSearchHistory
        .collectAsState(emptyList())

    val vm = viewModel(key = countryCode) { DiscoverSearchViewModel(countryCode, db) }

    val submitSearch: (String) -> Unit = { query ->
        vm.search(query)
        if(query.isNotBlank()) {
            scope.launch {
                settingsRepository.behavior.addDiscoverSearchQuery(query)
            }
        }
    }

    val appBarWithSearchColors = SearchBarDefaults.appBarWithSearchColors(
        searchBarColors = SearchBarDefaults.containedColors(state = searchBarState)
    )

    AppBarWithSearch(
        state = searchBarState,
        colors = appBarWithSearchColors,
        inputField = {
            CommonSearchInputField(
                enabled = searchBarState.currentValue == SearchBarValue.Expanded,
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                onSearch = submitSearch,
                onClear = { vm.clearResults() }
            )
        },
        navigationIcon = navigationIcon,
        actions = actions
    )

    ExpandedFullScreenContainedSearchBar(
        state = searchBarState,
        inputField = {
            CommonSearchInputField(
                enabled = searchBarState.currentValue == SearchBarValue.Expanded,
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                onSearch = submitSearch,
                onClear = { vm.clearResults() }
            )
        },
        colors = appBarWithSearchColors.searchBarColors,
    ) {
        Box(
            Modifier.fillMaxSize()
        ) {
            SearchContent(
                vm = vm,
                history = searchHistory.value,
                onSelectHistory = { query ->
                    textFieldState.setTextAndPlaceCursorAtEnd(query)
                    submitSearch(query)
                },
                onRemoveHistory = { query ->
                    scope.launch {
                        settingsRepository.behavior.removeDiscoverSearchQuery(query)
                    }
                },
                onClearHistory = {
                    scope.launch {
                        settingsRepository.behavior.clearDiscoverSearchHistory()
                    }
                }
            )
        }
    }

    PodcastPreviewBottomSheet(
        state = vm.podcastPreviewBottomSheetState,
        onOpenPodcast = {
            onClickPodcast(it.origin)
        }
    )
}

@Composable
private fun BoxScope.SearchContent(
    vm: DiscoverSearchViewModel,
    history: List<String>,
    onSelectHistory: (String) -> Unit,
    onRemoveHistory: (String) -> Unit,
    onClearHistory: () -> Unit
) {
    AnimatedContent(
        targetState = vm.state.value
    ) { state ->
        when(state) {
            is DiscoverSearchState.Idle -> {
                if(history.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        item(key = "history_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent searches",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = onClearHistory) {
                                    Text("Clear all")
                                }
                            }
                        }

                        items(
                            items = history,
                            key = { "history_${it.lowercase()}" }
                        ) { query ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectHistory(query) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    modifier = Modifier.weight(1f),
                                    text = query,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                IconButton(onClick = { onRemoveHistory(query) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item(key = "history_bottom_spacer") {
                            Spacer(Modifier.height(64.dp))
                        }
                    }
                } else {
                    InfoLayout(
                        icon = Icons.Rounded.Explore,
                        title = { stringResource(R.string.route_discover_search_title) }
                    ) {
                        Text(
                            text = stringResource(R.string.route_discover_search_text),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            is DiscoverSearchState.Loading -> {
                LoadingLayout()
            }

            is DiscoverSearchState.Empty -> {
                InfoLayout(
                    icon = Icons.Rounded.SearchOff,
                    title = { stringResource(R.string.route_discover_search_empty_title) }
                ) {
                    Text(
                        text = stringResource(R.string.route_discover_search_empty_text),
                        textAlign = TextAlign.Center
                    )
                }
            }

            is DiscoverSearchState.Done -> {
                LazyVerticalGrid(
                    state = vm.gridState,
                    columns = GridCells.Adaptive(110.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        count = state.result.size,
                        key = { "${state.result[it].fetchUrl}_$it" }
                    ) {
                        val podcast = state.result[it]

                        PodcastPreviewCard(
                            modifier = Modifier.fillMaxWidth(),
                            podcast = podcast,
                            onClick = {
                                vm.podcastPreviewBottomSheetState.show(podcast)
                            }
                        )
                    }

                    item(
                        span = { GridItemSpan(maxLineSpan) }
                    ) {
                        Spacer(Modifier.height(64.dp))
                    }
                }
            }

            is DiscoverSearchState.Error -> {
                ErrorLayout {
                    Text(state.error)
                }
            }
        }
    }

    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .padding(16.dp)
    ) {
        PoweredByApplePodcastsBadge()
    }
}