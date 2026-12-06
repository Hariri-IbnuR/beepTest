package lat.pam.beeptest

import android.content.Intent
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
import androidx.appcompat.app.AppCompatActivity
import lat.pam.beeptest.databinding.ActivityTestBinding
import java.util.Locale

class TestActivity : AppCompatActivity() {

    private lateinit var binding: ActivityTestBinding
    private lateinit var prefs: Prefs

    private val handler = Handler(Looper.getMainLooper())
    private var tone: ToneGenerator? = null

    private enum class Phase { COUNTDOWN, RUNNING, DONE }

    private var phase = Phase.COUNTDOWN
    private var phaseStart = 0L      // awal fase hitung mundur
    private var runStart = 0L        // awal tes (untuk durasi total)
    private var shuttleStart = 0L    // awal shuttle sekarang
    private var level = 1
    private var shuttle = 1

    private val ticker = object : Runnable {
        override fun run() {
            val now = SystemClock.elapsedRealtime()
            when (phase) {
                Phase.COUNTDOWN -> {
                    val total = prefs.countdown.toDouble()
                    val elapsed = (now - phaseStart) / 1000.0
                    if (elapsed >= total) beginRun() else render(total - elapsed, total)
                }
                Phase.RUNNING -> {
                    val duration = BeepTestEngine.shuttleSeconds(level)
                    val elapsed = (now - shuttleStart) / 1000.0
                    if (elapsed >= duration) nextShuttle() else render(duration - elapsed, duration)
                }
                Phase.DONE -> return
            }
            handler.postDelayed(this, 30)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTestBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()
        prefs = Prefs(this)
        tone = ToneGenerator(AudioManager.STREAM_MUSIC, 100)

        // BARU: ikuti pengaturan "Layar Tetap Menyala"
        binding.root.keepScreenOn = prefs.keepScreenOn

        binding.btnEnd.setOnClickListener { onEndPressed() }

        if (prefs.countdown > 0) {
            phase = Phase.COUNTDOWN
            phaseStart = SystemClock.elapsedRealtime()
            binding.tvStatus.text = getString(R.string.get_ready)
            render(prefs.countdown.toDouble(), prefs.countdown.toDouble())
        } else {
            beginRun()
        }
        handler.post(ticker)
    }

    private fun beginRun() {
        phase = Phase.RUNNING
        level = 1
        shuttle = 1
        binding.tvStatus.text = getString(R.string.test_running)
        runStart = SystemClock.elapsedRealtime()
        shuttleStart = runStart
        beep(long = true)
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
        if (prefs.sound) tone?.startTone(ToneGenerator.TONE_PROP_BEEP, if (long) 500 else 200)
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

    private fun onEndPressed() {
        if (phase == Phase.COUNTDOWN) {
            // dibatalkan sebelum mulai: tidak ada hasil
            phase = Phase.DONE
            handler.removeCallbacks(ticker)
            finish()
        } else {
            finishTest()
        }
    }

    private fun finishTest() {
        if (phase != Phase.RUNNING) return
        phase = Phase.DONE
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
        val durationMs = SystemClock.elapsedRealtime() - runStart

        // BERUBAH: tidak langsung disimpan & tidak ada dialog. Kirim ke ResultActivity.
        startActivity(
            Intent(this, ResultActivity::class.java)
                .putExtra(ResultActivity.EXTRA_LEVEL, doneLevel)
                .putExtra(ResultActivity.EXTRA_SHUTTLE, doneShuttle)
                .putExtra(ResultActivity.EXTRA_VO2, vo2)
                .putExtra(ResultActivity.EXTRA_DURATION_MS, durationMs)
        )
        finish()
    }

    override fun onDestroy() {
        phase = Phase.DONE
        handler.removeCallbacksAndMessages(null)
        tone?.release()
        super.onDestroy()
    }
}
