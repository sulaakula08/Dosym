package kz.dosym.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kz.dosym.MainActivity
import kz.dosym.R

/**
 * Home-screen widget: a "Досым" button that opens the app straight to voice capture.
 * (Phase D will route the tap directly into the voice flow.)
 */
class DosymWidgetReceiver : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) {
            val openApp = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).apply {
                    putExtra(EXTRA_LAUNCH_VOICE, true)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val views = RemoteViews(context.packageName, R.layout.widget_dosym).apply {
                setOnClickPendingIntent(R.id.widget_root, openApp)
            }
            manager.updateAppWidget(id, views)
        }
    }

    companion object {
        const val EXTRA_LAUNCH_VOICE = "launch_voice"
    }
}
