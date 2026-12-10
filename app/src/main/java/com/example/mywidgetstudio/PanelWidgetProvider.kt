package com.example.mywidgetstudio

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import org.json.JSONArray

class PanelWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }
    companion object {
        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_panel)
            val edit = Intent(context, MainActivity::class.java)
            val editPi = PendingIntent.getActivity(context, 1000 + id, edit, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widgetEdit, editPi)
            val container = R.id.widgetItems
            views.removeAllViews(container)
            val raw = context.getSharedPreferences("panel", Context.MODE_PRIVATE).getString("items", "[]") ?: "[]"
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val type = item.optString("type")
                val tile = RemoteViews(context.packageName, R.layout.widget_tile)
                val title = item.optString("title", "Элемент")
                val subtitle: String
                val symbol: String
                when (type) {
                    "note" -> { subtitle = item.optString("text"); symbol = "▤" }
                    "photo" -> { subtitle = "Нажми, чтобы открыть фото"; symbol = "▧" }
                    else -> { subtitle = "Нажми, чтобы запустить"; symbol = "◉" }
                }
                tile.setTextViewText(R.id.tileTitle, title)
                tile.setTextViewText(R.id.tileSubtitle, subtitle)
                tile.setTextViewText(R.id.tileSymbol, symbol)
                val click = when(type) {
                    "app" -> context.packageManager.getLaunchIntentForPackage(item.optString("package"))
                    "photo" -> Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(Uri.parse(item.optString("uri")), "image/*")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    else -> null
                }
                if (click != null) {
                    val pi = PendingIntent.getActivity(context, id * 100 + i, click, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                    tile.setOnClickPendingIntent(R.id.tileSymbol, pi)
                    tile.setOnClickPendingIntent(R.id.tileTitle, pi)
                    tile.setOnClickPendingIntent(R.id.tileSubtitle, pi)
                }
                views.addView(container, tile)
            }
            if (arr.length() == 0) views.setTextViewText(R.id.widgetTitle, "Мой комплект · нажми, чтобы настроить")
            manager.updateAppWidget(id, views)
        }
    }
}
