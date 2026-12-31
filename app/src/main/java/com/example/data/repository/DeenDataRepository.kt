package com.example.data.repository

import android.content.Context
import com.example.data.model.AllahName
import com.example.data.model.Ayah
import com.example.data.model.DailyVerse
import com.example.data.model.DuaItem
import com.example.data.model.SurahDetail
import com.example.data.model.SurahMeta
import com.example.data.model.TasbihPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.util.Calendar
import java.util.Locale

class DeenDataRepository(private val context: Context) {

    // Memory caches for blazing fast performance
    private var cachedSurahs: List<SurahMeta>? = null
    private var cachedDuas: List<DuaItem>? = null
    private var cachedNames: List<AllahName>? = null
    private val cachedSurahDetails = mutableMapOf<Int, SurahDetail>()

    val dailyVerses = listOf(
        DailyVerse("فَاذْكُرُونِي أَذْكُرْكُمْ", "Fadhkuruunee adhkurkum", "So remember Me; I will remember you.", "Surah Al-Baqarah 2:152", "Al-Baqarah", 2, 152),
        DailyVerse("لَا تَقْنَطُوا مِن رَّحْمَةِ اللَّهِ", "Laa taqnatuu mir rahmatil laah", "Do not despair of the mercy of Allah.", "Surah Az-Zumar 39:53", "Az-Zumar", 39, 53),
        DailyVerse("إِنَّ اللَّهَ يُحِبُّ الْمُتَوَكِّلِينَ", "Innal laaha yuhibbul mutawakkileen", "Indeed, Allah loves those who rely [upon Him].", "Surah Al-Imran 3:159", "Al-Imran", 3, 159),
        DailyVerse("وَهُوَ مَعَكُمْ أَيْنَ مَا كُنتُمْ", "Wahuwa ma'akum ayna maa kuntum", "And He is with you wherever you are.", "Surah Al-Hadid 57:4", "Al-Hadid", 57, 4),
        DailyVerse("إِنَّ اللَّهَ مَعَ الَّذِينَ اتَّقَوا وَّالَّذِينَ هُم مُّحْسِنُونَ", "Innal laaha ma'alladheenat taqaw walladheena hum muhsinuun", "Indeed, Allah is with those who fear Him and those who are doers of good.", "Surah An-Nahl 16:128", "An-Nahl", 16, 128),
        DailyVerse("وَمَا كَانَ اللَّهُ مُعَذِّبَهُمْ وَهُمْ يَسْتَغْفِرُونَ", "Wamaa kaanal laahu mu'adh-dhibahum wahum yastaghfiruun", "And Allah would not punish them while they seek forgiveness.", "Surah Al-Anfal 8:33", "Al-Anfal", 8, 33),
        DailyVerse("وَالذَّاكِرِينَ اللَّهَ كَثِيرًا وَالذَّاكِرَاتِ أَعَدَّ اللَّهُ لَهُم مَّغْفِرَةً وَأَجْرًا عَظِيمًا", "Wal-dhaakireenal laaha katheeraw wal-dhaakiraati a'addal laahu lahum maghfirataw wa-ajran 'azeemaa", "...and the men who remember Allah often and the women who do so - for them Allah has prepared forgiveness and a great reward.", "Surah Al-Ahzab 33:35", "Al-Ahzab", 33, 35),
        DailyVerse("لَئِن شَكَرْتُمْ لَأَزِيدَنَّكُمْ", "La-in shakartum la-azeedannakum", "If you are grateful, I will surely increase you [in favor].", "Surah Ibrahim 14:7", "Ibrahim", 14, 7),
        DailyVerse("وَالَّذِينَ جَاهَدُوا فِينَا لَنَهْدِيَنَّهُمْ سُبُلَنَا", "Walladheena jaahaduu feenaa lanahdiyannahum subulanaa", "And those who strive for Us - We will surely guide them to Our ways.", "Surah Al-Ankabut 29:69", "Al-Ankabut", 29, 69),
        DailyVerse("وَمَن يَغْفِرُ الذُّنُوبَ إِلَّا اللَّهُ", "Waman yaghfirudh dhunuuba illal laah", "And who can forgive sins except Allah?", "Surah Al-Imran 3:135", "Al-Imran", 3, 135),
        DailyVerse("أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", "Alaa bidhikril laahi tatma'innul quluub", "Unquestionably, by the remembrance of Allah hearts are assured.", "Surah Ar-Ra'd 13:28", "Ar-Ra'd", 13, 28),
        DailyVerse("وَمَنْ يَتَّقِ اللَّهَ يَجْعَلْ لَهُ مَخْرَجًا", "Waman yattaqil laaha yaj'al lahu makhrajaa", "And whoever fears Allah - He will make for him a way out.", "Surah At-Talaq 65:2", "At-Talaq", 65, 2),
        DailyVerse("إِنَّ مَعَ الْعُسْرِ يُسْرًا", "Inna ma'al 'usri yusraa", "Indeed, with hardship [will be] ease.", "Surah Ash-Sharh 94:6", "Ash-Sharh", 94, 6),
        DailyVerse("وَقُل رَّبِّ زِدْنِي عِلْمًا", "Waqul rabbi zidnee 'ilmaa", "And say, \"My Lord, increase me in knowledge.\"", "Surah Ta-Ha 20:114", "Ta-Ha", 20, 114),
        DailyVerse("رَبَّنَا تَقَبَّلْ مِنَّا إِنَّكَ أَنتَ السَّمِيعُ الْعَلِيمُ", "Robbanaa taqabbal minnaa innaka antas samee'ul 'aleem", "Our Lord, accept [this] from us. Indeed You are the Hearing, the Knowing.", "Surah Al-Baqarah 2:127", "Al-Baqarah", 2, 127),
        DailyVerse("وَقُلِ الْحَمْدُ لِلَّهِ الَّذِي لَمْ يَتَّخِذْ وَلَدًا", "Waqulil hamdu lillaahil ladhee lam yattakhidh waladaa", "And say, \"Praise to Allah, who has not taken a son...\"", "Surah Al-Isra 17:111", "Al-Isra", 17, 111),
        DailyVerse("وَاللَّهُ يَعْلَمُ مَا فِي قُلُوبِكُمْ", "Wallahu ya'lamu maa fee quluubikum", "And Allah knows what is in your hearts.", "Surah Al-Ahzab 33:51", "Al-Ahzab", 33, 51),
        DailyVerse("فَاصْبِرْ إِنَّ وَعْدَ اللَّهِ حَقٌّ", "Fasbir inna wa'dal laahi haqqun", "So be patient. Indeed, the promise of Allah is truth.", "Surah Ar-Rum 30:60", "Ar-Rum", 30, 60),
        DailyVerse("وَإِذَا سَأَلَكَ عِبَادِي عَنِّي فَإِنِّي قَرِيبٌ", "Wa-idhaa sa-alaka 'ibaadee 'annee fa-innee qareeb", "And when My servants ask you concerning Me - indeed I am near.", "Surah Al-Baqarah 2:186", "Al-Baqarah", 2, 186),
        DailyVerse("رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً", "Robbanaa aatinaa fid dunyaa hasanatan wa-fil aakhirati hasanah", "Our Lord, give us in this world [that which is] good and in the Hereafter [that which is] good.", "Surah Al-Baqarah 2:201", "Al-Baqarah", 2, 201),
        DailyVerse("وَتَوَكَّلْ عَلَى الْحَيِّ الَّذِي لَا يَمُوتُ", "Watawakkal 'alal hayyil ladhee laa yamuut", "And rely upon the Ever-Living who does not die.", "Surah Al-Furqan 25:58", "Al-Furqan", 25, 58),
        DailyVerse("فَإِنَّ حَسْبَكَ اللَّهُ", "Fa-inna hasbakal laah", "Then indeed, Allah is sufficient for you.", "Surah Al-Anfal 8:62", "Al-Anfal", 8, 62),
        DailyVerse("وَاعْبُدْ رَبَّكَ حَتَّىٰ يَأْتِيَكَ الْيَقِينُ", "Wa'bud rabbaka hattaa ya-tiyakal yaqeen", "And worship your Lord until there comes to you the certainty.", "Surah Al-Hijr 15:99", "Al-Hijr", 15, 99),
        DailyVerse("وَقَالَ رَبُّكُمُ ادْعُونِي أَسْتَجِبْ لَكُمْ", "Waqaala rabbukum ud'uunee astajib lakum", "And your Lord says, \"Call upon Me; I will respond to you.\"", "Surah Ghafir 40:60", "Ghafir", 40, 60)
    )

    fun getTodayVerse(): DailyVerse {
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        return dailyVerses[dayOfYear % dailyVerses.size]
    }

    val tasbihPresets = listOf(
        TasbihPreset(
            id = "subhanallah",
            arabicLabel = "سُبْحَانَ اللَّهِ",
            transliteration = "SubhanAllah",
            meaning = "Glory be to Allah",
            defaultTarget = 33
        ),
        TasbihPreset(
            id = "alhamdulillah",
            arabicLabel = "الْحَمْدُ لِلَّهِ",
            transliteration = "Alhamdulillah",
            meaning = "Praise be to Allah",
            defaultTarget = 33
        ),
        TasbihPreset(
            id = "allahuakbar",
            arabicLabel = "اللَّهُ أَكْبَرُ",
            transliteration = "Allahu Akbar",
            meaning = "Allah is the Greatest",
            defaultTarget = 33
        ),
        TasbihPreset(
            id = "astaghfirullah",
            arabicLabel = "أَسْتَغْفِرُ اللَّهَ",
            transliteration = "Astaghfirullah",
            meaning = "I seek forgiveness from Allah",
            defaultTarget = 100
        ),
        TasbihPreset(
            id = "lailahaillallah",
            arabicLabel = "لَا إِلَٰهَ إِلَّا اللَّهُ",
            transliteration = "La ilaha illallah",
            meaning = "There is no deity except Allah",
            defaultTarget = 100
        ),
        TasbihPreset(
            id = "salawat",
            arabicLabel = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
            transliteration = "Allahumma Salli 'ala Muhammad",
            meaning = "Blessings upon the Prophet",
            defaultTarget = 100
        ),
        TasbihPreset(
            id = "hawqala",
            arabicLabel = "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            transliteration = "La hawla wa la quwwata illa billah",
            meaning = "There is no might nor power except with Allah",
            defaultTarget = 33
        )
    )

    suspend fun getSurahs(): List<SurahMeta> = withContext(Dispatchers.IO) {
        cachedSurahs?.let { return@withContext it }
        val jsonString = loadAsset("data/quran/surahs.json") ?: return@withContext emptyList()
        val list = mutableListOf<SurahMeta>()
        try {
            val arr = JSONArray(jsonString)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    SurahMeta(
                        number = obj.getInt("number"),
                        name = obj.getString("name"),
                        englishName = obj.getString("englishName"),
                        englishNameTranslation = obj.getString("englishNameTranslation"),
                        revelationType = obj.getString("revelationType"),
                        numberOfAyahs = obj.getInt("numberOfAyahs")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        cachedSurahs = list
        list
    }

    suspend fun getSurahDetail(surahNumber: Int): SurahDetail? = withContext(Dispatchers.IO) {
        cachedSurahDetails[surahNumber]?.let { return@withContext it }
        val jsonString = loadAsset("data/quran/surahs/$surahNumber.json") ?: return@withContext null
        try {
            val obj = JSONObject(jsonString)
            val ayahsArr = obj.getJSONArray("ayahs")
            val ayahsList = mutableListOf<Ayah>()
            for (i in 0 until ayahsArr.length()) {
                val aObj = ayahsArr.getJSONObject(i)
                ayahsList.add(
                    Ayah(
                        number = aObj.getInt("number"),
                        numberInSurah = aObj.getInt("numberInSurah"),
                        juz = aObj.optInt("juz", 1),
                        page = aObj.optInt("page", 1),
                        text = aObj.getString("text").replace("\ufeff", "").trim(),
                        translation = aObj.optString("translation", ""),
                        transliteration = aObj.optString("transliteration", "")
                    )
                )
            }
            val detail = SurahDetail(
                number = obj.getInt("number"),
                name = obj.getString("name"),
                englishName = obj.getString("englishName"),
                englishNameTranslation = obj.getString("englishNameTranslation"),
                revelationType = obj.getString("revelationType"),
                numberOfAyahs = obj.getInt("numberOfAyahs"),
                ayahs = ayahsList
            )
            cachedSurahDetails[surahNumber] = detail
            detail
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun getDuas(): List<DuaItem> = withContext(Dispatchers.IO) {
        cachedDuas?.let { return@withContext it }
        val jsonString = loadAsset("data/duas.json") ?: return@withContext emptyList()
        val list = mutableListOf<DuaItem>()
        try {
            val arr = JSONArray(jsonString)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val transRaw = obj.opt("translation")
                val translationText = when (transRaw) {
                    is JSONObject -> transRaw.optString("en", "")
                    is String -> transRaw
                    else -> ""
                }
                val tagsArr = obj.optJSONArray("tags")
                val tagsList = mutableListOf<String>()
                if (tagsArr != null) {
                    for (t in 0 until tagsArr.length()) {
                        tagsList.add(tagsArr.getString(t))
                    }
                }
                list.add(
                    DuaItem(
                        id = obj.getString("id"),
                        arabicText = obj.getString("arabic_text").replace("\ufeff", "").trim(),
                        transliteration = obj.optString("transliteration", ""),
                        translation = translationText,
                        reference = obj.optString("reference", ""),
                        category = obj.optString("category", "general"),
                        tags = tagsList,
                        repeatTarget = obj.optInt("repeat", 1)
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        cachedDuas = list
        list
    }

    suspend fun getNamesOfAllah(): List<AllahName> = withContext(Dispatchers.IO) {
        cachedNames?.let { return@withContext it }
        val jsonString = loadAsset("data/asma.json") ?: return@withContext emptyList()
        val list = mutableListOf<AllahName>()
        try {
            val arr = JSONArray(jsonString)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    AllahName(
                        id = obj.getInt("id"),
                        arabicName = obj.getString("arabic_name").trim(),
                        transliteration = obj.getString("transliteration"),
                        meaning = obj.getString("meaning"),
                        benefit = obj.optString("benefit", "")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        cachedNames = list
        list
    }

    private fun loadAsset(path: String): String? {
        return try {
            val stream: InputStream = context.assets.open(path)
            val size = stream.available()
            val buffer = ByteArray(size)
            stream.read(buffer)
            stream.close()
            String(buffer, Charsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
