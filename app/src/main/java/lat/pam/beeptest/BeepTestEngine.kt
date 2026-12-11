package lat.pam.beeptest

import java.util.Locale

/**
 * Logika standar 20m Multistage Fitness Test (Léger et al. 1988 & Science For Sport).
 */
object BeepTestEngine {

    const val TRACK_METERS = 20.0
    const val MAX_LEVEL = 21

    /** Jumlah shuttle per level (stage) 1..21 sesuai standar Multistage Fitness Test */
    private val shuttlesPerLevel = intArrayOf(
        7, 8, 8, 9, 9, 10, 10, 11, 11, 11, 12,
        12, 13, 13, 13, 14, 14, 15, 15, 16, 16
    )

    fun shuttlesIn(level: Int): Int =
        shuttlesPerLevel[(level - 1).coerceIn(0, shuttlesPerLevel.lastIndex)]

    /**
     * Kecepatan km/jam sesuai tabel standar:
     * Level 1 = 8.0 km/h
     * Level 2 = 9.0 km/h (+1.0 km/h)
     * Level 3..21 = naik 0.5 km/h per level
     */
    fun speedKmh(level: Int): Double =
        if (level <= 1) 8.0 else 8.0 + 0.5 * level

    /** Durasi satu shuttle (20 m) dalam detik. */
    fun shuttleSeconds(level: Int): Double = TRACK_METERS / (speedKmh(level) / 3.6)

    /** Durasi 1 stage penuh dalam detik. */
    fun stageSeconds(level: Int): Double = shuttleSeconds(level) * shuttlesIn(level)

    /** Total shuttle kumulatif yang diselesaikan. */
    fun totalShuttles(level: Int, shuttle: Int): Int {
        var count = 0
        for (l in 1 until level) count += shuttlesIn(l)
        count += shuttle
        return count
    }

    /** Total jarak (meter) yang ditempuh (total shuttle * 20m). */
    fun totalDistance(level: Int, shuttle: Int): Int {
        return totalShuttles(level, shuttle) * 20
    }

    /**
     * Estimasi VO2 Max (ml/kg/menit) ala Léger et al. (1988)
     * Berdasarkan kecepatan maksimal shuttle terakhir yang dicapai.
     */
    fun estimateVo2Max(level: Int, shuttle: Int, ageYears: Int): Double {
        if (level < 1 || shuttle < 0) return 0.0

        val currentSpeed = speedKmh(level)
        val prevSpeed = if (level > 1) speedKmh(level - 1) else 8.0
        val speedStep = currentSpeed - prevSpeed
        val maxShuttles = shuttlesIn(level)
        val shuttleFrac = if (maxShuttles > 0) (shuttle.toDouble() / maxShuttles).coerceIn(0.0, 1.0) else 0.0

        // Kecepatan akhir yang dicapai pada shuttle terakhir
        val finalSpeed = (currentSpeed - speedStep) + (speedStep * shuttleFrac)

        val vo2 = when {
            ageYears < 18 -> {
                31.025 + (3.238 * finalSpeed) - (3.248 * ageYears) + (0.1536 * finalSpeed * ageYears)
            }
            ageYears == 18 -> {
                -27.4 + (6.0 * finalSpeed)
            }
            else -> {
                -23.4 + (5.8 * finalSpeed)
            }
        }
        return vo2.coerceAtLeast(12.0)
    }

    /**
     * Kategori Kebugaran berdasarkan norma Beep Test (Sesuai tabel Beep Test Norms — Males & Females)
     */
    fun category(level: Int, shuttle: Int, isMale: Boolean, ageYears: Int): String {
        val total = totalShuttles(level, shuttle)
        fun ls(l: Int, s: Int) = totalShuttles(l, s)

        return if (isMale) {
            when {
                ageYears in 12..13 -> when {
                    total < ls(3, 3) -> "Kurang Sekali"
                    total <= ls(5, 1) -> "Kurang"
                    total <= ls(6, 4) -> "Cukup"
                    total <= ls(7, 5) -> "Rata-rata"
                    total <= ls(8, 8) -> "Baik"
                    total <= ls(10, 9) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 14..15 -> when {
                    total < ls(4, 7) -> "Kurang Sekali"
                    total <= ls(6, 1) -> "Kurang"
                    total <= ls(7, 4) -> "Cukup"
                    total <= ls(8, 9) -> "Rata-rata"
                    total <= ls(9, 8) -> "Baik"
                    total <= ls(12, 2) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 16..17 -> when {
                    total < ls(5, 1) -> "Kurang Sekali"
                    total <= ls(6, 8) -> "Kurang"
                    total <= ls(8, 2) -> "Cukup"
                    total <= ls(9, 9) -> "Rata-rata"
                    total <= ls(11, 3) -> "Baik"
                    total <= ls(13, 7) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 18..25 -> when {
                    total < ls(5, 2) -> "Kurang Sekali"
                    total <= ls(7, 1) -> "Kurang"
                    total <= ls(8, 5) -> "Cukup"
                    total <= ls(10, 1) -> "Rata-rata"
                    total <= ls(11, 5) -> "Baik"
                    total <= ls(13, 10) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 26..35 -> when {
                    total < ls(5, 2) -> "Kurang Sekali"
                    total <= ls(6, 5) -> "Kurang"
                    total <= ls(7, 9) -> "Cukup"
                    total <= ls(8, 9) -> "Rata-rata"
                    total <= ls(10, 6) -> "Baik"
                    total <= ls(12, 9) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 36..45 -> when {
                    total < ls(3, 8) -> "Kurang Sekali"
                    total <= ls(5, 3) -> "Kurang"
                    total <= ls(6, 4) -> "Cukup"
                    total <= ls(7, 7) -> "Rata-rata"
                    total <= ls(8, 9) -> "Baik"
                    total <= ls(11, 3) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 46..55 -> when {
                    total < ls(3, 6) -> "Kurang Sekali"
                    total <= ls(4, 6) -> "Kurang"
                    total <= ls(5, 5) -> "Cukup"
                    total <= ls(6, 6) -> "Rata-rata"
                    total <= ls(7, 7) -> "Baik"
                    total <= ls(9, 5) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 56..65 -> when {
                    total < ls(2, 7) -> "Kurang Sekali"
                    total <= ls(3, 6) -> "Kurang"
                    total <= ls(4, 8) -> "Cukup"
                    total <= ls(5, 6) -> "Rata-rata"
                    total <= ls(6, 8) -> "Baik"
                    total <= ls(8, 4) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                else -> when { // Over 65
                    total < ls(2, 2) -> "Kurang Sekali"
                    total <= ls(2, 5) -> "Kurang"
                    total <= ls(3, 7) -> "Cukup"
                    total <= ls(4, 8) -> "Rata-rata"
                    total <= ls(6, 1) -> "Baik"
                    total <= ls(7, 2) -> "Sangat Baik"
                    else -> "Istimewa"
                }
            }
        } else {
            when {
                ageYears in 12..13 -> when {
                    total < ls(2, 6) -> "Kurang Sekali"
                    total <= ls(3, 5) -> "Kurang"
                    total <= ls(5, 1) -> "Cukup"
                    total <= ls(6, 1) -> "Rata-rata"
                    total <= ls(7, 4) -> "Baik"
                    total <= ls(9, 3) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 14..15 -> when {
                    total < ls(3, 3) -> "Kurang Sekali"
                    total <= ls(5, 2) -> "Kurang"
                    total <= ls(6, 4) -> "Cukup"
                    total <= ls(7, 5) -> "Rata-rata"
                    total <= ls(8, 7) -> "Baik"
                    total <= ls(10, 7) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 16..17 -> when {
                    total < ls(4, 2) -> "Kurang Sekali"
                    total <= ls(5, 6) -> "Kurang"
                    total <= ls(7, 1) -> "Cukup"
                    total <= ls(8, 4) -> "Rata-rata"
                    total <= ls(9, 7) -> "Baik"
                    total <= ls(11, 10) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 18..25 -> when {
                    total < ls(4, 5) -> "Kurang Sekali"
                    total <= ls(5, 7) -> "Kurang"
                    total <= ls(7, 2) -> "Cukup"
                    total <= ls(8, 6) -> "Rata-rata"
                    total <= ls(10, 1) -> "Baik"
                    total <= ls(12, 7) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 26..35 -> when {
                    total < ls(3, 8) -> "Kurang Sekali"
                    total <= ls(5, 2) -> "Kurang"
                    total <= ls(6, 5) -> "Cukup"
                    total <= ls(7, 7) -> "Rata-rata"
                    total <= ls(9, 4) -> "Baik"
                    total <= ls(11, 5) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 36..45 -> when {
                    total < ls(2, 7) -> "Kurang Sekali"
                    total <= ls(3, 7) -> "Kurang"
                    total <= ls(5, 3) -> "Cukup"
                    total <= ls(6, 2) -> "Rata-rata"
                    total <= ls(7, 4) -> "Baik"
                    total <= ls(9, 5) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 46..55 -> when {
                    total < ls(2, 5) -> "Kurang Sekali"
                    total <= ls(3, 5) -> "Kurang"
                    total <= ls(4, 4) -> "Cukup"
                    total <= ls(5, 3) -> "Rata-rata"
                    total <= ls(6, 2) -> "Baik"
                    total <= ls(8, 1) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                ageYears in 56..65 -> when {
                    total < ls(2, 2) -> "Kurang Sekali"
                    total <= ls(2, 6) -> "Kurang"
                    total <= ls(3, 5) -> "Cukup"
                    total <= ls(4, 4) -> "Rata-rata"
                    total <= ls(5, 6) -> "Baik"
                    total <= ls(7, 2) -> "Sangat Baik"
                    else -> "Istimewa"
                }
                else -> when { // Over 65
                    total < ls(1, 5) -> "Kurang Sekali"
                    total <= ls(2, 1) -> "Kurang"
                    total <= ls(2, 6) -> "Cukup"
                    total <= ls(3, 4) -> "Rata-rata"
                    total <= ls(4, 3) -> "Baik"
                    total <= ls(5, 7) -> "Sangat Baik"
                    else -> "Istimewa"
                }
            }
        }
    }

    /** Overload untuk backward compatibility jika hanya ada vo2 */
    fun category(vo2: Double, isMale: Boolean): String {
        val v = if (isMale) vo2 else vo2 + 5.0
        return when {
            v < 31.0 -> "Kurang Sekali"
            v < 35.0 -> "Kurang"
            v < 38.0 -> "Cukup"
            v < 45.0 -> "Baik"
            v < 52.0 -> "Sangat Baik"
            else -> "Istimewa"
        }
    }

    data class StageDetail(
        val stage: Int,
        val completedShuttles: Int,
        val maxShuttles: Int,
        val speedKmh: Double,
        val durationSec: Int
    ) {
        fun durationFormatted(): String {
            val m = durationSec / 60
            val s = durationSec % 60
            return String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    /** Menghasilkan rincian tiap stage 1..level */
    fun getStageBreakdown(level: Int, shuttle: Int): List<StageDetail> {
        val list = mutableListOf<StageDetail>()
        for (l in 1..level) {
            val maxS = shuttlesIn(l)
            val doneS = if (l < level) maxS else shuttle
            val durationSec = (shuttleSeconds(l) * doneS).toInt()
            list.add(
                StageDetail(
                    stage = l,
                    completedShuttles = doneS,
                    maxShuttles = maxS,
                    speedKmh = speedKmh(l),
                    durationSec = durationSec
                )
            )
        }
        return list
    }
}
