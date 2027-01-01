package app.podiumpodcasts.podium.ui.route.discover

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.api.model.PodcastPreviewModel
import app.podiumpodcasts.podium.ui.component.common.PoweredByApplePodcastsBadge
import app.podiumpodcasts.podium.ui.component.layout.ErrorLayout
import app.podiumpodcasts.podium.ui.component.layout.InfoLayout
import app.podiumpodcasts.podium.ui.component.layout.LoadingLayout
import app.podiumpodcasts.podium.ui.component.media.FloatingMediaPlayerSpacer
import app.podiumpodcasts.podium.ui.component.model.PodcastPreviewCard
import app.podiumpodcasts.podium.ui.dialog.CountryCodeSelectorDialog
import app.podiumpodcasts.podium.ui.dialog.ShimmerAsyncImage
import app.podiumpodcasts.podium.ui.dialog.bottomsheet.PodcastPreviewBottomSheet
import app.podiumpodcasts.podium.ui.helper.LocalSettingsRepository
import app.podiumpodcasts.podium.ui.theme.Typography
import app.podiumpodcasts.podium.ui.vm.discover.DiscoverViewModel
import app.podiumpodcasts.podium.ui.vm.discover.State
import app.podiumpodcasts.podium.ui.vm.discover.Topics
import app.podiumpodcasts.podium.utils.getCountryCode
import app.podiumpodcasts.podium.utils.rss.PodcastLanguage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DiscoverRoute(
    onClickPodcast: (origin: String) -> Unit
) {
    val scope = rememberCoroutineScope()

    val context = LocalContext.current

    val settingsRepository = LocalSettingsRepository.current
    val disableApplePodcastsApi = settingsRepository.privacy.disableApplePodcastsApi
        .collectAsState(false)

    if(disableApplePodcastsApi.value) {
        Scaffold { inset ->
            InfoLayout(
                modifier = Modifier.padding(inset),
                icon = Icons.Rounded.Explore,
                title = {
                    stringResource(R.string.route_discover)
                },
                content = {
                    Text(
                        text = stringResource(R.string.route_settings_privacy_disable_apple_podcasts_api_description),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        modifier = Modifier.padding(top = 8.dp),
                        text = "Apple Podcasts discovery is currently disabled. You can still add any podcast via RSS URL or OPML from Home → Add.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            )
        }
        return
    }

    val defaultCountryCode = remember { getCountryCode(context) }
    val discoverCountryCode = settingsRepository.behavior.getDiscoverCountryCode(defaultCountryCode)
        .collectAsState(defaultCountryCode)
    val discoverLanguage = settingsRepository.behavior.discoverLanguage
        .collectAsState("")

    val vm = viewModel<DiscoverViewModel>()

    val textFieldState = rememberTextFieldState()
    val searchBarState = rememberSearchBarState()

    val pagerState = rememberPagerState { Topics.entries.size }
    val chipListState = rememberLazyListState()

    val showCountryCodeSelector = remember { mutableStateOf(false) }
    val showLanguageSelector = remember { mutableStateOf(false) }

    LaunchedEffect(discoverCountryCode.value, discoverLanguage.value) {
        vm.updateCountryCode(
            countryCode = discoverCountryCode.value,
            currentPage = pagerState.currentPage,
            languageCode = discoverLanguage.value
        )
    }

    LaunchedEffect(pagerState.currentPage) {
        chipListState.animateScrollToItem(pagerState.currentPage)
    }

    Scaffold(
        topBar = {
            DiscoverSearch(
                countryCode = discoverCountryCode.value,

                textFieldState = textFieldState,
                searchBarState = searchBarState,
                actions = {
                    IconButton(
                        onClick = {
                            showLanguageSelector.value = true
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = "Select language"
                        )
                    }
                    IconButton(
                        onClick = {
                            showCountryCodeSelector.value = true
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Language,
                            contentDescription = stringResource(R.string.common_action_select_country_code)
                        )
                    }
                },

                onClickPodcast = onClickPodcast
            )
        }
    ) { inset ->
        Column(
            Modifier
                .padding(inset)
                .fillMaxSize()
        ) {
            LazyRow(
                state = chipListState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(Topics.entries) { index, item ->
                    val selected = pagerState.currentPage == index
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
                        onClick = {
                            scope.launch {
                                pagerState.animateScrollToPage(index)
                            }
                        }
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            text = stringResource(item.label),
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

            HorizontalPager(
                modifier = Modifier.fillMaxSize(),
                state = pagerState
            ) { index ->
                Box(
                    Modifier.fillMaxSize()
                ) {
                    LaunchedEffect(discoverCountryCode.value, discoverLanguage.value, index) {
                        vm.updatePage(
                            countryCode = discoverCountryCode.value,
                            index = index,
                            languageCode = discoverLanguage.value,
                            prefetchNext = (index == pagerState.currentPage)
                        )
                    }

                    AnimatedContent(
                        targetState = vm.states[index]
                    ) { state ->
                        when(state) {
                            is State.Loading -> {
                                LoadingLayout()
                            }

                            is State.Done -> {
                                val featured = if(index == 0) state.result.firstOrNull() else null
                                val gridItems = if(featured != null) state.result.drop(1) else state.result
                                val keyOffset = if(featured != null) 1 else 0

                                LazyVerticalGrid(
                                    modifier = Modifier.fillMaxSize(),
                                    columns = GridCells.Adaptive(110.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    if(featured != null) {
                                        item(
                                            key = "featured_${featured.fetchUrl}",
                                            span = { GridItemSpan(maxLineSpan) }
                                        ) {
                                            FeaturedPodcastHeroCard(
                                                podcast = featured,
                                                onClick = {
                                                    vm.clickPodcastPreview(featured)
                                                }
                                            )
                                        }
                                    }

                                    items(
                                        count = gridItems.size,
                                        key = { "${gridItems[it].fetchUrl}_${it + keyOffset}" }
                                    ) {
                                        val item = gridItems[it]

                                        PodcastPreviewCard(
                                            podcast = item,
                                            onClick = {
                                                vm.clickPodcastPreview(item)
                                            }
                                        )
                                    }

                                    item(
                                        key = "apple_podcasts_footer",
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 8.dp, bottom = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            PoweredByApplePodcastsBadge()
                                        }
                                    }

                                    item(
                                        span = { GridItemSpan(maxLineSpan) }
                                    ) {
                                        FloatingMediaPlayerSpacer(64.dp)
                                    }
                                }
                            }

                            is State.Error -> {
                                ErrorLayout {
                                    Text(state.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    PodcastPreviewBottomSheet(
        state = vm.previewBottomSheetState,
        onOpenPodcast = {
            onClickPodcast(it.origin)
        }
    )

    if(showCountryCodeSelector.value) CountryCodeSelectorDialog(
        value = discoverCountryCode.value,
        onValueChange = {
            scope.launch {
                settingsRepository.behavior.setDiscoverCountryCode(it)
            }
        },
        onDismiss = {
            showCountryCodeSelector.value = false
        }
    )

    if(showLanguageSelector.value) {
        AlertDialog(
            onDismissRequest = {
                showLanguageSelector.value = false
            },
            title = {
                Text("Select language")
            },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp)
                ) {
                    items(PodcastLanguage.entries, key = { it.code.ifEmpty { "all" } }) { language ->
                        val selected = discoverLanguage.value == language.code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    scope.launch {
                                        settingsRepository.behavior.setDiscoverLanguage(language.code)
                                    }
                                    showLanguageSelector.value = false
                                }
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    scope.launch {
                                        settingsRepository.behavior.setDiscoverLanguage(language.code)
                                    }
                                    showLanguageSelector.value = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = language.nativeName,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontWeight = if(selected) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = if(selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if(language.nativeName != language.displayName) {
                                    Text(
                                        text = language.displayName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLanguageSelector.value = false
                    }
                ) {
                    Text(stringResource(R.string.common_done))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FeaturedPodcastHeroCard(
    podcast: PodcastPreviewModel,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(20.dp)
    val artworkShape = RoundedCornerShape(14.dp)
    val gradient = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(brush = gradient)
            .border(
                width = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = cardShape
            )
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShimmerAsyncImage(
                modifier = Modifier
                    .size(84.dp)
                    .clip(artworkShape)
                    .border(
                        width = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = artworkShape
                    ),
                model = podcast.imageUrl,
                contentDescription = podcast.title,
                contentScale = ContentScale.Crop
            )

            Spacer(Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        text = "#1 TOP CHART",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    text = podcast.title,
                    style = Typography.titleMediumEmphasized,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(2.dp))

                Text(
                    text = podcast.author,
                    style = Typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
                onClick = onClick
            ) {
                Text(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    text = "Open",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1
                )
            }
        }
    }
}