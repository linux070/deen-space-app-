package com.example

import com.example.data.model.DailyVerse
import com.example.data.model.TasbihPreset
import com.example.data.util.HijriDateInfo
import com.example.data.util.IslamicDateHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun dailyVerses_isValid() {
        val verse = DailyVerse(
            arabic = "فَاذْكُرُونِي أَذْكُرْكُمْ",
            transliteration = "Fadhkuruunee adhkurkum",
            translation = "So remember Me; I will remember you.",
            reference = "Surah Al-Baqarah 2:152",
            surahName = "Al-Baqarah",
            surahNumber = 2,
            ayahNumber = 152
        )
        assertNotNull(verse.arabic)
        assertEquals(2, verse.surahNumber)
        assertEquals(152, verse.ayahNumber)
    }

    @Test
    fun tasbihPreset_targetCalculation() {
        val preset = TasbihPreset(
            id = "subhanallah",
            arabicLabel = "سُبْحَانَ اللَّهِ",
            transliteration = "SubhanAllah",
            meaning = "Glory be to Allah",
            defaultTarget = 33
        )
        assertEquals(33, preset.defaultTarget)
        assertTrue(preset.arabicLabel.isNotBlank())
    }

    @Test
    fun islamicCalendar_monthGridAndObservances() {
        val grid = IslamicDateHelper.getMonthGrid(2026, 2) // March 2026 (0-indexed month)
        assertTrue("Expected 35 or 42 cells, got ${grid.size}", grid.size == 35 || grid.size == 42)
        assertTrue("All days in month should be present", grid.count { it.isCurrentMonth } == 31)

        val ramadanStart = IslamicDateHelper.getObservance(HijriDateInfo(1, 9, "Ramadan", 1447))
        assertEquals("Start of Ramadan", ramadanStart)
        val eidAlFitr = IslamicDateHelper.getObservance(HijriDateInfo(1, 10, "Shawwal", 1447))
        assertEquals("Eid al-Fitr", eidAlFitr)
        val regularDay = IslamicDateHelper.getObservance(HijriDateInfo(5, 3, "Rabi' al-Awwal", 1447))
        assertNull(regularDay)

        val fixedCal = java.util.Calendar.getInstance().apply { set(2026, 2, 15) }
        val baseHijri = IslamicDateHelper.getTodayHijri(fixedCal, dayOffset = 0)
        val shiftedHijri = IslamicDateHelper.getTodayHijri(fixedCal, dayOffset = 1)
        assertTrue(
            "Shifted Hijri date should differ from base date",
            baseHijri.day != shiftedHijri.day || baseHijri.monthNumber != shiftedHijri.monthNumber
        )
    }
}
