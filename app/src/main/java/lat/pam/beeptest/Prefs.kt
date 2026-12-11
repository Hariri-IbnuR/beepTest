package lat.pam.beeptest

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class TestResult(
    val level: Int,
    val shuttle: Int,
    val vo2: Double,
    val timestamp: Long,
    val durationMs: Long = 0L
) {
    val id: String get() = "$timestamp-$level-$shuttle"

    fun label() = "Stage $level · Shuttle $shuttle"

    fun dateLabel(): String =
        SimpleDateFormat("d MMM yyyy", Locale("id", "ID")).format(Date(timestamp))

    fun fullDateLabel(): String =
        SimpleDateFormat("d MMMM yyyy", Locale("id", "ID")).format(Date(timestamp))

    fun totalSec(): Long =
        if (durationMs > 0) durationMs / 1000
        else {
            var sec = 0.0
            for (l in 1 until level) sec += BeepTestEngine.stageSeconds(l)
            sec += BeepTestEngine.shuttleSeconds(level) * shuttle
            sec.toLong()
        }

    fun formattedDuration(): String {
        val s = totalSec()
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
    }
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("bleep_prefs", Context.MODE_PRIVATE)

    var name: String
        get() = sp.getString("name", "") ?: ""
        set(v) = sp.edit().putString("name", v).apply()

    /** Format MM/dd/yyyy atau dd/MM/yyyy */
    var birthDate: String
        get() = sp.getString("birth", "") ?: ""
        set(v) = sp.edit().putString("birth", v).apply()

    var isMale: Boolean
        get() = sp.getBoolean("male", true)
        set(v) = sp.edit().putBoolean("male", v).apply()

    var haptic: Boolean
        get() = sp.getBoolean("haptic", true)
        set(v) = sp.edit().putBoolean("haptic", v).apply()

    var sound: Boolean
        get() = sp.getBoolean("sound", true)
        set(v) = sp.edit().putBoolean("sound", v).apply()

    var voiceGuide: Boolean
        get() = sp.getBoolean("voice_guide", true)
        set(v) = sp.edit().putBoolean("voice_guide", v).apply()

    var keepScreenOn: Boolean
        get() = sp.getBoolean("keep_on", true)
        set(v) = sp.edit().putBoolean("keep_on", v).apply()

    /** Hitung mundur awal (detik): 0 / 3 / 5 */
    var countdown: Int
        get() = sp.getInt("countdown", 3)
        set(v) = sp.edit().putInt("countdown", v).apply()

    val hasProfile: Boolean get() = name.isNotBlank() && birthDate.isNotBlank()

    /**
     * Menghitung umur dalam tahun yang dibulatkan ke integer terdekat
     * Sesuai aturan Léger et al. (1988) & Science For Sport: "age (years - rounded to the nearest integer)"
     */
    fun ageYears(): Int {
        if (birthDate.isBlank()) return 20
        val born = runCatching {
            SimpleDateFormat("MM/dd/yyyy", Locale.US).parse(birthDate)
        }.getOrNull() ?: runCatching {
            SimpleDateFormat("dd/MM/yyyy", Locale.US).parse(birthDate)
        }.getOrNull() ?: return 20

        val diffMs = System.currentTimeMillis() - born.time
        val diffYears = diffMs.toDouble() / (365.25 * 24 * 60 * 60 * 1000.0)
        return diffYears.roundToInt().coerceIn(1, 120)
    }

    fun saveResult(r: TestResult) {
        val line = "${r.level}|${r.shuttle}|${r.vo2}|${r.timestamp}|${r.durationMs}"
        val old = sp.getString("history", "") ?: ""
        sp.edit().putString("history", if (old.isEmpty()) line else "$line\n$old").apply()
    }

    fun deleteResult(timestamp: Long) {
        val newHistory = history().filter { it.timestamp != timestamp }
        val lines = newHistory.joinToString("\n") { "${it.level}|${it.shuttle}|${it.vo2}|${it.timestamp}|${it.durationMs}" }
        sp.edit().putString("history", lines).apply()
    }

    /** Terbaru di index 0 */
    fun history(): List<TestResult> =
        (sp.getString("history", "") ?: "")
            .lines()
            .filter { it.isNotBlank() }
            .mapNotNull {
                val p = it.split("|")
                if (p.size < 4) null
                else {
                    val lvl = p[0].toIntOrNull() ?: 1
                    val sht = p[1].toIntOrNull() ?: 0
                    val v = p[2].toDoubleOrNull() ?: 0.0
                    val ts = p[3].toLongOrNull() ?: System.currentTimeMillis()
                    val dur = if (p.size >= 5) p[4].toLongOrNull() ?: 0L else 0L
                    TestResult(lvl, sht, v, ts, dur)
                }
            }

    fun lastResult(): TestResult? = history().firstOrNull()

    fun bestResult(): TestResult? = history().maxByOrNull { it.vo2 }
}
