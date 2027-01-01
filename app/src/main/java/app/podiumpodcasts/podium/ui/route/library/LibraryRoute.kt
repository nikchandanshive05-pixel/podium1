package app.podiumpodcasts.podium.ui.route.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.api.db.model.PodcastEpisodeModel
import app.podiumpodcasts.podium.ui.component.library.LibraryItem
import app.podiumpodcasts.podium.ui.component.library.LibraryQuickAccessItem
import app.podiumpodcasts.podium.ui.component.media.FloatingMediaPlayerSpacer
import app.podiumpodcasts.podium.ui.component.media.LocalFloatingMediaPlayerShown
import app.podiumpodcasts.podium.ui.component.model.list.ListLibraryItem
import app.podiumpodcasts.podium.ui.dialog.bottomsheet.ListCreateBottomSheet
import app.podiumpodcasts.podium.ui.helper.LocalDatabase
import app.podiumpodcasts.podium.ui.vm.DownloadsViewModel
import app.podiumpodcasts.podium.ui.vm.HistoryViewModel
import app.podiumpodcasts.podium.ui.vm.home.ContinuePlayingViewModel
import app.podiumpodcasts.podium.ui.vm.home.NewEpisodesViewModel
import app.podiumpodcasts.podium.ui.vm.library.LibraryViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LibraryRoute(
    onClickDownloads: () -> Unit,
    onClickHistory: () -> Unit,
    onClickContinuePlaying: () -> Unit,
    onClickNewEpisodes: () -> Unit,

    onClickPodcast: (origin: String) -> Unit,
    onClickEpisode: (episode: PodcastEpisodeModel) -> Unit,
    onClickList: (listId: Int) -> Unit
) {
    val db = LocalDatabase.current

    val vm = viewModel { LibraryViewModel(db) }

    val systemLists = vm.systemLists.collectAsLazyPagingItems()
    val nonSystemLists = vm.nonSystemLists.collectAsLazyPagingItems()

    val downloadsVm = viewModel { DownloadsViewModel(db) }
    val historyVm = viewModel { HistoryViewModel(db) }
    val continuePlayingVm = viewModel { ContinuePlayingViewModel(db) }
    val newEpisodesVm = viewModel { NewEpisodesViewModel(db) }

    val downloadsPager = remember { downloadsVm.downloads }.collectAsLazyPagingItems()
    val historyPager = remember { historyVm.historyElements }.collectAsLazyPagingItems()
    val continuePlayingPager =
        remember { continuePlayingVm.continuePlaying }.collectAsLazyPagingItems()
    val newEpisodesPager = remember { newEpisodesVm.newEpisodes }.collectAsLazyPagingItems()

    val scrollBehavior = SearchBarDefaults.enterAlwaysSearchBarScrollBehavior()

    Scaffold(
        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LibrarySearch(
                scrollBehavior = scrollBehavior,

                onClickPodcast = onClickPodcast,
                onClickEpisode = onClickEpisode
            )
        }
    ) { inset ->
        val floatingMediaPlayerShown = LocalFloatingMediaPlayerShown.current

        LazyVerticalGrid(
            state = if(
                (systemLists.loadState.isIdle || systemLists.itemCount > 0)
                && (nonSystemLists.loadState.isIdle || nonSystemLists.itemCount > 0)
            ) {
                vm.lazyGridState
            } else {
                rememberLazyGridState()
            },
            modifier = Modifier.padding(inset),
            columns = GridCells.Adaptive(150.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "quick_access_grid") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LibraryQuickAccessItem(
                            modifier = Modifier.weight(1f),
                            title = stringResource(R.string.route_downloads),
                            icon = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.route_downloads),
                            count = downloadsPager.itemCount,
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            iconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            badgeContainerColor = MaterialTheme.colorScheme.primary,
                            badgeContentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = onClickDownloads
                        )

                        LibraryQuickAccessItem(
                            modifier = Modifier.weight(1f),
                            title = stringResource(R.string.route_history),
                            icon = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.route_history),
                            count = historyPager.itemCount,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                            iconContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            iconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            badgeContainerColor = MaterialTheme.colorScheme.secondary,
                            badgeContentColor = MaterialTheme.colorScheme.onSecondary,
                            onClick = onClickHistory
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LibraryQuickAccessItem(
                            modifier = Modifier.weight(1f),
                            title = stringResource(R.string.route_continue_playing),
                            icon = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.route_continue_playing),
                            count = continuePlayingPager.itemCount,
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                            iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            iconContentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            badgeContainerColor = MaterialTheme.colorScheme.tertiary,
                            badgeContentColor = MaterialTheme.colorScheme.onTertiary,
                            onClick = onClickContinuePlaying
                        )

                        LibraryQuickAccessItem(
                            modifier = Modifier.weight(1f),
                            title = stringResource(R.string.route_new_episodes),
                            icon = Icons.Rounded.NewReleases,
                            contentDescription = stringResource(R.string.route_new_episodes),
                            count = newEpisodesPager.itemCount,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            iconContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            iconContentColor = MaterialTheme.colorScheme.primary,
                            badgeContainerColor = MaterialTheme.colorScheme.primary,
                            badgeContentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = onClickNewEpisodes
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "lists_divider") {
                HorizontalDivider(
                    Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
            }

            items(
                count = systemLists.itemCount,
                key = { "system_${systemLists.peek(it)?.id ?: it}" }
            ) {
                systemLists[it]?.let { list ->
                    ListLibraryItem(
                        modifier = Modifier.animateItem(),
                        list = list,
                        onClick = {
                            onClickList(list.id)
                        }
                    )
                }
            }

            items(
                count = nonSystemLists.itemCount,
                key = { "list_${nonSystemLists.peek(it)?.id ?: it}" }
            ) {
                nonSystemLists[it]?.let { list ->
                    ListLibraryItem(
                        modifier = Modifier.animateItem(),
                        list = list,
                        onClick = {
                            onClickList(list.id)
                        }
                    )
                }
            }

            item {
                LibraryItem(
                    modifier = Modifier.animateItem(),
                    title = stringResource(R.string.common_action_create),
                    icon = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.common_action_create),
                    onClick = {
                        vm.showListCreateBottomSheet.value = true
                    }
                )
            }

            if(floatingMediaPlayerShown) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FloatingMediaPlayerSpacer()
                }
            }
        }
    }

    if(vm.showListCreateBottomSheet.value) ListCreateBottomSheet {
        vm.showListCreateBottomSheet.value = false
    }
}