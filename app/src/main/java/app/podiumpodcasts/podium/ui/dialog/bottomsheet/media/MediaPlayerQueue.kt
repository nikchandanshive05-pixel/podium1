package app.podiumpodcasts.podium.ui.dialog.bottomsheet.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ClearAll
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.podiumpodcasts.podium.ui.component.common.SwitchableDynamicMaterialExpressiveTheme
import app.podiumpodcasts.podium.ui.component.media.MediaItemListItem
import app.podiumpodcasts.podium.ui.helper.LocalSettingsRepository
import app.podiumpodcasts.podium.ui.theme.Typography
import app.podiumpodcasts.podium.ui.vm.MediaPlayerViewModel
import app.podiumpodcasts.podium.utils.getEpisodeId
import app.podiumpodcasts.podium.utils.getOrigin
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MediaPlayerQueueBottomSheet(
    onOpenEpisode: (
        origin: String,
        id: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()

    val settingsRepository = LocalSettingsRepository.current
    val vm = viewModel<MediaPlayerViewModel>()

    val enableArtworkColors = settingsRepository.appearance.enableArtworkColors.collectAsState(true)

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    LaunchedEffect(vm.queue.size) {
        if(vm.queue.isNotEmpty()) return@LaunchedEffect

        sheetState.hide()
        onDismiss()
    }

    SwitchableDynamicMaterialExpressiveTheme(
        enable = enableArtworkColors.value,
        seedColor = Color(vm.metadataImageSeedColor ?: 1)
    ) {
        ModalBottomSheet(
            sheetState = sheetState,
            onDismissRequest = onDismiss
        ) {
            val itemKeys = run {
                val counts = HashMap<String, Int>()
                vm.queueItems.mapIndexed { i, mediaItem ->
                    val base = mediaItem.mediaId.ifEmpty { vm.queue.getOrNull(i) ?: "item" }
                    val occurrence = counts.getOrDefault(base, 0)
                    counts[base] = occurrence + 1
                    "${base}_$occurrence"
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
                contentPadding = PaddingValues(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Next up",
                            style = Typography.headlineMedium
                        )

                        if(vm.queue.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    vm.clearQueue()
                                }
                            ) {
                                Icon(
                                    modifier = Modifier.size(18.dp),
                                    imageVector = Icons.Rounded.ClearAll,
                                    contentDescription = null
                                )

                                Spacer(Modifier.width(6.dp))

                                Text(text = "Clear queue")
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(16.dp))
                }

                items(
                    count = vm.queueItems.size,
                    key = { index ->
                        itemKeys[index]
                    }
                ) { queueIndexIndex ->
                    val mediaItem = vm.queueItems[queueIndexIndex]

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MediaItemListItem(
                            modifier = Modifier.weight(1f),
                            mediaItem = mediaItem,
                            index = queueIndexIndex,
                            count = vm.queueItems.size,
                            onClick = {
                                scope.launch {
                                    sheetState.hide()
                                    onDismiss()
                                    onOpenEpisode(
                                        mediaItem.getOrigin(),
                                        mediaItem.getEpisodeId()
                                    )
                                }
                            }
                        )

                        if(vm.queueItems.size > 1) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                IconButton(
                                    modifier = Modifier.size(32.dp),
                                    enabled = queueIndexIndex > 0,
                                    onClick = {
                                        vm.moveQueueItem(queueIndexIndex, queueIndexIndex - 1)
                                    }
                                ) {
                                    Icon(
                                        modifier = Modifier.size(20.dp),
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "Move up"
                                    )
                                }

                                IconButton(
                                    modifier = Modifier.size(32.dp),
                                    enabled = queueIndexIndex < vm.queueItems.lastIndex,
                                    onClick = {
                                        vm.moveQueueItem(queueIndexIndex, queueIndexIndex + 1)
                                    }
                                ) {
                                    Icon(
                                        modifier = Modifier.size(20.dp),
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Move down"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}