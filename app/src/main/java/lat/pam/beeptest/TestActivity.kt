package lat.pam.beeptest

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import lat.pam.beeptest.databinding.ActivityTestBinding
import java.util.Locale

class TestActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTestBinding
    private lateinit var prefs: Prefs

    private val handler = Handler(Looper.getMainLooper())
    private var tone: ToneGenerator? = null

    private var level = 1
    private var shuttle = 1
    private var shuttleStart = 0L
    private var running = false

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            val duration = BeepTestEngine.shuttleSeconds(level)
            val elapsed = (SystemClock.elapsedRealtime() - shuttleStart) / 1000.0

            if (elapsed >= duration) {
                nextShuttle()
            } else {
                render(duration - elapsed, duration)
            }
            handler.postDelayed(this, 30)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestBinding.inflate(layoutInflater)
        setContentView(binding.root)
        prefs = Prefs(this)
        tone = ToneGenerator(AudioManager.STREAM_MUSIC, 100)

        binding.btnEnd.setOnClickListener { finishTest() }
        startTest()
    }

    private fun startTest() {
        level = 1
        shuttle = 1
        running = true
        beep(long = true)
        shuttleStart = SystemClock.elapsedRealtime()
        handler.post(ticker)
    }

    private fun nextShuttle() {
        shuttle++
        if (shuttle > BeepTestEngine.shuttlesIn(level)) {
            level++
            shuttle = 1
            if (level > BeepTestEngine.MAX_LEVEL) { finishTest(); return }
            beep(long = true)   // bleep panjang = naik level
        } else {
            beep(long = false)
        }
        shuttleStart = SystemClock.elapsedRealtime()
    }

    private fun render(remaining: Double, duration: Double) {
        binding.tvStage.text = level.toString()
        binding.tvShuttle.text = shuttle.toString()
        binding.tvTimer.text = String.format(Locale.US, "%05.2fs", remaining)
        binding.progressRing.setProgressCompat(((remaining / duration) * 1000).toInt(), false)
    }

    private fun beep(long: Boolean) {
        tone?.startTone(ToneGenerator.TONE_PROP_BEEP, if (long) 500 else 200)
        if (prefs.haptic) vibrate(if (long) 400 else 150)
    }

    @Suppress("DEPRECATION")
    private fun vibrate(ms: Long) {
        val v: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            getSystemService(VIBRATOR_SERVICE) as Vibrator
        }
        v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private fun finishTest() {
        if (!running) return
        running = false
        handler.removeCallbacks(ticker)

        // Hasil = shuttle terakhir yang berhasil diselesaikan
        var doneLevel = level
        var doneShuttle = shuttle - 1
        if (doneShuttle < 1) {
            doneLevel = (level - 1).coerceAtLeast(1)
            doneShuttle = BeepTestEngine.shuttlesIn(doneLevel)
            if (level == 1) doneShuttle = 0
        }

        val vo2 = BeepTestEngine.estimateVo2Max(doneLevel, prefs.ageYears())
        prefs.saveResult(TestResult(doneLevel, doneShuttle, vo2, System.currentTimeMillis()))

        AlertDialog.Builder(this)
            .setTitle("Tes selesai")
            .setMessage(
                "Stage $doneLevel - Shuttle $doneShuttle\n" +
                String.format(Locale.US, "Estimasi VO2 Max: %.1f ml/kg/menit", vo2)
            )
            .setCancelable(false)
            .setPositiveButton("OK") { _, _ -> finish() }
            .show()
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        tone?.release()
        super.onDestroy()
    }
}
