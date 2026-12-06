package lat.pam.beeptest

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import lat.pam.beeptest.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = Prefs(this)

        // Pertama kali: minta data diri
        if (!prefs.hasProfile) {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        binding.btnStart.setOnClickListener {
            if (!prefs.hasProfile) {
                Toast.makeText(this, "Lengkapi data diri dulu", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, ProfileActivity::class.java))
            } else {
                startActivity(Intent(this, TestActivity::class.java))
            }
        }

        binding.btnSettings.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        binding.switchHaptic.isChecked = prefs.haptic
        binding.switchHaptic.setOnCheckedChangeListener { _, checked -> prefs.haptic = checked }

        binding.bottomNav.selectedItemId = R.id.nav_test
        binding.bottomNav.setOnItemSelectedListener {
            when (it.itemId) {
                R.id.nav_history -> {
                    // TODO: buka HistoryActivity (prefs.history())
                    Toast.makeText(this, "Riwayat: ${prefs.history().size} tes", Toast.LENGTH_SHORT).show()
                    binding.bottomNav.selectedItemId = R.id.nav_test
                    false
                }
                else -> true
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val last = prefs.lastResult()
        if (last != null) {
            binding.tvLastResult.text = "Terakhir: ${last.label()}"
            binding.tvLastDate.text = last.dateLabel()
        }
    }
}
