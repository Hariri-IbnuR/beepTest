package lat.pam.beeptest

import android.animation.ValueAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.LinearInterpolator
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import lat.pam.beeptest.databinding.ActivitySplashBinding

class SplashActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        // Desain hanya mode terang
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        val binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.root.applySystemBarsPadding()

        @Suppress("DEPRECATION")
        window.statusBarColor = ContextCompat.getColor(this, R.color.deep_blue)
        // ikon status bar putih di atas latar biru
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false

        ValueAnimator.ofInt(0, 100).apply {
            duration = 1800
            interpolator = LinearInterpolator()
            addUpdateListener { binding.progress.progress = it.animatedValue as Int }
            start()
        }

        handler.postDelayed({
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }, 2000)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
