package com.example.mywidgetstudio

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject

class MainActivity : Activity() {
    private lateinit var list: LinearLayout
    private val prefs by lazy { getSharedPreferences("panel", Context.MODE_PRIVATE) }
    private val items = mutableListOf<JSONObject>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        load()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 22)
            setBackgroundColor(0xFF101827.toInt())
        }
        root.addView(TextView(this).apply {
            text = "MyWidget Studio\nСобери свой комплект"
            textSize = 25f; setTextColor(0xFFF4F6FA.toInt()); gravity = Gravity.CENTER
            setPadding(0, 8, 0, 22)
        })
        root.addView(TextView(this).apply {
            text = "Стеклянная панель • мягкие плитки • свои элементы"
            textSize = 13f; setTextColor(0xFFB8C2D2.toInt()); gravity = Gravity.CENTER
            setPadding(0, 0, 0, 18)
        })
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(actionButton("+ Заметка") { addNote() }, LinearLayout.LayoutParams(0, -2, 1f))
        buttons.addView(actionButton("+ Фото") { pickPhoto() }, LinearLayout.LayoutParams(0, -2, 1f))
        buttons.addView(actionButton("+ Приложение") { addApp() }, LinearLayout.LayoutParams(0, -2, 1f))
        root.addView(buttons)
        root.addView(TextView(this).apply {
            text = "ЭЛЕМЕНТЫ КОМПЛЕКТА"; setTextColor(0xFF8F9BAD.toInt())
            textSize = 11f; setPadding(4, 22, 4, 8)
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(ScrollView(this).apply { addView(list) }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(actionButton("СОХРАНИТЬ И ОБНОВИТЬ ВИДЖЕТ") { saveAndUpdate() })
        setContentView(root)
        render()
    }

    private fun actionButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label; textSize = 11f; isAllCaps = false
        setOnClickListener { action() }
    }

    private fun addNote() {
        val input = EditText(this).apply { hint = "Текст заметки"; setTextColor(0xFF171923.toInt()) }
        AlertDialog.Builder(this).setTitle("Новая заметка").setView(input)
            .setPositiveButton("Добавить") { _, _ ->
                items.add(JSONObject().put("type","note").put("title","Заметка").put("text",input.text.toString()))
                render()
            }.setNegativeButton("Отмена", null).show()
    }

    private fun pickPhoto() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(intent, 41)
    }

    @Deprecated("Legacy result API kept for broad device compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41 && resultCode == RESULT_OK) {
            data?.data?.let { uri ->
                try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
                items.add(JSONObject().put("type","photo").put("title","Фотография").put("uri",uri.toString()))
                render()
            }
        }
    }

    private fun addApp() {
        val pm = packageManager
        val apps = pm.getInstalledApplications(0).filter { pm.getLaunchIntentForPackage(it.packageName) != null }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase() }
        val labels = apps.map { pm.getApplicationLabel(it).toString() }.toTypedArray()
        AlertDialog.Builder(this).setTitle("Выбери приложение").setItems(labels) { _, which ->
            val app = apps[which]
            items.add(JSONObject().put("type","app").put("title",labels[which]).put("package",app.packageName))
            render()
        }.setNegativeButton("Отмена", null).show()
    }

    private fun render() {
        list.removeAllViews()
        if (items.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "Пока пусто. Добавь заметку, фото или приложение."
                setTextColor(0xFFB8C2D2.toInt()); setPadding(8,18,8,18)
            })
        }
        items.forEachIndexed { index, item ->
            val kind = item.optString("type")
            val detail = when(kind) { "note" -> item.optString("text"); "photo" -> "Изображение"; else -> "Быстрый запуск" }
            val symbol = if (kind == "note") "▤" else if (kind == "photo") "▧" else "◉"
            val row = TextView(this).apply {
                text = "$symbol  ${item.optString("title")}   ·   $detail     ×"
                textSize = 14f; setTextColor(0xFFF0F3F8.toInt()); setPadding(14,15,8,15)
                setBackgroundColor(0xFF253247.toInt())
                setOnClickListener { items.removeAt(index); render() }
            }
            val lp = LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = 7
            list.addView(row, lp)
        }
    }

    private fun load() {
        val raw = prefs.getString("items", "[]") ?: "[]"
        val arr = JSONArray(raw)
        for (i in 0 until arr.length()) items.add(arr.getJSONObject(i))
    }

    private fun saveAndUpdate() {
        val arr = JSONArray()
        items.forEach { arr.put(it) }
        prefs.edit().putString("items", arr.toString()).apply()
        val manager = android.appwidget.AppWidgetManager.getInstance(this)
        val ids = manager.getAppWidgetIds(android.content.ComponentName(this, PanelWidgetProvider::class.java))
        ids.forEach { PanelWidgetProvider.update(this, manager, it) }
        Toast.makeText(this, "Комплект сохранён. Добавь виджет на рабочий стол.", Toast.LENGTH_LONG).show()
    }
}
