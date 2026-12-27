package com.moosich.player.playback.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.moosich.player.MainActivity
import com.moosich.player.MoosicHApplication
import com.moosich.player.R
import com.moosich.player.model.Track
import com.moosich.player.playback.app.PlaybackRepositoryImpl
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal data class WidgetState(val track: Track?, val playing: Boolean, val hasNext: Boolean)

class PlaybackWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        handle(context, null)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TOGGLE, NEXT -> handle(context, intent.action)
            else -> super.onReceive(context, intent)
        }
    }

    private fun handle(context: Context, action: String?) {
        val app = context.applicationContext as MoosicHApplication
        val pending = goAsync()
        app.audio.withWidget {
            try {
                withTimeout(8000) {
                    if (action == null) {
                        val saved = app.audio.load()
                        val track = saved.tracks.getOrNull(saved.state.index)
                        val fallback = WidgetState(track, false, saved.state.index < saved.tracks.lastIndex)
                        render(app, app.audio.widget.value ?: fallback)
                    } else withContext(Dispatchers.Main.immediate) {
                        val controller = PlaybackRepositoryImpl(app)
                        try {
                            controller.connect()
                            val before = controller.state.first { it.currentTrack != null }
                            when {
                                action == NEXT -> controller.skipToNext()
                                before.isPlaying -> controller.pause()
                                else -> controller.resume()
                            }
                            // Keep the service bound until it observes the controller command.
                            withTimeoutOrNull(3500) {
                                app.audio.widget.filterNotNull().first {
                                    it.playing != before.isPlaying || it.track != before.currentTrack
                                }
                            }
                        } finally { controller.release() }
                    }
                }
            } catch (_: Exception) {
                app.audio.error.value = "Couldn’t update the home screen player."
            } finally { pending.finish() }
        }
    }

    internal companion object {
        private const val TOGGLE = "com.moosich.player.widget.TOGGLE"
        private const val NEXT = "com.moosich.player.widget.NEXT"
        private const val FLAGS = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

        suspend fun render(app: MoosicHApplication, state: WidgetState) {
            val manager = AppWidgetManager.getInstance(app) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(app, PlaybackWidget::class.java))
            if (ids.isEmpty()) return
            val track = state.track
            val artwork = track?.let { app.artwork.load(it, 144).image }
            currentCoroutineContext().ensureActive()
            manager.updateAppWidget(ids, views(app, state, artwork))
        }

        internal fun views(app: Context, state: WidgetState, artwork: android.graphics.Bitmap?): RemoteViews {
            val track = state.track
            val open = Intent(app, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (track != null) open.action = "com.moosich.player.OPEN_PLAYER"
            fun command(action: String) = PendingIntent.getBroadcast(
                app, 0, Intent(app, PlaybackWidget::class.java).setAction(action), FLAGS
            )
            return RemoteViews(app.packageName, R.layout.playback_widget).apply {
                setOnClickPendingIntent(R.id.widget_open, PendingIntent.getActivity(app, 0, open, FLAGS))
                setTextViewText(R.id.widget_title, track?.title ?: app.getString(R.string.app_name))
                setTextViewText(R.id.widget_artist, when {
                    track == null -> app.getString(R.string.no_track)
                    else -> track.artist ?: app.getString(R.string.unknown_artist)
                })
                if (artwork != null) setImageViewBitmap(R.id.widget_artwork, artwork)
                else setImageViewResource(R.id.widget_artwork, R.drawable.ic_launcher)
                setViewVisibility(R.id.widget_toggle, if (track != null) View.VISIBLE else View.GONE)
                setViewVisibility(R.id.widget_next, if (track != null && state.hasNext) View.VISIBLE else View.GONE)
                setImageViewResource(R.id.widget_toggle,
                    if (state.playing) R.drawable.ic_widget_pause else R.drawable.ic_widget_play)
                setContentDescription(R.id.widget_toggle,
                    app.getString(if (state.playing) R.string.widget_pause else R.string.widget_play))
                setOnClickPendingIntent(R.id.widget_toggle, command(TOGGLE))
                setOnClickPendingIntent(R.id.widget_next, command(NEXT))
            }
        }
    }
}
