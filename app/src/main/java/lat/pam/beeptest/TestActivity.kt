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
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.appcompat.app.AppCompatActivity
import lat.pam.beeptest.databinding.ActivityTestBinding
import java.util.Locale

class TestActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var binding: ActivityTestBinding
    private lateinit var prefs: Prefs

    private val handler = Handler(Looper.getMainLooper())
    private var tone: ToneGenerator? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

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
                    val remaining = total - elapsed
                    if (remaining <= 0) {
                        beginRun()
                    } else {
                        renderCountdown(remaining, total)
                    }
                }
                Phase.RUNNING -> {
                    val duration = BeepTestEngine.shuttleSeconds(level)
                    val elapsed = (now - shuttleStart) / 1000.0
                    val remaining = duration - elapsed
                    if (remaining <= 0) {
                        nextShuttle()
                    } else {
                        renderRunning(remaining, duration)
                    }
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
        tts = TextToSpeech(this, this)

        // Konfigurasi Layar Harus Tetap Menyala selama Sesi Tes Aktif
        if (prefs.keepScreenOn) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            binding.root.keepScreenOn = true
        }

        binding.btnEnd.setOnClickListener { onEndPressed() }

        // Jalankan Foreground Service agar timer dan audio berjalan tanpa henti walau layar dikunci
        updateServiceNotification(1, 1)

        val initialCountdown = prefs.countdown
        if (initialCountdown > 0) {
            phase = Phase.COUNTDOWN
            phaseStart = SystemClock.elapsedRealtime()
            binding.tvStatus.text = getString(R.string.get_ready)
            renderCountdown(initialCountdown.toDouble(), initialCountdown.toDouble())
        } else {
            beginRun()
        }
        handler.post(ticker)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale("id", "ID"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.language = Locale.US
            }
            ttsReady = true
            if (phase == Phase.COUNTDOWN && prefs.voiceGuide) {
                speak("Bersiap")
            }
        }
    }

    private fun speak(text: String) {
        if (!ttsReady || !prefs.voiceGuide) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "BleepTTS")
    }

    private fun beginRun() {
        phase = Phase.RUNNING
        level = 1
        shuttle = 1
        binding.tvStatus.text = getString(R.string.test_running)
        runStart = SystemClock.elapsedRealtime()
        shuttleStart = runStart
        updateServiceNotification(level, shuttle)
        beep(long = true)
        speak("Mulai! Stage 1")
    }

    private fun nextShuttle() {
        shuttle++
        if (shuttle > BeepTestEngine.shuttlesIn(level)) {
            level++
            shuttle = 1
            if (level > BeepTestEngine.MAX_LEVEL) {
                finishTest()
                return
            }
            beep(long = true)   // bleep panjang = naik level
            speak("Stage $level")
        } else {
            beep(long = false)
        }
        shuttleStart = SystemClock.elapsedRealtime()
        updateServiceNotification(level, shuttle)
    }

    private fun updateServiceNotification(l: Int, s: Int) {
        val intent = Intent(this, BeepTestService::class.java).apply {
            putExtra(BeepTestService.EXTRA_STAGE, l)
            putExtra(BeepTestService.EXTRA_SHUTTLE, s)
        }
        startForegroundService(intent)
    }

    private fun renderCountdown(remaining: Double, duration: Double) {
        binding.tvStage.text = "1"
        binding.tvShuttle.text = "1"
        binding.tvTimer.text = String.format(Locale.US, "%05.2fs", remaining.coerceAtLeast(0.0))
        val progress = if (duration > 0) ((remaining / duration) * 1000).toInt() else 0
        binding.progressRing.setProgressCompat(progress.coerceIn(0, 1000), false)
    }

    private fun renderRunning(remaining: Double, duration: Double) {
        binding.tvStage.text = level.toString()
        binding.tvShuttle.text = shuttle.toString()
        binding.tvTimer.text = String.format(Locale.US, "%05.2fs", remaining.coerceAtLeast(0.0))
        val progress = if (duration > 0) ((remaining / duration) * 1000).toInt() else 0
        binding.progressRing.setProgressCompat(progress.coerceIn(0, 1000), false)
    }

    private fun beep(long: Boolean) {
        if (prefs.sound) {
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, if (long) 500 else 200)
        }
        if (prefs.haptic) {
            vibrate(if (long) 400 else 150)
        }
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
            phase = Phase.DONE
            handler.removeCallbacks(ticker)
            stopService(Intent(this, BeepTestService::class.java))
            finish()
        } else {
            finishTest()
        }
    }

    private fun finishTest() {
        if (phase != Phase.RUNNING) return
        phase = Phase.DONE
        handler.removeCallbacks(ticker)
        stopService(Intent(this, BeepTestService::class.java))

        // Aturan: 2 data shuttle terakhir yang gagal dicapai tidak dianggap
        var doneLevel = level
        var doneShuttle = shuttle - 2

        if (doneShuttle < 1) {
            if (doneLevel > 1) {
                doneLevel--
                val prevMaxShuttles = BeepTestEngine.shuttlesIn(doneLevel)
                doneShuttle = (prevMaxShuttles + doneShuttle).coerceAtLeast(1)
            } else {
                doneLevel = 1
                doneShuttle = 0
            }
        }

        val durationMs = (SystemClock.elapsedRealtime() - runStart).coerceAtLeast(0L)
        val vo2 = BeepTestEngine.estimateVo2Max(doneLevel, doneShuttle, prefs.ageYears())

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
        stopService(Intent(this, BeepTestService::class.java))
        tone?.release()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
