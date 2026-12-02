package br.thiago.ytauto.car

import android.app.Presentation
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.TextView
import androidx.car.app.CarContext
import androidx.car.app.SurfaceContainer
import br.thiago.ytauto.Prefs
import br.thiago.ytauto.WebConfig

/**
 * Desenha um WebView na Surface que o Android Auto entrega para apps de navegação.
 * Truque: VirtualDisplay em cima da Surface + Presentation com o WebView dentro.
 */
class SurfaceRenderer(private val ctx: CarContext) {
    private val handler = Handler(Looper.getMainLooper())

    private var vd: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var root: FrameLayout? = null
    private var webView: WebView? = null
    private var overlay: TextView? = null

    private var lastW = 0
    private var lastH = 0
    private var lastDpi = 0
    private var url: String = WebConfig.HOME
    private var moving = false

    // ---------- ciclo de vida da Surface ----------

    fun onSurfaceAvailable(c: SurfaceContainer) {
        val surface = c.surface ?: return
        val dpi = (c.dpi * Prefs.zoom(ctx) / 100).coerceAtLeast(60)
        val current = vd
        if (current != null && c.width == lastW && c.height == lastH && dpi == lastDpi) {
            current.surface = surface          // voltou para o app: só religa a Surface
            return
        }
        release()                              // tamanho mudou: recria tudo
        lastW = c.width; lastH = c.height; lastDpi = dpi
        try {
            val dm = ctx.getSystemService(DisplayManager::class.java)
            val display = dm.createVirtualDisplay("YtAuto", c.width, c.height, dpi, surface, 0)
            vd = display
            createPresentation(display.display)
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao criar VirtualDisplay/Presentation", e)
        }
    }

    fun onSurfaceDestroyed() {
        endDragNow()
        vd?.surface = null                     // mantém WebView vivo (áudio continua)
    }

    private fun createPresentation(display: Display) {
        val p = Presentation(ctx, display)
        val pc = p.context

        val wv = WebView(pc)
        WebConfig.apply(wv)

        val fl = FrameLayout(pc).apply { setBackgroundColor(Color.BLACK) }
        fl.addView(wv, FrameLayout.LayoutParams(MATCH, MATCH))

        val ov = TextView(pc).apply {
            text = "🚗  Vídeo oculto com o carro em movimento\nO áudio continua tocando"
            setTextColor(Color.WHITE)
            textSize = 24f
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            isClickable = true
            visibility = if (moving && Prefs.lockWhileMoving(ctx)) View.VISIBLE else View.GONE
        }
        fl.addView(ov, FrameLayout.LayoutParams(MATCH, MATCH))

        p.setContentView(fl)
        p.window?.setLayout(MATCH, MATCH)
        p.window?.setBackgroundDrawable(ColorDrawable(Color.BLACK))
        p.show()

        presentation = p; root = fl; webView = wv; overlay = ov
        wv.loadUrl(url)
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        dragging = false
        webView?.url?.let { url = it }
        webView?.let { wv ->
            (wv.parent as? ViewGroup)?.removeView(wv)
            wv.destroy()
        }
        try { presentation?.dismiss() } catch (_: Exception) {}
        vd?.release()
        webView = null; presentation = null; root = null; overlay = null; vd = null
        lastW = 0; lastH = 0; lastDpi = 0
    }

    // ---------- navegação ----------

    fun load(newUrl: String) {
        url = newUrl
        webView?.loadUrl(newUrl)
    }

    fun back() {
        webView?.let { if (it.canGoBack()) it.goBack() }
    }

    fun reload() {
        webView?.reload()
    }

    // ---------- trava em movimento ----------

    fun setMoving(m: Boolean) {
        if (m == moving) return
        moving = m
        val hide = m && Prefs.lockWhileMoving(ctx)
        overlay?.visibility = if (hide) View.VISIBLE else View.GONE
        if (hide) endDragNow()
    }

    private fun blocked() = overlay?.visibility == View.VISIBLE

    // ---------- toque: converte eventos do carro em MotionEvents ----------

    fun tap(x: Float, y: Float) {
        val r = root ?: return
        if (blocked()) return
        endDragNow()
        val (lx, ly) = toLocal(r, x, y)
        val down = SystemClock.uptimeMillis()
        send(r, MotionEvent.ACTION_DOWN, down, down, lx, ly)
        handler.postDelayed({
            root?.let { send(it, MotionEvent.ACTION_UP, down, SystemClock.uptimeMillis(), lx, ly) }
        }, 60)
    }

    private var dragging = false
    private var dragDown = 0L
    private var dragX = 0f
    private var dragY = 0f
    private val endDragRunnable = Runnable { endDragNow() }

    /** onScroll do Android Auto: dx/dy = quanto o conteúdo deve andar (como GestureDetector). */
    fun scroll(dx: Float, dy: Float) {
        val r = root ?: return
        if (blocked() || r.width == 0) return
        var nx = dragX - dx
        var ny = dragY - dy
        if (dragging && (nx !in 1f..(r.width - 1f) || ny !in 1f..(r.height - 1f))) {
            endDragNow()                       // saiu da tela: recomeça o arrasto no centro
        }
        val now = SystemClock.uptimeMillis()
        if (!dragging) {
            dragging = true
            dragDown = now
            dragX = r.width / 2f
            dragY = r.height / 2f
            send(r, MotionEvent.ACTION_DOWN, dragDown, now, dragX, dragY)
            nx = dragX - dx
            ny = dragY - dy
        }
        dragX = nx.coerceIn(1f, r.width - 1f)
        dragY = ny.coerceIn(1f, r.height - 1f)
        send(r, MotionEvent.ACTION_MOVE, dragDown, now, dragX, dragY)
        handler.removeCallbacks(endDragRunnable)
        handler.postDelayed(endDragRunnable, 150)
    }

    fun fling(vx: Float, vy: Float) {
        if (blocked()) return
        if (dragging) {
            handler.removeCallbacks(endDragRunnable)
            endDragNow()                       // soltar logo após mover = inércia no Chromium
        } else {
            webView?.flingScroll(-vx.toInt(), -vy.toInt())
        }
    }

    private fun endDragNow() {
        if (!dragging) return
        dragging = false
        handler.removeCallbacks(endDragRunnable)
        root?.let { send(it, MotionEvent.ACTION_UP, dragDown, SystemClock.uptimeMillis(), dragX, dragY) }
    }

    private fun toLocal(v: View, x: Float, y: Float): Pair<Float, Float> {
        val loc = IntArray(2)
        v.getLocationOnScreen(loc)
        return Pair(x - loc[0], y - loc[1])
    }

    private fun send(v: View, action: Int, downTime: Long, time: Long, x: Float, y: Float) {
        val e = MotionEvent.obtain(downTime, time, action, x, y, 0)
        e.source = InputDevice.SOURCE_TOUCHSCREEN
        v.dispatchTouchEvent(e)
        e.recycle()
    }

    companion object {
        private const val TAG = "YtAuto"
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    }
}
