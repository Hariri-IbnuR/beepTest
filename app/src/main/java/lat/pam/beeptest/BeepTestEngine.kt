package lat.pam.beeptest

/** Logika standar 20m Multistage Fitness Test (Léger). */
object BeepTestEngine {

    const val TRACK_METERS = 20.0

    /** Jumlah shuttle per level (stage) 1..21 */
    private val shuttlesPerLevel = intArrayOf(
        7, 8, 8, 9, 9, 10, 10, 11, 11, 11, 12,
        12, 13, 13, 13, 14, 14, 15, 15, 16, 16
    )

    const val MAX_LEVEL = 21

    fun shuttlesIn(level: Int): Int =
        shuttlesPerLevel[(level - 1).coerceIn(0, shuttlesPerLevel.lastIndex)]

    /** Kecepatan km/jam: level 1 = 8.0, naik 0.5 tiap level. */
    fun speedKmh(level: Int): Double = 8.0 + 0.5 * (level - 1)

    /** Durasi satu shuttle (20 m) dalam detik. */
    fun shuttleSeconds(level: Int): Double = TRACK_METERS / (speedKmh(level) / 3.6)

    /**
     * Estimasi VO2 Max (ml/kg/menit).
     * - Usia < 18 : Léger 1988 (anak/remaja)
     * - Usia >= 18: VO2max = 6 * V - 24.4
     */
    fun estimateVo2Max(level: Int, ageYears: Int): Double {
        val s = speedKmh(level)
        return if (ageYears < 18)
            31.025 + 3.238 * s - 3.248 * ageYears + 0.1536 * s * ageYears
        else
            6.0 * s - 24.4
    }
}
