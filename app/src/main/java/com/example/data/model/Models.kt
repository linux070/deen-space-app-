package com.example.data.model

data class SurahMeta(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val revelationType: String,
    val numberOfAyahs: Int
)

data class Ayah(
    val number: Int,
    val numberInSurah: Int,
    val juz: Int,
    val page: Int,
    val text: String,
    val translation: String,
    val transliteration: String
)

data class SurahDetail(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val revelationType: String,
    val numberOfAyahs: Int,
    val ayahs: List<Ayah>
)

data class DuaItem(
    val id: String,
    val arabicText: String,
    val transliteration: String,
    val translation: String,
    val reference: String,
    val category: String,
    val tags: List<String>,
    val repeatTarget: Int = 1
)

data class AllahName(
    val id: Int,
    val arabicName: String,
    val transliteration: String,
    val meaning: String,
    val benefit: String
)

data class TasbihPreset(
    val id: String,
    val arabicLabel: String,
    val transliteration: String,
    val meaning: String,
    val defaultTarget: Int,
    val isCustom: Boolean = false
)

data class BookmarkedAyah(
    val surahNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val arabicText: String,
    val translation: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class LastReadSurah(
    val surahNumber: Int,
    val englishName: String,
    val arabicName: String,
    val numberOfAyahs: Int,
    val lastAyah: Int = 1,
    val lastPage: Int = 0,
    val totalPages: Int = 0
)

data class DailyVerse(
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val reference: String,
    val surahName: String,
    val surahNumber: Int,
    val ayahNumber: Int
)
