package dev.kumutuk.astra

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Parcelable
import android.os.RemoteException
import android.os.UserHandle
import android.util.Log
import android.view.SurfaceControl
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Android's gesture-navigation handoff used by Launcher3/Lawnchair when the
 * selected launcher is not acting as the Quickstep/Recents provider.
 */
internal data class GestureNavRequest(
    val componentName: ComponentName,
    val user: UserHandle,
    val callback: Message,
)

internal object GestureNavContract {
    const val EXTRA_GESTURE_CONTRACT = "gesture_nav_contract_v1"
    const val EXTRA_ICON_POSITION = "gesture_nav_contract_icon_position"
    const val EXTRA_ICON_SURFACE = "gesture_nav_contract_surface_control"
    const val EXTRA_REMOTE_CALLBACK = "android.intent.extra.REMOTE_CALLBACK"
    const val EXTRA_ON_FINISH_CALLBACK = "gesture_nav_contract_finish_callback"

    fun fromIntent(intent: Intent): GestureNavRequest? {
        val extras = intent.getBundleExtra(EXTRA_GESTURE_CONTRACT) ?: return null
        val component = extras.readParcelable<ComponentName>(Intent.EXTRA_COMPONENT_NAME)
            ?: return null
        val user = extras.readParcelable<UserHandle>(Intent.EXTRA_USER)
            ?: return null
        val callback = extras.readParcelable<Message>(EXTRA_REMOTE_CALLBACK)
            ?: return null
        if (callback.replyTo == null) return null
        intent.removeExtra(EXTRA_GESTURE_CONTRACT)
        return GestureNavRequest(component, user, callback)
    }

    fun sendEndPosition(
        request: GestureNavRequest,
        position: RectF,
        surfaceControl: SurfaceControl,
        finishCallback: Message,
    ): Boolean {
        val receiver = request.callback.replyTo ?: return false
        val response = Message.obtain().apply {
            copyFrom(request.callback)
            data = Bundle().apply {
                putParcelable(EXTRA_ICON_POSITION, RectF(position))
                putParcelable(EXTRA_ICON_SURFACE, surfaceControl)
                putParcelable(EXTRA_ON_FINISH_CALLBACK, finishCallback)
            }
        }
        return try {
            receiver.send(response)
            true
        } catch (error: RemoteException) {
            Log.w(TAG, "Gesture navigation callback is no longer available", error)
            false
        }
    }

    private const val TAG = "AstraGestureNav"
}

@Suppress("DEPRECATION")
private inline fun <reified T : Parcelable> Bundle.readParcelable(key: String): T? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelable(key, T::class.java)
    } else {
        getParcelable(key) as? T
    }

/**
 * A small SurfaceView holding only the app icon. SystemUI can animate this
 * SurfaceControl back to the reported desktop icon bounds.
 */
internal class GestureNavReturnSurfaceView(
    context: Context,
) : SurfaceView(context), SurfaceHolder.Callback2 {
    private var request: GestureNavRequest? = null
    private var iconBitmap: Bitmap? = null
    private var iconPosition = RectF()
    private var onFinished: (() -> Unit)? = null
    private var lastSentRequest: GestureNavRequest? = null
    private var lastSentPosition: RectF? = null
    private var timeoutRunnable: Runnable? = null

    private val timeoutHandler = Handler(Looper.getMainLooper())
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val finishMessenger = Messenger(
        Handler(Looper.getMainLooper()) {
            finishHandoff()
            true
        },
    )

    init {
        holder.setFormat(PixelFormat.TRANSLUCENT)
        setZOrderOnTop(true)
        holder.addCallback(this)
    }

    fun bind(
        request: GestureNavRequest,
        bitmap: Bitmap,
        position: RectF,
        onFinished: () -> Unit,
    ) {
        val changed = this.request !== request ||
            iconBitmap !== bitmap ||
            iconPosition != position

        this.request = request
        iconBitmap = bitmap
        iconPosition = RectF(position)
        this.onFinished = onFinished

        if (changed) {
            drawIcon()
            sendIconInfo()
        }
    }

    fun release() {
        timeoutRunnable?.let(timeoutHandler::removeCallbacks)
        timeoutRunnable = null
        request = null
        iconBitmap = null
        onFinished = null
        holder.removeCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        drawIcon()
        sendIconInfo()
    }

    override fun surfaceChanged(
        holder: SurfaceHolder,
        format: Int,
        width: Int,
        height: Int,
    ) {
        drawIcon()
        sendIconInfo()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        lastSentRequest = null
        lastSentPosition = null
    }

    override fun surfaceRedrawNeeded(holder: SurfaceHolder) {
        drawIcon()
    }

    private fun drawIcon() {
        val surface = holder.surface
        if (!surface.isValid) return
        val canvas = runCatching { holder.lockHardwareCanvas() }.getOrNull() ?: return
        try {
            canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            iconBitmap?.let { bitmap ->
                canvas.drawBitmap(
                    bitmap,
                    null,
                    Rect(0, 0, canvas.width, canvas.height),
                    paint,
                )
            }
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }

    private fun sendIconInfo() {
        val currentRequest = request ?: return
        val surface = holder.surface
        if (!surface.isValid || width <= 0 || height <= 0) return

        if (lastSentRequest === currentRequest && lastSentPosition == iconPosition) return

        val finishCallback = Message.obtain().apply {
            what = 0
            replyTo = finishMessenger
        }
        GestureNavContract.sendEndPosition(
            request = currentRequest,
            position = iconPosition,
            surfaceControl = surfaceControl,
            finishCallback = finishCallback,
        )
        // Some OEM implementations never call the optional finish callback.
        // Always release the temporary surface after a bounded handoff window.
        lastSentRequest = currentRequest
        lastSentPosition = RectF(iconPosition)
        timeoutRunnable?.let(timeoutHandler::removeCallbacks)
        timeoutRunnable = Runnable { finishHandoff() }.also {
            timeoutHandler.postDelayed(it, HANDOFF_TIMEOUT_MS)
        }
    }

    private fun finishHandoff() {
        timeoutRunnable?.let(timeoutHandler::removeCallbacks)
        timeoutRunnable = null
        request = null
        lastSentRequest = null
        lastSentPosition = null
        onFinished?.invoke()
    }

    private companion object {
        const val HANDOFF_TIMEOUT_MS = 1800L
    }
}

/**
 * Mirrors Lawnchair's conservative default: avoid enabling the contract
 * automatically on heavily customised OEM navigation stacks. Users can still
 * opt in manually for a ROM they have verified.
 */
internal fun gestureNavContractEnabledByDefault(
    manufacturer: String,
    brand: String,
    display: String,
): Boolean {
    val deviceIdentity = "$manufacturer $brand $display".lowercase()
    val knownOemMarkers = listOf(
        "xiaomi",
        "redmi",
        "poco",
        "miui",
        "hyperos",
        "oppo",
        "coloros",
        "realme",
        "oneplus",
        "oxygen",
        "samsung",
        "one ui",
        "huawei",
        "honor",
        "emui",
        "meizu",
        "flyme",
    )
    return knownOemMarkers.none(deviceIdentity::contains)
}
