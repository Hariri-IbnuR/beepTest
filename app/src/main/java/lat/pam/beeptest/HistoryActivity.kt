package lat.pam.beeptest

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import lat.pam.beeptest.databinding.ActivityHistoryBinding
import lat.pam.beeptest.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var prefs: Prefs
    private val idLocale = Locale("id", "ID")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()
        prefs = Prefs(this)

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.cardChart.setOnLongClickListener {
            Exporter.exportViewToPng(this, binding.cardChart, "BleepTest_Chart")
            true
        }

        binding.bottomNav.selectedItemId = R.id.nav_history
        binding.bottomNav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.nav_test -> {
                    finish()
                    @Suppress("DEPRECATION")
                    overridePendingTransition(0, 0)
                    false
                }
                else -> true
            }
        }
    }

    override fun onResume() {
        super.onResume()
        binding.bottomNav.selectedItemId = R.id.nav_history
        render()
    }

    private fun stageValue(r: TestResult): Float =
        r.level + r.shuttle.toFloat() / (BeepTestEngine.shuttlesIn(r.level) + 1)

    private fun render() {
        val list = prefs.history()          // terbaru di index 0
        binding.listContainer.removeAllViews()

        if (list.isEmpty()) {
            binding.tvEmpty.visibility = View.VISIBLE
            binding.tvDelta.visibility = View.GONE
            binding.sectionHeader.visibility = View.GONE
            binding.chart.setData(emptyList(), emptyList())
            return
        }
        binding.tvEmpty.visibility = View.GONE
        binding.sectionHeader.visibility = View.VISIBLE
        binding.tvTotalTestsCount.text = getString(R.string.total_tests_count, list.size)

        // Grafik: maksimal 5 tes terakhir (kiri = lama, kanan = baru)
        val chartItems = list.take(5).reversed()
        val dayFmt = SimpleDateFormat("d MMM", idLocale)
        binding.chart.setData(
            chartItems.map { stageValue(it) },
            chartItems.map { dayFmt.format(Date(it.timestamp)) }
        )

        // Pill selisih stage dibanding tes sebelumnya
        if (list.size >= 2) {
            val d = stageValue(list[0]) - stageValue(list[1])
            binding.tvDelta.text = if (d >= 0) String.format(idLocale, "+%.1f stage", d) else String.format(idLocale, "%.1f stage", d)
            binding.tvDelta.visibility = View.VISIBLE
        } else {
            binding.tvDelta.visibility = View.GONE
        }

        val monthFmt = SimpleDateFormat("MMM", idLocale)
        val dayFmt2 = SimpleDateFormat("d", idLocale)
        val bestResult = prefs.bestResult()

        list.forEach { r ->
            val item = ItemHistoryBinding.inflate(layoutInflater, binding.listContainer, false)
            val date = Date(r.timestamp)
            item.tvDay.text = dayFmt2.format(date)
            item.tvMonth.text = monthFmt.format(date).uppercase(idLocale)
            item.tvTitle.text = getString(R.string.history_stage, r.level, r.shuttle)
            item.tvSubtitle.text = "${r.formattedDuration()} menit · VO2 Max ${String.format(idLocale, "%.1f", r.vo2)}"

            val isBest = bestResult != null && r.id == bestResult.id
            if (isBest) {
                item.tvBadge.visibility = View.VISIBLE
                item.tvBadge.text = getString(R.string.best_badge)
            } else {
                item.tvBadge.visibility = View.GONE
            }

            // TAP item -> Buka Detail History!
            item.root.setOnClickListener {
                startActivity(
                    Intent(this, DetailHistoryActivity::class.java)
                        .putExtra(DetailHistoryActivity.EXTRA_TIMESTAMP, r.timestamp)
                )
            }

            binding.listContainer.addView(item.root)
        }
    }
}
