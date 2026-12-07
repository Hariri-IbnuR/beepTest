package lat.pam.beeptest

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import lat.pam.beeptest.databinding.ActivityResultBinding
import java.util.Locale

class ResultActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_LEVEL = "extra_level"
        const val EXTRA_SHUTTLE = "extra_shuttle"
        const val EXTRA_VO2 = "extra_vo2"
        const val EXTRA_DURATION_MS = "extra_duration_ms"
    }

    private lateinit var binding: ActivityResultBinding
    private lateinit var prefs: Prefs
    private var saved = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityResultBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()
        prefs = Prefs(this)

        val level = intent.getIntExtra(EXTRA_LEVEL, 1)
        val shuttle = intent.getIntExtra(EXTRA_SHUTTLE, 0)
        val vo2 = intent.getDoubleExtra(EXTRA_VO2, 0.0)
        val durationMs = intent.getLongExtra(EXTRA_DURATION_MS, 0L)

        val idLocale = Locale("id", "ID")
        val speedStr = String.format(idLocale, "%.1f", BeepTestEngine.speedKmh(level))
        val totalSec = durationMs / 1000

        val categoryStr = BeepTestEngine.category(level, shuttle, prefs.isMale, prefs.ageYears())

        // Dynamic encouragement message based on performance / category (Positive tone, no negative connotation!)
        val (titleMsg, subMsg) = when (categoryStr) {
            "Istimewa", "Sangat Baik", "Baik" -> {
                Pair("Kerja bagus!", "Kamu menyelesaikan sesi hari ini dengan kuat.")
            }
            "Cukup", "Rata-rata" -> {
                Pair("Kerja bagus!", "Pertahankan dan tingkatkan lagi pencapaianmu!")
            }
            "Kurang", "Kurang Sekali" -> {
                Pair("Ayo semangat!", "Terus latih ketahanan aerobikmu, kamu pasti bisa!")
            }
            else -> {
                Pair("Kerja bagus!", "Kamu menyelesaikan sesi hari ini dengan kuat.")
            }
        }

        binding.tvResultTitle.text = titleMsg
        binding.tvResultSubtitle.text = subMsg

        binding.tvStageValue.text = level.toString()
        binding.tvShuttleValue.text = shuttle.toString()
        binding.tvCategory.text = categoryStr
        binding.tvVo2.text = String.format(idLocale, "%.1f", vo2)
        binding.tvDuration.text = String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
        binding.tvSpeedDesc.text = "Maks. di Stage $level · Shuttle $shuttle"
        binding.tvSpeedValue.text = speedStr

        binding.btnSave.setOnClickListener {
            if (saved) return@setOnClickListener
            saved = true
            val now = System.currentTimeMillis()
            val newResult = TestResult(level, shuttle, vo2, now, durationMs)
            prefs.saveResult(newResult)
            Toast.makeText(this, R.string.saved_ok, Toast.LENGTH_SHORT).show()

            // Buka langsung Detail History untuk hasil ini!
            startActivity(
                Intent(this, DetailHistoryActivity::class.java)
                    .putExtra(DetailHistoryActivity.EXTRA_TIMESTAMP, now)
            )
            finish()
        }

        binding.btnRetry.setOnClickListener {
            startActivity(Intent(this, TestActivity::class.java))
            finish()
        }

        binding.btnHome.setOnClickListener { goHome() }
    }

    private fun goHome() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }
}
