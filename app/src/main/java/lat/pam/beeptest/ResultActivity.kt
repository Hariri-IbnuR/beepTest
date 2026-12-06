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

        val id = Locale("id", "ID")
        val speed = String.format(id, "%.1f", BeepTestEngine.speedKmh(level))
        val distance = String.format(id, "%,d", BeepTestEngine.totalDistance(level, shuttle))
        val totalSec = durationMs / 1000

        binding.tvStageValue.text = level.toString()
        binding.tvShuttleValue.text = shuttle.toString()
        binding.tvCategory.text = BeepTestEngine.category(vo2, prefs.isMale)
        binding.tvVo2.text = String.format(id, "%.1f", vo2)
        binding.tvDuration.text = String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
        binding.tvSpeedDesc.text = getString(R.string.final_speed_desc, speed, distance)

        binding.btnSave.setOnClickListener {
            if (saved) return@setOnClickListener
            saved = true
            prefs.saveResult(TestResult(level, shuttle, vo2, System.currentTimeMillis()))
            Toast.makeText(this, R.string.saved_ok, Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, HistoryActivity::class.java))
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
