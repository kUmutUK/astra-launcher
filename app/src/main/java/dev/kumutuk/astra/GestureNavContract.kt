package dev.kumutuk.astra

import android.content.ComponentName
import android.content.Intent
import android.graphics.RectF
import android.os.Bundle
import android.os.Message
import android.os.RemoteException
import android.os.UserHandle
import android.util.Log

/**
 * The launcher side of the gesture-navigation contract used by AOSP Launcher3.
 * On a swipe to HOME, a supporting system names the closing app in the HOME
 * intent. Replying with that app's icon position lets the system animate the
 * window into the icon. Systems that do not send the extra are unaffected.
 */
internal class GestureNavContract private constructor(
    val component: ComponentName,
    val user: UserHandle,
    private val callback: Message,
) {
    /** [iconOnScreen] is in screen coordinates. */
    fun sendIconPosition(iconOnScreen: RectF) {
        val reply = Message.obtain()
        reply.copyFrom(callback)
        reply.data = Bundle().apply { putParcelable(EXTRA_ICON_POSITION, iconOnScreen) }
        try {
            callback.replyTo.send(reply)
        } catch (error: RemoteException) {
            Log.w("AstraLauncher", "Unable to send the icon position", error)
        }
    }

    companion object {
        private const val EXTRA_CONTRACT = "gesture_nav_contract_v1"
        private const val EXTRA_ICON_POSITION = "gesture_nav_contract_icon_position"
        private const val EXTRA_REMOTE_CALLBACK = "android.intent.extra.REMOTE_CALLBACK"

        /** Consumes the contract so it is answered at most once. */
        @Suppress("DEPRECATION")
        fun consume(intent: Intent): GestureNavContract? {
            val extras = intent.getBundleExtra(EXTRA_CONTRACT) ?: return null
            intent.removeExtra(EXTRA_CONTRACT)
            val component = extras.getParcelable<ComponentName>(Intent.EXTRA_COMPONENT_NAME)
                ?: return null
            val user = extras.getParcelable<UserHandle>(Intent.EXTRA_USER) ?: return null
            val callback = extras.getParcelable<Message>(EXTRA_REMOTE_CALLBACK) ?: return null
            if (callback.replyTo == null) return null
            return GestureNavContract(component, user, callback)
        }
    }
}
