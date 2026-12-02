package br.thiago.ytauto.car

import android.content.pm.PackageManager
import android.graphics.Rect
import android.util.Log
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.hardware.CarHardwareManager
import androidx.car.app.hardware.common.CarValue
import androidx.car.app.hardware.common.OnCarDataAvailableListener
import androidx.car.app.hardware.info.Speed
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.versioning.CarAppApiLevels
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import br.thiago.ytauto.Prefs
import br.thiago.ytauto.R
import br.thiago.ytauto.WebConfig
import java.net.URLEncoder
import kotlin.math.abs

class YtScreen(carContext: CarContext) : Screen(carContext), DefaultLifecycleObserver {

    private val renderer = SurfaceRenderer(carContext)
    private var speedListener: OnCarDataAvailableListener<Speed>? = null

    private val surfaceCallback = object : SurfaceCallback {
        override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) =
            renderer.onSurfaceAvailable(surfaceContainer)

        override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) =
            renderer.onSurfaceDestroyed()

        override fun onVisibleAreaChanged(visibleArea: Rect) {}
        override fun onStableAreaChanged(stableArea: Rect) {}

        override fun onClick(x: Float, y: Float) = renderer.tap(x, y)
        override fun onScroll(distanceX: Float, distanceY: Float) = renderer.scroll(distanceX, distanceY)
        override fun onFling(velocityX: Float, velocityY: Float) = renderer.fling(velocityX, velocityY)
        override fun onScale(focusX: Float, focusY: Float, scaleFactor: Float) {}
    }

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(surfaceCallback)
        startSpeedWatch()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        stopSpeedWatch()
        renderer.release()
    }

    override fun onGetTemplate(): Template {
        val actions = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle("Buscar")
                    .setIcon(icon(R.drawable.ic_search))
                    .setOnClickListener {
                        screenManager.push(SearchScreen(carContext) { q -> renderer.load(searchUrl(q)) })
                    }
                    .build()
            )
            .addAction(iconAction(R.drawable.ic_back) { renderer.back() })
            .addAction(iconAction(R.drawable.ic_home) { renderer.load(WebConfig.HOME) })
            .addAction(iconAction(R.drawable.ic_refresh) { renderer.reload() })
            .build()

        // Botão PAN: em telas que não mandam arrasto direto, toque nele e arraste para rolar.
        val mapActions = ActionStrip.Builder().addAction(Action.PAN).build()

        return NavigationTemplate.Builder()
            .setActionStrip(actions)
            .setMapActionStrip(mapActions)
            .setPanModeListener { }
            .build()
    }

    private fun icon(res: Int) =
        CarIcon.Builder(IconCompat.createWithResource(carContext, res)).build()

    private fun iconAction(res: Int, onClick: () -> Unit) =
        Action.Builder().setIcon(icon(res)).setOnClickListener { onClick() }.build()

    private fun searchUrl(q: String) =
        "https://m.youtube.com/results?search_query=" + URLEncoder.encode(q, "UTF-8")

    // ---------- trava: velocidade do carro ----------

    private fun startSpeedWatch() {
        if (!Prefs.lockWhileMoving(carContext)) return
        if (carContext.carAppApiLevel < CarAppApiLevels.LEVEL_3) return
        if (ContextCompat.checkSelfPermission(carContext, PERM_SPEED) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            registerSpeed()
        } else {
            try {
                carContext.requestPermissions(listOf(PERM_SPEED)) { granted, _ ->
                    if (PERM_SPEED in granted) registerSpeed()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Não foi possível pedir permissão de velocidade", e)
            }
        }
    }

    private fun registerSpeed() {
        try {
            val hw = carContext.getCarService(CarHardwareManager::class.java)
            val listener = OnCarDataAvailableListener<Speed> { speed ->
                val v = speed.displaySpeedMetersPerSecond
                if (v.status == CarValue.STATUS_SUCCESS) {
                    renderer.setMoving(abs(v.value ?: 0f) > 1.5f)   // ~5 km/h
                }
            }
            hw.carInfo.addSpeedListener(ContextCompat.getMainExecutor(carContext), listener)
            speedListener = listener
        } catch (e: Exception) {
            Log.w(TAG, "Velocidade indisponível neste carro", e)
        }
    }

    private fun stopSpeedWatch() {
        val l = speedListener ?: return
        try {
            carContext.getCarService(CarHardwareManager::class.java).carInfo.removeSpeedListener(l)
        } catch (_: Exception) {}
        speedListener = null
    }

    companion object {
        private const val TAG = "YtAuto"
        private const val PERM_SPEED = "com.google.android.gms.permission.CAR_SPEED"
    }
}
