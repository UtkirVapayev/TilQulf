package uz.tilqulf.app.ui

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import uz.tilqulf.app.R
import uz.tilqulf.app.core.WordOfMoment
import uz.tilqulf.app.data.WordRepository

/** Bosh ekran vidjeti: har soatda bitta soʻz (avval takrorlash kerak boʻlganlari), bosilsa ilova ochiladi. */
class WordWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val views = build(context)
        for (id in ids) manager.updateAppWidget(id, views)
    }

    companion object {
        fun build(context: Context): RemoteViews {
            val repo = WordRepository(context)
            val now = System.currentTimeMillis()
            val word = WordOfMoment.pick(repo.words, repo.states(), now, now / 3_600_000L)
            val v = RemoteViews(context.packageName, R.layout.widget_word)
            v.setTextViewText(R.id.widget_word, word?.en ?: "NowEnglish")
            v.setTextViewText(R.id.widget_translation, word?.uz ?: "")
            v.setTextViewText(R.id.widget_example, word?.exampleEn ?: "")
            val open = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            v.setOnClickPendingIntent(R.id.widget_root, open)
            return v
        }

        /** Darsdan keyin vidjetni yangilash (takrorlash roʻyxati oʻzgaradi). */
        fun refresh(context: Context) {
            try {
                val m = AppWidgetManager.getInstance(context)
                val ids = m.getAppWidgetIds(ComponentName(context, WordWidget::class.java))
                if (ids.isNotEmpty()) {
                    val views = build(context)
                    for (id in ids) m.updateAppWidget(id, views)
                }
            } catch (_: Exception) {
            }
        }
    }
}
