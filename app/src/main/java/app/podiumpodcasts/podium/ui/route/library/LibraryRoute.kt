package app.podiumpodcasts.podium.ui.route.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.api.db.model.PodcastEpisodeModel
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
import java.util.Locale

private val DownloadsAccent = Color(0xFF38BDF8)
private val HistoryAccent = Color(0xFF34D399)
private val ContinuePlayingAccent = Color(0xFF818CF8)
private val NewEpisodesAccent = Color(0xFFFB7185)

private fun formatListenedDuration(totalSeconds: Long): String {
    if(totalSeconds < 60L) return "0m"
    if(totalSeconds < 3600L) return "${totalSeconds / 60L}m"
    return String.format(Locale.US, "%.1fh", totalSeconds / 3600.0)
}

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

    val playedCount by remember(db) { db.podcastEpisodePlayStates().playedCount() }
        .collectAsState(0)
    val totalListenedSeconds by remember(db) { db.podcastEpisodePlayStates().totalListenedSeconds() }
        .collectAsState(0L)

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
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "quick_access_grid") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LibraryQuickAccessItem(
                            modifier = Modifier.weight(1f),
                            title = stringResource(R.string.route_downloads),
                            icon = Icons.Rounded.Download,
                            contentDescription = stringResource(R.string.route_downloads),
                            count = downloadsPager.itemCount,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            iconContainerColor = DownloadsAccent.copy(alpha = 0.16f),
                            iconContentColor = DownloadsAccent,
                            badgeContainerColor = DownloadsAccent.copy(alpha = 0.18f),
                            badgeContentColor = DownloadsAccent,
                            onClick = onClickDownloads
                        )

                        LibraryQuickAccessItem(
                            modifier = Modifier.weight(1f),
                            title = stringResource(R.string.route_history),
                            icon = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.route_history),
                            count = historyPager.itemCount,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            iconContainerColor = HistoryAccent.copy(alpha = 0.16f),
                            iconContentColor = HistoryAccent,
                            badgeContainerColor = HistoryAccent.copy(alpha = 0.18f),
                            badgeContentColor = HistoryAccent,
                            onClick = onClickHistory
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LibraryQuickAccessItem(
                            modifier = Modifier.weight(1f),
                            title = stringResource(R.string.route_continue_playing),
                            icon = Icons.Rounded.Pause,
                            contentDescription = stringResource(R.string.route_continue_playing),
                            count = continuePlayingPager.itemCount,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            iconContainerColor = ContinuePlayingAccent.copy(alpha = 0.16f),
                            iconContentColor = ContinuePlayingAccent,
                            badgeContainerColor = ContinuePlayingAccent.copy(alpha = 0.18f),
                            badgeContentColor = ContinuePlayingAccent,
                            onClick = onClickContinuePlaying
                        )

                        LibraryQuickAccessItem(
                            modifier = Modifier.weight(1f),
                            title = stringResource(R.string.route_new_episodes),
                            icon = Icons.Rounded.NewReleases,
                            contentDescription = stringResource(R.string.route_new_episodes),
                            count = newEpisodesPager.itemCount,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            iconContainerColor = NewEpisodesAccent.copy(alpha = 0.16f),
                            iconContentColor = NewEpisodesAccent,
                            badgeContainerColor = NewEpisodesAccent.copy(alpha = 0.18f),
                            badgeContentColor = NewEpisodesAccent,
                            onClick = onClickNewEpisodes
                        )
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "listening_stats") {
                val primaryContainer = MaterialTheme.colorScheme.primaryContainer
                val surfaceContainerHigh = MaterialTheme.colorScheme.surfaceContainerHigh
                val outlineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                val statsGradient = remember(primaryContainer, surfaceContainerHigh) {
                    Brush.horizontalGradient(
                        listOf(
                            primaryContainer.copy(alpha = 0.30f),
                            surfaceContainerHigh
                        )
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = surfaceContainerHigh,
                    border = BorderStroke(
                        width = 0.5.dp,
                        color = outlineColor
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(statsGradient)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ListeningStatColumn(
                                modifier = Modifier.weight(1f),
                                value = playedCount.toString(),
                                label = "Played"
                            )

                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .height(28.dp)
                                    .background(outlineColor)
                            )

                            ListeningStatColumn(
                                modifier = Modifier.weight(1f),
                                value = formatListenedDuration(totalListenedSeconds),
                                label = "Listened"
                            )

                            Box(
                                modifier = Modifier
                                    .width(0.5.dp)
                                    .height(28.dp)
                                    .background(outlineColor)
                            )

                            ListeningStatColumn(
                                modifier = Modifier.weight(1f),
                                value = continuePlayingPager.itemCount.toString(),
                                label = "In progress"
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(maxLineSpan) }, key = "lists_header") {
                Text(
                    text = "Lists",
                    modifier = Modifier.padding(start = 4.dp, top = 12.dp, bottom = 2.dp),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(
                count = systemLists.itemCount,
                span = { GridItemSpan(maxLineSpan) },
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
                span = { GridItemSpan(maxLineSpan) },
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

            item(span = { GridItemSpan(maxLineSpan) }, key = "create_list_button") {
                val dashColor = MaterialTheme.colorScheme.outlineVariant
                val pillShape = RoundedCornerShape(50)

                Surface(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .heightIn(min = 52.dp)
                        .drawBehind {
                            val strokeWidth = 1.dp.toPx()
                            drawRoundRect(
                                color = dashColor,
                                style = Stroke(
                                    width = strokeWidth,
                                    pathEffect = PathEffect.dashPathEffect(
                                        floatArrayOf(12f, 10f),
                                        0f
                                    )
                                ),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            )
                        },
                    shape = pillShape,
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                    onClick = {
                        vm.showListCreateBottomSheet.value = true
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.dialog_create_new_list_title),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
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

@Composable
private fun ListeningStatColumn(
    modifier: Modifier = Modifier,
    value: String,
    label: String
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}