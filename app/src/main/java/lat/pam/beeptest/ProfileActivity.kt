package lat.pam.beeptest

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import lat.pam.beeptest.databinding.ActivityProfileBinding
import java.util.Calendar

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var prefs: Prefs
    private var isMale = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = Prefs(this)

        // Isi data yang sudah tersimpan
        binding.etName.setText(prefs.name)
        binding.etBirth.setText(prefs.birthDate)
        isMale = prefs.isMale
        renderGender()

        binding.etBirth.setOnClickListener { showDatePicker() }
        binding.btnMale.setOnClickListener { isMale = true; renderGender() }
        binding.btnFemale.setOnClickListener { isMale = false; renderGender() }

        binding.btnSave.setOnClickListener { save() }
    }

    private fun renderGender() {
        binding.btnMale.setBackgroundResource(
            if (isMale) R.drawable.bg_gender_selected else R.drawable.bg_gender_unselected
        )
        binding.btnFemale.setBackgroundResource(
            if (!isMale) R.drawable.bg_gender_selected else R.drawable.bg_gender_unselected
        )
    }

    private fun showDatePicker() {
        val c = Calendar.getInstance().apply { add(Calendar.YEAR, -20) }
        DatePickerDialog(this, { _, y, m, d ->
            binding.etBirth.setText(String.format("%02d/%02d/%04d", m + 1, d, y))
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }

    private fun save() {
        val name = binding.etName.text.toString().trim()
        val birth = binding.etBirth.text.toString().trim()
        if (name.isEmpty()) { binding.etName.error = "Nama wajib diisi"; return }
        if (birth.isEmpty()) { Toast.makeText(this, "Pilih tanggal lahir", Toast.LENGTH_SHORT).show(); return }

        prefs.name = name
        prefs.birthDate = birth
        prefs.isMale = isMale
        Toast.makeText(this, "Data tersimpan", Toast.LENGTH_SHORT).show()
        finish()
    }
}
