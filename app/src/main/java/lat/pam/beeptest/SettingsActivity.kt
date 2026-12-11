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
        binding.switchVoiceGuide.isChecked = prefs.voiceGuide
        binding.switchKeepOn.isChecked = prefs.keepScreenOn

        binding.switchSound.setOnCheckedChangeListener { _, c -> prefs.sound = c }
        binding.switchHaptic.setOnCheckedChangeListener { _, c -> prefs.haptic = c }
        binding.switchVoiceGuide.setOnCheckedChangeListener { _, c -> prefs.voiceGuide = c }
        binding.switchKeepOn.setOnCheckedChangeListener { _, c -> prefs.keepScreenOn = c }

        // Chip hitung mundur: 0, 3, 5 dtk
        binding.chip0.setOnClickListener { setCountdown(0) }
        binding.chip3.setOnClickListener { setCountdown(3) }
        binding.chip5.setOnClickListener { setCountdown(5) }
        renderChips()
    }

    override fun onResume() {
        super.onResume()
        // Refresh data diri
        binding.tvName.text = prefs.name.ifBlank { "Fulan" }
        binding.tvAge.text =
            if (prefs.hasProfile) getString(R.string.age_value, prefs.ageYears()) else "20 tahun"
        binding.tvGender.text =
            getString(if (prefs.isMale) R.string.male else R.string.female)
    }

    private fun setCountdown(sec: Int) {
        prefs.countdown = sec
        renderChips()
    }

    private fun renderChips() {
        styleChip(binding.chip0, prefs.countdown == 0)
        styleChip(binding.chip3, prefs.countdown == 3)
        styleChip(binding.chip5, prefs.countdown == 5)
    }

    private fun styleChip(chip: TextView, selected: Boolean) {
        chip.setBackgroundResource(
            if (selected) R.drawable.bg_chip_selected else R.drawable.bg_chip_unselected
        )
        chip.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.pure_white else R.color.text_primary)
        )
    }
}
