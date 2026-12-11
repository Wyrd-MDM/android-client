package link.wyrd.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import link.wyrd.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class WyrdWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    enum class State { READY, LINKING, LINKED }

    var linkState: State = State.READY
        set(value) {
            if (field != value) {
                field = value
                syncStateAnimators()
                invalidate()
            }
        }

    var online: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    private val colMark = ContextCompat.getColor(context, R.color.wyrd_mark)
    private val colOffline = ContextCompat.getColor(context, R.color.wyrd_steel)

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val pulseAnim = ValueAnimator.ofFloat(0.5f, 1f).apply {
        duration = 1_200L
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        addUpdateListener { invalidate() }
    }
    private val markPath = Path()
    private val nodeX = FloatArray(NODES)
    private val nodeY = FloatArray(NODES)

    private var cx = 0f
    private var cy = 0f
    private var nodeR = 0f
    private var coreR = 0f
    private var ready = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        syncStateAnimators()
    }

    override fun onDetachedFromWindow() {
        pulseAnim.cancel()
        super.onDetachedFromWindow()
    }

    private fun syncStateAnimators() {
        if (!isAttachedToWindow) return
        if (linkState == State.LINKING) {
            if (!pulseAnim.isStarted) pulseAnim.start()
        } else pulseAnim.cancel()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w <= 0 || h <= 0) { ready = false; return }
        cx = w / 2f
        cy = h / 2f
        val unit = minOf(w, h) / 2f / (HEX_R + NODE_R)
        val hexR = HEX_R * unit
        nodeR = NODE_R * unit
        coreR = CORE_R * unit
        strokePaint.strokeWidth = STROKE * unit

        markPath.reset()
        for (i in 0 until NODES) {
            val a = (2.0 * PI / NODES * i - PI / 2.0).toFloat()
            nodeX[i] = cx + cos(a) * hexR
            nodeY[i] = cy + sin(a) * hexR
            if (i == 0) markPath.moveTo(nodeX[i], nodeY[i]) else markPath.lineTo(nodeX[i], nodeY[i])
        }
        markPath.close()
        for (i in 0 until NODES) {
            markPath.moveTo(cx, cy)
            markPath.lineTo(nodeX[i], nodeY[i])
        }
        ready = true
    }

    override fun onDraw(canvas: Canvas) {
        if (!ready) return
        val colour = if (online) colMark else colOffline
        strokePaint.color = colour
        canvas.drawPath(markPath, strokePaint)

        fillPaint.color = colour
        for (i in 0 until NODES) {
            canvas.drawCircle(nodeX[i], nodeY[i], nodeR, fillPaint)
        }

        val corePulse = if (linkState == State.LINKING) pulseAnim.animatedValue as Float else 1f
        fillPaint.alpha = (corePulse * 255f).toInt().coerceIn(0, 255)
        canvas.drawCircle(cx, cy, coreR, fillPaint)
        fillPaint.alpha = 255
    }

    companion object {
        private const val NODES = 6

        private const val HEX_R = 28f
        private const val NODE_R = 4.5f
        private const val CORE_R = 5f
        private const val STROKE = 2.8f
    }
}
