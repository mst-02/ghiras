package com.islamic.noor.data.local

import android.content.Context
import android.content.SharedPreferences
import com.islamic.noor.domain.model.DailyWirdItem
import com.islamic.noor.domain.model.WirdType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * مدير الورد اليومي الشامل (قرآن وأذكار متعددة)
 * يتيح إضافة أوراد سور، أجزاء، وأذكار مخصصة وعامة مع حفظها دائماً
 */
class WirdManager private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("ghiras_wird_prefs", Context.MODE_PRIVATE)

    private val _wirdList = MutableStateFlow<List<DailyWirdItem>>(emptyList())
    val wirdList: StateFlow<List<DailyWirdItem>> = _wirdList.asStateFlow()

    private val _activeWirdId = MutableStateFlow<String>("")
    val activeWirdId: StateFlow<String> = _activeWirdId.asStateFlow()

    init {
        loadWirds()
    }

    private fun loadWirds() {
        val rawJson = prefs.getString("saved_wird_items", null)
        val list = mutableListOf<DailyWirdItem>()
        if (!rawJson.isNullOrBlank()) {
            try {
                val array = JSONArray(rawJson)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    list.add(
                        DailyWirdItem(
                            id = obj.optString("id", java.util.UUID.randomUUID().toString()),
                            type = try {
                                WirdType.valueOf(obj.optString("type", WirdType.QURAN_SURAH.name))
                            } catch (_: Exception) {
                                WirdType.QURAN_SURAH
                            },
                            title = obj.optString("title", "ورد يومي"),
                            subtitle = obj.optString("subtitle", ""),
                            surahId = obj.optInt("surahId", 1),
                            surahName = obj.optString("surahName", "الفاتحة"),
                            startAyah = obj.optInt("startAyah", 1),
                            endAyah = obj.optInt("endAyah", 7),
                            juzNumber = obj.optInt("juzNumber", 1),
                            zekrCategory = obj.optString("zekrCategory", "أذكار عامة"),
                            zekrText = obj.optString("zekrText", ""),
                            targetCount = obj.optInt("targetCount", 33),
                            currentCount = obj.optInt("currentCount", 0),
                            isDone = obj.optBoolean("isDone", false)
                        )
                    )
                }
            } catch (_: Exception) {}
        }

        // إذا كانت القائمة فارغة، نهيئها بأوراد مباركة افتراضية
        if (list.isEmpty()) {
            list.add(
                DailyWirdItem(
                    title = "سورة البقرة (الآيات ١ - ٢٤)",
                    subtitle = "قراءة مباركة للتحصين وبركة اليوم",
                    type = WirdType.QURAN_SURAH,
                    surahId = 2,
                    surahName = "البقرة",
                    startAyah = 1,
                    endAyah = 24
                )
            )
            list.add(
                DailyWirdItem(
                    title = "أذكار الصباح والمساء والاستغفار",
                    subtitle = "تحصين النفس بالأوراد النبوية المباركة",
                    type = WirdType.AZKAR,
                    zekrCategory = "أذكار الصباح",
                    zekrText = "سُبْحَانَ اللهِ وَبِحَمْدِهِ ، سُبْحَانَ اللهِ الْعَظِيمِ",
                    targetCount = 33
                )
            )
        }

        _wirdList.value = list
        val savedActive = prefs.getString("active_wird_id", list.firstOrNull()?.id ?: "") ?: ""
        _activeWirdId.value = if (list.any { it.id == savedActive }) savedActive else (list.firstOrNull()?.id ?: "")
    }

    private fun persist() {
        try {
            val array = JSONArray()
            _wirdList.value.forEach { item ->
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.name)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("surahId", item.surahId)
                    put("surahName", item.surahName)
                    put("startAyah", item.startAyah)
                    put("endAyah", item.endAyah)
                    put("juzNumber", item.juzNumber)
                    put("zekrCategory", item.zekrCategory)
                    put("zekrText", item.zekrText)
                    put("targetCount", item.targetCount)
                    put("currentCount", item.currentCount)
                    put("isDone", item.isDone)
                }
                array.put(obj)
            }
            prefs.edit()
                .putString("saved_wird_items", array.toString())
                .putString("active_wird_id", _activeWirdId.value)
                .apply()
        } catch (_: Exception) {}
    }

    fun addWird(item: DailyWirdItem) {
        val updated = _wirdList.value + item
        _wirdList.value = updated
        _activeWirdId.value = item.id
        persist()
    }

    fun removeWird(id: String) {
        val updated = _wirdList.value.filter { it.id != id }
        _wirdList.value = updated
        if (_activeWirdId.value == id) {
            _activeWirdId.value = updated.firstOrNull()?.id ?: ""
        }
        persist()
    }

    fun setActiveWird(id: String) {
        _activeWirdId.value = id
        persist()
    }

    fun toggleWirdDone(id: String) {
        val updated = _wirdList.value.map {
            if (it.id == id) it.copy(isDone = !it.isDone) else it
        }
        _wirdList.value = updated
        persist()
    }

    fun toggleActiveWirdDone() {
        val active = getActiveWird() ?: return
        toggleWirdDone(active.id)
    }

    fun updateZekrCount(id: String, count: Int) {
        val updated = _wirdList.value.map {
            if (it.id == id) {
                val done = count >= it.targetCount
                it.copy(currentCount = count, isDone = done)
            } else it
        }
        _wirdList.value = updated
        persist()
    }

    fun getActiveWird(): DailyWirdItem? {
        val currentId = _activeWirdId.value
        return _wirdList.value.firstOrNull { it.id == currentId } ?: _wirdList.value.firstOrNull()
    }

    companion object {
        @Volatile
        private var INSTANCE: WirdManager? = null

        fun getInstance(context: Context): WirdManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: WirdManager(context).also { INSTANCE = it }
            }
        }
    }
}
