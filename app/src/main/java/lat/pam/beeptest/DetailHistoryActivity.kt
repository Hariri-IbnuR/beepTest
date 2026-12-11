package lat.pam.beeptest

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import lat.pam.beeptest.databinding.ActivityDetailHistoryBinding
import lat.pam.beeptest.databinding.ItemStageBreakdownBinding
import java.util.Locale

class DetailHistoryActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_TIMESTAMP = "extra_timestamp"
    }

    private lateinit var binding: ActivityDetailHistoryBinding
    private lateinit var prefs: Prefs
    private val idLocale = Locale("id", "ID")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()
        prefs = Prefs(this)

        binding.btnBack.setOnClickListener { finish() }

        val timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, 0L)
        val result = prefs.history().find { it.timestamp == timestamp } ?: prefs.lastResult()

        if (result == null) {
            finish()
            return
        }

        render(result)
    }

    private fun render(result: TestResult) {
        val isBest = result.id == prefs.bestResult()?.id
        binding.tvBestBadge.visibility = if (isBest) View.VISIBLE else View.GONE

        binding.tvDate.text = result.fullDateLabel()

        val totalShuttles = BeepTestEngine.totalShuttles(result.level, result.shuttle)
        binding.tvTotalShuttles.text = getString(R.string.total_shuttle_count, totalShuttles)

        binding.tvStageValue.text = result.level.toString()
        binding.tvShuttleValue.text = result.shuttle.toString()

        val category = BeepTestEngine.category(result.level, result.shuttle, prefs.isMale, prefs.ageYears())
        binding.tvCategory.text = category

        binding.tvVo2.text = String.format(idLocale, "%.1f", result.vo2)
        binding.tvDuration.text = result.formattedDuration()

        val maxSpeed = BeepTestEngine.speedKmh(result.level)
        binding.tvMaxSpeed.text = String.format(idLocale, "%.1f", maxSpeed)

        val totalDistance = BeepTestEngine.totalDistance(result.level, result.shuttle)
        binding.tvDistance.text = String.format(idLocale, "%,d", totalDistance)

        binding.tvTotalStagesBadge.text = getString(R.string.total_stages_badge, result.level)

        // Render Stage Breakdown
        binding.listStageBreakdown.removeAllViews()
        val breakdown = BeepTestEngine.getStageBreakdown(result.level, result.shuttle)

        breakdown.forEach { item ->
            val row = ItemStageBreakdownBinding.inflate(layoutInflater, binding.listStageBreakdown, false)

            row.tvStageIcon.text = "S${item.stage}"
            if (item.stage == result.level) {
                row.tvStageIcon.setBackgroundResource(R.drawable.bg_pill_blue)
                row.tvStageIcon.setTextColor(ContextCompat.getColor(this, R.color.navy))
            } else {
                row.tvStageIcon.setBackgroundResource(R.drawable.bg_pill_light)
                row.tvStageIcon.setTextColor(ContextCompat.getColor(this, R.color.deep_blue))
            }

            row.tvStageTitle.text = "Stage ${item.stage}"
            row.tvStageDetail.text = "${item.completedShuttles} / ${item.maxShuttles} Shuttle · ${String.format(idLocale, "%.1f", item.speedKmh)} km/jam"
            row.tvStageDuration.text = item.durationFormatted()

            binding.listStageBreakdown.addView(row.root)
        }

        // Action Buttons
        binding.btnExportPdf.setOnClickListener {
            Exporter.exportToPdf(this, result, prefs.name.ifBlank { "Atlet" }, prefs.isMale, prefs.ageYears())
        }

        binding.btnExportPng.setOnClickListener {
            Exporter.exportViewToPng(this, binding.root, "BleepTest_Report")
        }

        // Hapus Riwayat
        binding.btnDeleteHistory.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(R.string.delete_history_confirm_title)
                .setMessage(R.string.delete_history_confirm_msg)
                .setPositiveButton(R.string.delete) { _, _ ->
                    prefs.deleteResult(result.timestamp)
                    Toast.makeText(this, R.string.delete_ok, Toast.LENGTH_SHORT).show()
                    finish()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }
}
