package app.podiumpodcasts.podium

import android.app.Application
import android.content.Context
import app.podiumpodcasts.podium.api.NetworkClient
import app.podiumpodcasts.podium.background.worker.NightlyWorker
import app.podiumpodcasts.podium.background.worker.PeriodicPodcastUpdateWorker
import app.podiumpodcasts.podium.background.worker.sync.PartialSynchronizationWorker
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import coil3.util.DebugLogger
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class App : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()

        val settingsRepository = SettingsRepository(this)

        MainScope().launch {
            if(settingsRepository.sync.enable.first()) {
                PartialSynchronizationWorker.schedule(
                    context = this@App
                )

                PartialSynchronizationWorker.enqueue(
                    context = this@App
                )
            }

            PeriodicPodcastUpdateWorker.enqueueWorker(
                context = this@App,
                settingsRepository = settingsRepository,
                replace = false
            )
        }

        NightlyWorker.scheduleNightlyWork(this)
    }

    override fun newImageLoader(context: Context): ImageLoader {
        return ImageLoader.Builder(context)
            .components {
                add(KtorNetworkFetcherFactory(httpClient = { NetworkClient.baseKtorClient }))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .strongReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(128L * 1024L * 1024L)
                    .build()
            }
            .crossfade(120)
            .apply {
                if(BuildConfig.DEBUG) {
                    logger(DebugLogger())
                }
            }
            .build()
    }
}