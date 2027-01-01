package app.podiumpodcasts.podium.ui.route.settings.pane

import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.manager.DatabaseManager
import app.podiumpodcasts.podium.manager.DownloadManager
import app.podiumpodcasts.podium.ui.component.settings.SettingsListItem
import app.podiumpodcasts.podium.ui.component.settings.SettingsSliderListItem
import app.podiumpodcasts.podium.ui.component.settings.SettingsSwitchListItem
import app.podiumpodcasts.podium.ui.formatFileSize
import app.podiumpodcasts.podium.ui.helper.LocalDatabase
import app.podiumpodcasts.podium.ui.helper.LocalSettingsRepository
import app.podiumpodcasts.podium.ui.route.settings.RoamingWarningDialog
import app.podiumpodcasts.podium.ui.route.settings.SettingsPaneKey
import app.podiumpodcasts.podium.ui.vm.DeleteDownloadsAfterValues
import app.podiumpodcasts.podium.ui.vm.RoamingWarningDialogState
import app.podiumpodcasts.podium.ui.vm.SettingsViewModel
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.File

@SuppressLint("ParcelCreator")
@Serializable
class SettingsDownloadsAndStorageKey : SettingsPaneKey()

private fun calculateDirectorySize(dir: File): Long {
    if(!dir.exists()) return 0L
    if(dir.isFile) return dir.length()
    return dir.walkTopDown()
        .filter { it.isFile }
        .sumOf { it.length() }
}

private fun calculateDatabaseBytes(context: Context): Long {
    val dbFile = DatabaseManager.getDatabaseFile(context) ?: return 0L
    val walFile = File(dbFile.path + "-wal")
    val shmFile = File(dbFile.path + "-shm")
    return listOf(dbFile, walFile, shmFile)
        .filter { it.exists() }
        .sumOf { it.length() }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsDownloadsAndStoragePane(
    navigationIcon: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val db = LocalDatabase.current
    val settingsRepository = LocalSettingsRepository.current

    val vm = viewModel { SettingsViewModel(db, settingsRepository) }

    val deleteDownloadsAfterSecondsState =
        vm.repository.behavior.deleteDownloadsAfterSeconds.collectAsState(-1)
    LaunchedEffect(deleteDownloadsAfterSecondsState.value) {
        vm.updateDeleteDownloadsAfterSlider(
            deleteDownloadsAfterSecondsState.value
        )
    }

    var downloadsBytes by remember { mutableLongStateOf(0L) }
    var imageCacheBytes by remember { mutableLongStateOf(0L) }
    var databaseBytes by remember { mutableLongStateOf(0L) }
    var isClearingCache by remember { mutableStateOf(false) }

    suspend fun refreshStorageSizes() {
        val (dl, img, dbSize) = withContext(Dispatchers.IO) {
            val downloadsDir = DownloadManager.getDownloadsDirectory(context)
            val cacheDir = context.cacheDir.resolve("image_cache")
            Triple(
                calculateDirectorySize(downloadsDir),
                calculateDirectorySize(cacheDir),
                calculateDatabaseBytes(context)
            )
        }
        downloadsBytes = dl
        imageCacheBytes = img
        databaseBytes = dbSize
    }

    LaunchedEffect(Unit) {
        refreshStorageSizes()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = navigationIcon,

                title = {
                    Text(stringResource(R.string.route_settings_downloads_and_storage))
                }
            )
        }
    ) {
        val downloadMetered = vm.repository.behavior.downloadMetered.collectAsState(false)

        LazyColumn(
            Modifier
                .padding(it)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),

            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
        ) {
            item {
                SettingsSwitchListItem(
                    checked = downloadMetered.value,
                    onCheckedChange = {
                        scope.launch {
                            vm.repository.behavior.setDownloadMetered(it)
                            vm.requeueDownloads(context, db)
                        }
                    },

                    icon = {
                        Icon(
                            Icons.Rounded.SignalCellularAlt,
                            stringResource(R.string.route_settings_downloads_and_storage_allow_mobile_downloads)
                        )
                    },
                    label = stringResource(R.string.route_settings_downloads_and_storage_allow_mobile_downloads),
                    description = stringResource(R.string.route_settings_downloads_and_storage_allow_mobile_downloads_description),

                    index = 0,
                    count = 3
                )
            }

            item {
                val downloadInRoaming =
                    vm.repository.behavior.downloadInRoaming.collectAsState(false)

                SettingsSwitchListItem(
                    enabled = downloadMetered.value,

                    checked = downloadInRoaming.value,
                    onCheckedChange = {
                        if(it) {
                            vm.roamingWarningDialogState.value =
                                RoamingWarningDialogState.ShowDownload
                        } else {
                            scope.launch {
                                vm.repository.behavior.setDownloadInRoaming(false)
                                vm.requeueDownloads(context, db)
                            }
                        }
                    },

                    icon = {
                        Icon(
                            Icons.Rounded.Public,
                            stringResource(R.string.route_settings_downloads_and_storage_allow_while_roaming)
                        )
                    },
                    label = stringResource(R.string.route_settings_downloads_and_storage_allow_while_roaming),
                    description = stringResource(R.string.route_settings_downloads_and_storage_allow_while_roaming_description),
                    index = 1,
                    count = 3
                )
            }

            item {
                val applySettingsForAutoDownloads =
                    vm.repository.behavior.applySettingsForAutoDownloads.collectAsState(false)

                SettingsSwitchListItem(
                    enabled = downloadMetered.value,

                    checked = applySettingsForAutoDownloads.value,
                    onCheckedChange = {
                        scope.launch {
                            vm.repository.behavior.setApplySettingsForAutoDownloads(it)
                        }
                    },

                    icon = {
                        Icon(
                            Icons.Rounded.FileDownload,
                            stringResource(R.string.route_settings_downloads_and_storage_include_automatic_downloads)
                        )
                    },
                    label = stringResource(R.string.route_settings_downloads_and_storage_include_automatic_downloads),
                    description = stringResource(R.string.route_settings_downloads_and_storage_include_automatic_downloads_description),

                    index = 2,
                    count = 3
                )
            }

            item {
                Spacer(Modifier.height(16.dp))
            }

            item {
                val deletePlayedDownloads =
                    vm.repository.behavior.deletePlayedDownloads.collectAsState(false)

                SettingsSwitchListItem(
                    checked = deletePlayedDownloads.value,
                    onCheckedChange = {
                        scope.launch {
                            vm.repository.behavior.setDeletePlayedDownloads(it)
                        }
                    },

                    icon = {
                        Icon(
                            Icons.Rounded.CleaningServices,
                            stringResource(R.string.route_settings_downloads_and_storage_delete_played_downloads)
                        )
                    },
                    label = stringResource(R.string.route_settings_downloads_and_storage_delete_played_downloads),
                    description = stringResource(R.string.route_settings_downloads_and_storage_delete_played_downloads_description),

                    index = 0,
                    count = 2
                )
            }

            item {
                SettingsSliderListItem(
                    icon = {
                        Icon(
                            Icons.Rounded.AutoDelete,
                            stringResource(R.string.route_settings_downloads_and_storage_delete_downloads_after)
                        )
                    },
                    label = stringResource(R.string.route_settings_downloads_and_storage_delete_downloads_after),

                    value = vm.deleteDownloadsAfterSliderState.floatValue,
                    onValueChange = { vm.updateDeleteDownloadsAfterSlider(it) },
                    valueRange = 0f..(DeleteDownloadsAfterValues.entries.size - 1).toFloat(),
                    steps = DeleteDownloadsAfterValues.entries.size - 2,

                    onValueChangeFinished = {
                        scope.launch {
                            vm.repository.behavior.setDeleteDownloadsAfterSeconds(
                                vm.deleteDownloadsAfterTranslatedSliderState.value.seconds
                            )
                        }
                    },

                    supportingContent = {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Absolute.SpaceBetween
                        ) {
                            vm.deleteDownloadsAfterTranslatedSliderState.value.let { state ->
                                Text(
                                    text = stringResource(state.label)
                                )
                            }
                        }
                    },

                    index = 1,
                    count = 2
                )
            }

            item {
                Spacer(Modifier.height(16.dp))
                Text(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                    text = "Storage usage",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                SettingsListItem(
                    icon = {
                        Icon(
                            Icons.Rounded.DownloadDone,
                            contentDescription = "Downloaded episodes"
                        )
                    },
                    label = "Downloaded episodes",
                    description = formatFileSize(downloadsBytes),
                    index = 0,
                    count = 3,
                    onClick = { }
                )
            }

            item {
                SettingsListItem(
                    icon = {
                        Icon(
                            Icons.Rounded.Image,
                            contentDescription = "Image cache"
                        )
                    },
                    label = "Image cache",
                    description = formatFileSize(imageCacheBytes),
                    trailingContent = {
                        TextButton(
                            enabled = !isClearingCache && imageCacheBytes > 0L,
                            onClick = {
                                if(isClearingCache) return@TextButton
                                isClearingCache = true
                                scope.launch {
                                    try {
                                        SingletonImageLoader.get(context).memoryCache?.clear()
                                        withContext(Dispatchers.IO) {
                                            context.cacheDir.resolve("image_cache").deleteRecursively()
                                        }
                                        refreshStorageSizes()
                                    } finally {
                                        isClearingCache = false
                                    }
                                }
                            }
                        ) {
                            Text(if(isClearingCache) "Clearing…" else "Clear cache")
                        }
                    },
                    index = 1,
                    count = 3,
                    onClick = { }
                )
            }

            item {
                SettingsListItem(
                    icon = {
                        Icon(
                            Icons.Rounded.DataUsage,
                            contentDescription = "Database"
                        )
                    },
                    label = "Database",
                    description = formatFileSize(databaseBytes),
                    index = 2,
                    count = 3,
                    onClick = { }
                )
            }
        }
    }

    RoamingWarningDialog(vm)
}