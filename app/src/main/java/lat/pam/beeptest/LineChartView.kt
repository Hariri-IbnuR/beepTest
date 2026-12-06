package lat.pam.beeptest

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Grafik garis presisi sesuai spesifikasi UI/UX (grid putus-putus #DBE3EE, garis #0284C7, area gradasi #38BDF8, titik putih #FFFFFF).
 */
class LineChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var values: List<Float> = emptyList()
    private var labels: List<String> = emptyList()

    private val d = resources.displayMetrics.density
    private fun sp(v: Float) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, resources.displayMetrics)

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.outline_variant)
        style = Paint.Style.STROKE
        strokeWidth = 1f * d
        pathEffect = DashPathEffect(floatArrayOf(4f * d, 3f * d), 0f)
    }
    private val axisText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.text_variant)
        textSize = sp(10f)
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_stroke)
        style = Paint.Style.STROKE
        strokeWidth = 3.2f * d
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.surface_container)
        style = Paint.Style.FILL
    }
    private val dotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.chart_stroke)
        style = Paint.Style.STROKE
        strokeWidth = 2.4f * d
    }

    fun setData(values: List<Float>, labels: List<String>) {
        this.values = values
        this.labels = labels
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.isEmpty()) return

        val left = 26f * d
        val right = width - 6f * d
        val top = 8f * d
        val bottom = height - 24f * d

        // Sumbu Y: 4 garis
        val lower = (floor(values.minOrNull() ?: 0f).toInt() - 1).coerceAtLeast(0)
        var range = (ceil(values.maxOrNull() ?: 10f).toInt() - lower).coerceAtLeast(3)
        range = ((range + 2) / 3) * 3
        val upper = lower + range
        val step = range / 3f

        axisText.textAlign = Paint.Align.RIGHT
        for (i in 0..3) {
            val y = top + (bottom - top) * i / 3f
            canvas.drawLine(left, y, right, y, gridPaint)
            val v = upper - step * i
            canvas.drawText(v.toInt().toString(), left - 6f * d, y + 3.5f * d, axisText)
        }

        fun yFor(v: Float) = bottom - (v - lower) / (upper - lower) * (bottom - top)

        val inset = 14f * d
        val x0 = left + inset
        val x1 = right - inset
        fun xFor(i: Int) =
            if (values.size == 1) (x0 + x1) / 2f else x0 + (x1 - x0) * i / (values.size - 1)

        val line = Path()
        val area = Path()
        values.forEachIndexed { i, v ->
            val x = xFor(i)
            val y = yFor(v)
            if (i == 0) {
                line.moveTo(x, y)
                area.moveTo(x, bottom)
                area.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                area.lineTo(x, y)
            }
        }
        area.lineTo(xFor(values.lastIndex), bottom)
        area.close()

        fillPaint.shader = LinearGradient(
            0f, top, 0f, bottom, 0x4738BDF8, 0x0038BDF8, Shader.TileMode.CLAMP
        )
        canvas.drawPath(area, fillPaint)
        canvas.drawPath(line, linePaint)

        axisText.textAlign = Paint.Align.CENTER
        values.forEachIndexed { i, v ->
            val x = xFor(i)
            val y = yFor(v)
            canvas.drawCircle(x, y, 4.3f * d, dotFill)
            canvas.drawCircle(x, y, 4.3f * d, dotStroke)
            labels.getOrNull(i)?.let { canvas.drawText(it, x, height - 6f * d, axisText) }
        }
    }
}
