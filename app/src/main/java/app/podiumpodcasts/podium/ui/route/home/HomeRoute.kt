package app.podiumpodcasts.podium.ui.route.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.api.db.model.PodcastEpisodeModel
import app.podiumpodcasts.podium.background.work.PodcastUpdateWork
import app.podiumpodcasts.podium.ui.component.layout.InfoLayout
import app.podiumpodcasts.podium.ui.component.layout.Section
import app.podiumpodcasts.podium.ui.component.layout.SectionCarousel
import app.podiumpodcasts.podium.ui.component.media.FloatingMediaPlayerSpacer
import app.podiumpodcasts.podium.ui.component.model.PodcastCard
import app.podiumpodcasts.podium.ui.component.model.SubscriptionCard
import app.podiumpodcasts.podium.ui.component.model.episode.PodcastEpisodeListItem
import app.podiumpodcasts.podium.ui.helper.LocalDatabase
import app.podiumpodcasts.podium.ui.helper.LocalSettingsRepository
import app.podiumpodcasts.podium.ui.helper.PagerScaffold
import app.podiumpodcasts.podium.ui.theme.Typography
import app.podiumpodcasts.podium.ui.vm.home.ContinuePlayingViewModel
import app.podiumpodcasts.podium.ui.vm.home.LocallyAvailableViewModel
import app.podiumpodcasts.podium.ui.vm.home.NewEpisodesViewModel
import app.podiumpodcasts.podium.ui.vm.home.SubscriptionsViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(
    ExperimentalMaterial3Api::class, ExperimentalMaterial3AdaptiveApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun HomeRoute(
    onSettings: () -> Unit,

    onClickSubscriptions: () -> Unit,
    onClickContinuePlaying: () -> Unit,
    onClickNewEpisodes: () -> Unit,
    onClickLocallyAvailable: () -> Unit,

    onClickAddPodcast: () -> Unit,

    onClickDiscover: () -> Unit,

    onClickPodcast: (origin: String) -> Unit,
    onClickEpisode: (episode: PodcastEpisodeModel) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = LocalDatabase.current

    val settingsRepository = LocalSettingsRepository.current

    var isRefreshing by remember { mutableStateOf(false) }

    val useAlternativeBranding = settingsRepository.appearance.useAlternativeBranding
        .collectAsState(false)
    val disableApplePodcastsApi = settingsRepository.privacy.disableApplePodcastsApi
        .collectAsState(false)

    val subscriptionsVm = viewModel { SubscriptionsViewModel(db) }
    val continuePlayingVm = viewModel { ContinuePlayingViewModel(db) }
    val newEpisodesVm = viewModel { NewEpisodesViewModel(db) }
    val locallyAvailableVm = viewModel { LocallyAvailableViewModel(db) }

    val subscriptionsPager = subscriptionsVm.subscriptions.collectAsLazyPagingItems()
    val continuePlayingPager = continuePlayingVm.continuePlaying.collectAsLazyPagingItems()
    val newEpisodesPager = newEpisodesVm.newEpisodes.collectAsLazyPagingItems()
    val locallyAvailablePager = locallyAvailableVm.locallyAvailable.collectAsLazyPagingItems()

    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    val listState = rememberLazyListState()

    Scaffold(
        Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text(
                        text = when(useAlternativeBranding.value) {
                            false -> stringResource(R.string.app_name)
                            true -> stringResource(R.string.app_name_alternative)
                        },
                        style = Typography.headlineSmallEmphasized
                    )
                },
                actions = {
                    FilledIconButton(
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        onClick = onClickAddPodcast
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.common_action_add)
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    FilledIconButton(
                        modifier = Modifier.padding(end = 8.dp),
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        onClick = onSettings
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.route_settings)
                        )
                    }
                }
            )
        }
    ) { inset ->
            Box(
                Modifier
                    .padding(inset)
                    .fillMaxSize()
            ) {
                PagerScaffold(
                    subscriptionsPager,
                    continuePlayingPager,
                    newEpisodesPager,
                    locallyAvailablePager,
                    isEmpty = {
                        InfoLayout(
                            icon = Icons.Rounded.Podcasts,
                            title = {
                                stringResource(R.string.route_home_empty_title)
                            },
                            content = {
                                Text(
                                    text = stringResource(R.string.route_home_empty_text),
                                    textAlign = TextAlign.Center
                                )

                                if(!disableApplePodcastsApi.value) {
                                    Spacer(Modifier.height(32.dp))

                                    Button(
                                        onClick = {
                                            onClickDiscover()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.Explore,
                                            contentDescription = stringResource(R.string.route_discover),
                                            modifier = Modifier.size(ButtonDefaults.IconSize),
                                        )

                                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))

                                        Text(stringResource(R.string.route_discover))
                                    }
                                }
                            }
                        )
                    }
                ) {
                    PullToRefreshBox(
                        modifier = Modifier.fillMaxSize(),
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            if(isRefreshing) return@PullToRefreshBox
                            isRefreshing = true
                            scope.launch {
                                try {
                                    withContext(Dispatchers.IO) {
                                        PodcastUpdateWork(context, db).doWork()
                                    }
                                } catch(e: CancellationException) {
                                    throw e
                                } catch(e: Exception) {
                                    e.printStackTrace()
                                } finally {
                                    isRefreshing = false
                                }
                            }
                        }
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            state = listState
                        ) {
                            if(subscriptionsPager.itemCount > 0) item(
                                key = "SUBSCRIPTIONS"
                            ) {
                                SectionCarousel(
                                    modifier = Modifier.animateItem(),
                                    title = stringResource(R.string.route_subscriptions),
                                    onClickExpand = { onClickSubscriptions() }
                                ) {
                                    items(
                                        count = subscriptionsPager.itemCount,
                                        key = { subscriptionsPager.peek(it)?.podcast?.origin ?: "sub_$it" }
                                    ) {
                                        val bundle = subscriptionsPager[it]
                                            ?: return@items

                                        SubscriptionCard(
                                            modifier = Modifier.animateItem(),
                                            bundle = bundle,
                                            onClick = {
                                                onClickPodcast(bundle.podcast.origin)
                                            }
                                        )
                                    }
                                }
                            }

                            if(continuePlayingPager.itemCount > 0) item(
                                key = "CONTINUE_PLAYING"
                            ) {
                                Section(
                                    modifier = Modifier.animateItem(),
                                    title = stringResource(R.string.route_continue_playing),
                                    badge = {
                                        Badge {
                                            Text(
                                                text = continuePlayingPager.itemCount.toString()
                                            )
                                        }
                                    },
                                    onClickExpand = { onClickContinuePlaying() }
                                ) {
                                    val backgroundColor = MaterialTheme.colorScheme.background
                                    val fadeBrush = remember(backgroundColor) {
                                        Brush.verticalGradient(
                                            0.65f to Color.Transparent,
                                            1f to backgroundColor
                                        )
                                    }

                                    val count = continuePlayingPager.itemCount.coerceAtMost(2)

                                    Column(
                                        Modifier
                                            .padding(start = 16.dp, end = 16.dp)
                                            .drawWithContent {
                                                drawContent()

                                                if(continuePlayingPager.itemCount > 2) drawRect(fadeBrush)
                                            },
                                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                                    ) {
                                        repeat(count) {
                                            val item = continuePlayingPager[it] ?: return@repeat

                                            if(it == 0) {
                                                val baseSurface = MaterialTheme.colorScheme.surfaceContainerHigh
                                                val seedColor = item.episode.imageSeedColor
                                                val heroGradient = remember(seedColor, baseSurface) {
                                                    if(seedColor != 0) {
                                                        Brush.linearGradient(
                                                            listOf(
                                                                Color(seedColor).copy(alpha = 0.22f),
                                                                baseSurface
                                                            )
                                                        )
                                                    } else {
                                                        Brush.linearGradient(
                                                            listOf(baseSurface, baseSurface)
                                                        )
                                                    }
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(20.dp),
                                                    color = baseSurface,
                                                    border = BorderStroke(
                                                        width = 0.5.dp,
                                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                                    )
                                                ) {
                                                    Box(
                                                        modifier = Modifier.background(heroGradient)
                                                    ) {
                                                        PodcastEpisodeListItem(
                                                            bundle = item.toPodcastEpisodeBundle(),

                                                            descriptionText = item.episode.podcastTitle,

                                                            index = it,
                                                            count = 1,

                                                            colors = ListItemDefaults.segmentedColors(
                                                                containerColor = Color.Transparent
                                                            ),

                                                            onClick = {
                                                                onClickEpisode(item.episode)
                                                            }
                                                        )
                                                    }
                                                }
                                            } else {
                                                PodcastEpisodeListItem(
                                                    bundle = item.toPodcastEpisodeBundle(),

                                                    descriptionText = item.episode.podcastTitle,

                                                    index = it,
                                                    count = count,

                                                    colors = ListItemDefaults.segmentedColors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                                    ),

                                                    onClick = {
                                                        onClickEpisode(item.episode)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if(newEpisodesPager.itemCount > 0) item(
                                key = "NEW_EPISODES"
                            ) {
                                Section(
                                    modifier = Modifier.animateItem(),
                                    title = stringResource(R.string.route_new_episodes),
                                    badge = {
                                        Badge {
                                            Text(
                                                text = newEpisodesPager.itemCount.toString()
                                            )
                                        }
                                    },
                                    onClickExpand = { onClickNewEpisodes() }
                                ) {
                                    val backgroundColor = MaterialTheme.colorScheme.background
                                    val fadeBrush = remember(backgroundColor) {
                                        Brush.verticalGradient(
                                            0.65f to Color.Transparent,
                                            1f to backgroundColor
                                        )
                                    }

                                    val count = newEpisodesPager.itemCount.coerceAtMost(2)

                                    Column(
                                        Modifier
                                            .padding(start = 16.dp, end = 16.dp)
                                            .drawWithContent {
                                                drawContent()

                                                if(newEpisodesPager.itemCount > 2) drawRect(fadeBrush)
                                            },
                                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                                    ) {
                                        repeat(count) {
                                            val item = newEpisodesPager[it] ?: return@repeat

                                            PodcastEpisodeListItem(
                                                bundle = item,

                                                descriptionText = item.episode.podcastTitle,

                                                index = it,
                                                count = count,

                                                colors = ListItemDefaults.segmentedColors(
                                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                                ),

                                                onClick = {
                                                    onClickEpisode(item.episode)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            if(locallyAvailablePager.itemCount > 0) item(
                                key = "LOCALLY_AVAILABLE"
                            ) {
                                SectionCarousel(
                                    modifier = Modifier.animateItem(),
                                    title = stringResource(R.string.route_locally_available),
                                    onClickExpand = { onClickLocallyAvailable() }
                                ) {
                                    items(
                                        count = locallyAvailablePager.itemCount,
                                        key = { locallyAvailablePager.peek(it)?.origin ?: "local_$it" }
                                    ) {
                                        val podcast = locallyAvailablePager[it]
                                            ?: return@items

                                        PodcastCard(
                                            modifier = Modifier.animateItem(),
                                            podcast = podcast,
                                            onClick = {
                                                onClickPodcast(podcast.origin)
                                            }
                                        )
                                    }
                                }
                            }

                            item {
                                FloatingMediaPlayerSpacer()
                            }
                        }
                }
            }
        }
    }
}