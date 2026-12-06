package lat.pam.beeptest

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import lat.pam.beeptest.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var prefs: Prefs

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()
        prefs = Prefs(this)

        binding.btnBack.setOnClickListener { finish() }
        binding.tvEditProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        // Switch
        binding.switchSound.isChecked = prefs.sound
        binding.switchHaptic.isChecked = prefs.haptic
        binding.switchKeepOn.isChecked = prefs.keepScreenOn
        binding.switchSound.setOnCheckedChangeListener { _, c -> prefs.sound = c }
        binding.switchHaptic.setOnCheckedChangeListener { _, c -> prefs.haptic = c }
        binding.switchKeepOn.setOnCheckedChangeListener { _, c -> prefs.keepScreenOn = c }

        // Chip hitung mundur
        binding.chip3.setOnClickListener { setCountdown(3) }
        binding.chip5.setOnClickListener { setCountdown(5) }
        binding.chip10.setOnClickListener { setCountdown(10) }
        renderChips()
    }

    override fun onResume() {
        super.onResume()
        // refresh data diri (bisa berubah setelah kembali dari ProfileActivity)
        binding.tvName.text = prefs.name.ifBlank { "-" }
        binding.tvAge.text =
            if (prefs.hasProfile) getString(R.string.age_value, prefs.ageYears()) else "-"
        binding.tvGender.text =
            getString(if (prefs.isMale) R.string.male else R.string.female)
    }

    private fun setCountdown(sec: Int) {
        prefs.countdown = sec
        renderChips()
    }

    private fun renderChips() {
        styleChip(binding.chip3, prefs.countdown == 3)
        styleChip(binding.chip5, prefs.countdown == 5)
        styleChip(binding.chip10, prefs.countdown == 10)
    }

    private fun styleChip(chip: TextView, selected: Boolean) {
        chip.setBackgroundResource(
            if (selected) R.drawable.bg_chip_selected else R.drawable.bg_chip_unselected
        )
        chip.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.surface else R.color.text_primary)
        )
    }
}
