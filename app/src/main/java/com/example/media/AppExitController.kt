package com.example.media

import android.app.Activity
import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Process
import java.lang.ref.WeakReference
import kotlin.system.exitProcess

object AppExitController {

  private var activeActivityRef: WeakReference<Activity>? = null

  fun register(activity: Activity) {
    activeActivityRef = WeakReference(activity)
  }

  fun unregister(activity: Activity) {
    if (activeActivityRef?.get() === activity) {
      activeActivityRef = null
    }
  }

  fun exitAppCompletely(context: Context) {
    val appContext = context.applicationContext
    MediaSessionCoordinator.getInstance(appContext).setOverlayRunning(false)
    runCatching {
      appContext.stopService(Intent(appContext, FloatingMediaService::class.java))
    }
    terminateProcess(appContext)
  }

  fun terminateProcess(context: Context) {
    val appContext = context.applicationContext
    runCatching {
      val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      nm?.cancel(FloatingMediaService.NOTIFICATION_ID)
    }

    activeActivityRef?.get()?.let { activity ->
      runCatching { activity.finishAndRemoveTask() }
    }
    runCatching {
      val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      am?.appTasks?.forEach { task -> task.finishAndRemoveTask() }
    }

    Handler(Looper.getMainLooper()).postDelayed(
      {
        Process.killProcess(Process.myPid())
        exitProcess(0)
      },
      120L,
    )
  }
}
