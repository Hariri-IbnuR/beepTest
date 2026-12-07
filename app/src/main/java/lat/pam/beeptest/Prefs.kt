package lat.pam.beeptest

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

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

    /** Format MM/dd/yyyy */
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

    fun ageYears(): Int {
        val fmt = SimpleDateFormat("MM/dd/yyyy", Locale.US)
        val born = runCatching { fmt.parse(birthDate) }.getOrNull() ?: return 20
        val b = Calendar.getInstance().apply { time = born }
        val n = Calendar.getInstance()
        var age = n.get(Calendar.YEAR) - b.get(Calendar.YEAR)
        if (n.get(Calendar.DAY_OF_YEAR) < b.get(Calendar.DAY_OF_YEAR)) age--
        return age.coerceAtLeast(1)
    }

    fun saveResult(r: TestResult) {
        val line = "${r.level}|${r.shuttle}|${r.vo2}|${r.timestamp}|${r.durationMs}"
        val old = sp.getString("history", "") ?: ""
        sp.edit().putString("history", if (old.isEmpty()) line else "$line\n$old").apply()
    }

    fun deleteResult(timestamp: Long) {
        val currentHistory = history()
        val updated = currentHistory.filterNot { it.timestamp == timestamp }
        val lines = updated.joinToString("\n") { r ->
            "${r.level}|${r.shuttle}|${r.vo2}|${r.timestamp}|${r.durationMs}"
        }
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
