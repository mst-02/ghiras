package com.islamic.noor.domain.model

enum class WirdType {
    QURAN_SURAH, // سورة مع نطاق آيات (من كذا إلى كذا)
    QURAN_JUZ,   // جزء من القرآن (١ إلى ٣٠)
    AZKAR        // ذكر مع عدد تكرار
}

data class DailyWirdItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val type: WirdType = WirdType.QURAN_SURAH,
    val title: String,
    val subtitle: String = "",
    // Quran fields
    val surahId: Int = 1,
    val surahName: String = "الفاتحة",
    val startAyah: Int = 1,
    val endAyah: Int = 7,
    val juzNumber: Int = 1,
    // Azkar fields
    val zekrCategory: String = "أذكار الصباح",
    val zekrText: String = "",
    val targetCount: Int = 33,
    var currentCount: Int = 0,
    var isDone: Boolean = false
)
