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
    private val id = Locale("id", "ID")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()
        prefs = Prefs(this)

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        binding.bottomNav.selectedItemId = R.id.nav_history
        binding.bottomNav.setOnItemSelectedListener {
            if (it.itemId == R.id.nav_test) {
                finish()      // kembali ke MainActivity (tab Tes)
                true
            } else true
        }
    }

    override fun onResume() {
        super.onResume()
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
            binding.chart.setData(emptyList(), emptyList())
            return
        }
        binding.tvEmpty.visibility = View.GONE

        // Grafik: maksimal 5 tes terakhir (kiri = lama, kanan = baru)
        val chartItems = list.take(5).reversed()
        val dayFmt = SimpleDateFormat("d MMM", id)
        binding.chart.setData(
            chartItems.map { stageValue(it) },
            chartItems.map { dayFmt.format(Date(it.timestamp)) }
        )

        // Pill selisih stage dibanding tes sebelumnya
        if (list.size >= 2) {
            val d = list[0].level - list[1].level
            binding.tvDelta.text = if (d >= 0) "+$d stage" else "$d stage"
            binding.tvDelta.visibility = View.VISIBLE
        } else {
            binding.tvDelta.visibility = View.GONE
        }

        val monthFmt = SimpleDateFormat("MMM", id)
        val dayOnly = SimpleDateFormat("d", id)
        val full = SimpleDateFormat("d MMM yyyy · HH:mm", id)

        list.forEachIndexed { index, r ->
            val item = ItemHistoryBinding.inflate(layoutInflater, binding.listContainer, false)
            val date = Date(r.timestamp)
            item.tvDay.text = dayOnly.format(date)
            item.tvMonth.text = monthFmt.format(date).uppercase(id)
            item.tvVo2.text = getString(R.string.history_vo2, String.format(id, "%.1f", r.vo2))
            item.tvTitle.text = getString(R.string.history_stage, r.level, r.shuttle)
            item.tvTime.text = full.format(date)
            item.tvBadge.visibility = if (index == 0) View.VISIBLE else View.GONE
            binding.listContainer.addView(item.root)
        }
    }
}
