package app.podiumpodcasts.podium.background.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.KeyEvent
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import app.podiumpodcasts.podium.AppActivity
import app.podiumpodcasts.podium.R
import app.podiumpodcasts.podium.background.PlaybackService

class PodiumWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_UPDATE -> {
                cacheExtrasIfPresent(context, intent)
                updateAllWidgets(context)
            }

            ACTION_WIDGET_PLAY_PAUSE -> {
                sendPlayPauseToService(context)
            }
        }
    }

    private fun cacheExtrasIfPresent(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        var changed = false

        if (intent.hasExtra(EXTRA_TITLE)) {
            editor.putString(KEY_TITLE, intent.getStringExtra(EXTRA_TITLE).orEmpty())
            changed = true
        }
        if (intent.hasExtra(EXTRA_SUBTITLE)) {
            editor.putString(KEY_SUBTITLE, intent.getStringExtra(EXTRA_SUBTITLE).orEmpty())
            changed = true
        }
        if (intent.hasExtra(EXTRA_IS_PLAYING)) {
            editor.putBoolean(KEY_IS_PLAYING, intent.getBooleanExtra(EXTRA_IS_PLAYING, false))
            changed = true
        }

        if (changed) {
            editor.apply()
        }
    }

    private fun sendPlayPauseToService(context: Context) {
        val actions = intArrayOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)
        for (action in actions) {
            val serviceIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
                setClass(context, PlaybackService::class.java)
                putExtra(
                    Intent.EXTRA_KEY_EVENT,
                    KeyEvent(action, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                )
            }
            try {
                context.startService(serviceIntent)
            } catch (_: IllegalStateException) {
                ContextCompat.startForegroundService(context, serviceIntent)
            }
        }
    }

    private fun updateAllWidgets(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val componentName = ComponentName(context, PodiumWidgetProvider::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(componentName)
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    private fun updateWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cachedTitle = prefs.getString(KEY_TITLE, null)
        val cachedSubtitle = prefs.getString(KEY_SUBTITLE, null)
        val isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false)

        val title = if (cachedTitle.isNullOrBlank()) {
            DEFAULT_TITLE
        } else {
            cachedTitle
        }
        val subtitle = if (cachedSubtitle.isNullOrBlank()) {
            context.getString(R.string.widget_podium_default_subtitle)
        } else {
            cachedSubtitle
        }

        val openAppIntent = Intent(context, AppActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val playPauseIntent = Intent(context, PodiumWidgetProvider::class.java).apply {
            action = ACTION_WIDGET_PLAY_PAUSE
        }
        val playPausePendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            playPauseIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val views = RemoteViews(context.packageName, R.layout.widget_podium).apply {
            setTextViewText(R.id.widget_title, title)
            setTextViewText(R.id.widget_subtitle, subtitle)
            setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) {
                    android.R.drawable.ic_media_pause
                } else {
                    android.R.drawable.ic_media_play
                }
            )
            setContentDescription(
                R.id.widget_play_pause,
                context.getString(
                    if (isPlaying) R.string.common_action_pause else R.string.common_action_play
                )
            )
            setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)
            setOnClickPendingIntent(R.id.widget_play_pause, playPausePendingIntent)
        }

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    companion object {
        const val ACTION_WIDGET_UPDATE = "app.podiumpodcasts.podium.WIDGET_UPDATE"
        const val ACTION_WIDGET_PLAY_PAUSE = "app.podiumpodcasts.podium.WIDGET_PLAY_PAUSE"

        const val EXTRA_TITLE = "title"
        const val EXTRA_SUBTITLE = "subtitle"
        const val EXTRA_IS_PLAYING = "isPlaying"

        private const val DEFAULT_TITLE = "AuraPod"
        private const val PREFS_NAME = "podium_widget"
        private const val KEY_TITLE = "title"
        private const val KEY_SUBTITLE = "subtitle"
        private const val KEY_IS_PLAYING = "isPlaying"
    }
}
