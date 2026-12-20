package expo.modules.auralauncher

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.provider.AlarmClock
import android.util.Base64
import android.view.KeyEvent
import java.io.ByteArrayOutputStream
import android.provider.Settings
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

/** Home-screen plumbing for Aura's launcher: app list, launching, HOME presses, battery, system shortcuts. */
class AuraLauncherModule : Module() {
  private var packageReceiver: BroadcastReceiver? = null

  /** HOME button, or the "Aura Home" app icon (activity-alias). */
  private fun isHomeIntent(intent: Intent?): Boolean =
    intent != null && (intent.hasCategory(Intent.CATEGORY_HOME) ||
      intent.component?.className?.endsWith("AuraHomeAlias") == true)

  private val context: Context?
    get() = appContext.reactContext

  private var artKey: String? = null
  private var artData: String? = null

  private fun hasMediaAccess(): Boolean {
    val ctx = context ?: return false
    val enabled = Settings.Secure.getString(ctx.contentResolver, "enabled_notification_listeners") ?: return false
    return enabled.contains(ctx.packageName)
  }

  /** The playing session first, else the most recent one. Null without notification access. */
  private fun activeController(): MediaController? {
    val ctx = context ?: return null
    if (!hasMediaAccess()) return null
    return try {
      val msm = ctx.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
      val sessions = msm.getActiveSessions(ComponentName(ctx, AuraMediaListener::class.java))
      sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: sessions.firstOrNull()
    } catch (e: Exception) {
      null
    }
  }

  private fun encodeArt(bmp: Bitmap): String {
    val side = 180
    val scaled = Bitmap.createScaledBitmap(bmp, side, side * bmp.height / maxOf(1, bmp.width), true)
    val out = ByteArrayOutputStream()
    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
    return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
  }

  private fun mediaKey(code: Int) {
    val am = context?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    val now = SystemClock.uptimeMillis()
    am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0))
    am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0))
  }

  private fun start(intent: Intent): Boolean {
    val ctx = context ?: return false
    return try {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      (appContext.currentActivity ?: ctx).startActivity(intent)
      true
    } catch (e: Exception) {
      false
    }
  }

  override fun definition() = ModuleDefinition {
    Name("AuraLauncher")
    Events("onHome", "onPackagesChanged")

    Function("getApps") {
      val ctx = context ?: return@Function emptyList<Map<String, String>>()
      val pm = ctx.packageManager
      val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      pm.queryIntentActivities(query, 0)
        .filter { it.activityInfo.packageName != ctx.packageName }
        .map {
          mapOf(
            "label" to it.loadLabel(pm).toString(),
            "packageName" to it.activityInfo.packageName,
            "activity" to it.activityInfo.name,
          )
        }
        .sortedBy { it["label"]!!.lowercase() }
    }

    Function("launch") { packageName: String, activity: String ->
      val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName(packageName, activity))
        .addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
      start(intent) || run {
        val fallback = context?.packageManager?.getLaunchIntentForPackage(packageName)
        fallback != null && start(fallback)
      }
    }

    Function("openAppInfo") { packageName: String ->
      start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }

    Function("uninstall") { packageName: String ->
      start(Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName")))
    }

    Function("openHomeSettings") {
      start(Intent(Settings.ACTION_HOME_SETTINGS)) || start(Intent(Settings.ACTION_SETTINGS))
    }

    Function("isDefaultHome") {
      val ctx = context ?: return@Function false
      val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
      val info = ctx.packageManager.resolveActivity(home, 0)
      info?.activityInfo?.packageName == ctx.packageName
    }

    /** True when the current activity was opened by the HOME button rather than from the app drawer. */
    Function("launchedAsHome") {
      isHomeIntent(appContext.currentActivity?.intent)
    }

    /**
     * True once per activity instance opened by HOME (or the Aura Home icon). Marks the intent, so a
     * recreated activity (Android often recreates launchers) asks again and lands on Aura Home.
     */
    Function("consumeHomeLaunch") {
      val intent = appContext.currentActivity?.intent ?: return@Function false
      if (!isHomeIntent(intent) || intent.getBooleanExtra("aura.homeHandled", false)) return@Function false
      intent.putExtra("aura.homeHandled", true)
      true
    }

    Function("getBattery") {
      val ctx = context ?: return@Function mapOf<String, Any>("level" to -1, "charging" to false)
      val status = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
      val level = status?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
      val scale = status?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
      val plugged = status?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
      mapOf<String, Any>("level" to (if (level < 0) -1 else level * 100 / scale), "charging" to (plugged != 0))
    }

    Function("openCalendar") {
      start(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))
    }

    Function("openClock") {
      start(Intent(AlarmClock.ACTION_SHOW_ALARMS))
    }

    Function("openSettings") {
      start(Intent(Settings.ACTION_SETTINGS))
    }

    Function("openWebSearch") { query: String ->
      start(Intent(Intent.ACTION_WEB_SEARCH).putExtra("query", query)) ||
        start(Intent(Intent.ACTION_VIEW, Uri.parse("https://duckduckgo.com/?q=" + Uri.encode(query))))
    }

    /** Pulls down the notification shade (hidden StatusBarManager API, allowed by EXPAND_STATUS_BAR). */
    Function("expandNotifications") {
      try {
        val service = context?.getSystemService("statusbar") ?: return@Function false
        Class.forName("android.app.StatusBarManager").getMethod("expandNotificationsPanel").invoke(service)
        true
      } catch (e: Exception) {
        false
      }
    }

    Function("hasMediaAccess") { hasMediaAccess() }

    Function("openMediaAccessSettings") {
      start(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS"))
    }

    /** What is playing now: title, artist, app, playing, art (data URI, cached per track). */
    Function("getNowPlaying") {
      val c = activeController() ?: return@Function null
      val meta = c.metadata
      val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: return@Function null
      val artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
      val key = c.packageName + "|" + title + "|" + artist
      if (key != artKey) {
        artKey = key
        artData = try {
          (meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART))?.let { encodeArt(it) }
        } catch (e: Exception) {
          null
        }
      }
      mapOf<String, Any?>(
        "title" to title,
        "artist" to artist,
        "packageName" to c.packageName,
        "playing" to (c.playbackState?.state == PlaybackState.STATE_PLAYING),
        "art" to artData,
      )
    }

    /** play | pause | toggle | next | previous. Works without notification access via media keys. */
    Function("mediaCommand") { command: String ->
      val t = activeController()?.transportControls
      when (command) {
        "next" -> t?.skipToNext() ?: mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        "previous" -> t?.skipToPrevious() ?: mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        "play" -> t?.play() ?: mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY)
        "pause" -> t?.pause() ?: mediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE)
        else -> {
          val c = activeController()
          if (c == null) mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
          else if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
          else c.transportControls.play()
        }
      }
      true
    }

    Function("openApp") { packageName: String ->
      val i = context?.packageManager?.getLaunchIntentForPackage(packageName)
      i != null && start(i)
    }

    OnNewIntent { intent ->
      if (intent.action == Intent.ACTION_MAIN && isHomeIntent(intent)) {
        sendEvent("onHome", mapOf<String, Any>())
      }
    }

    OnCreate {
      val ctx = context ?: return@OnCreate
      val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, i: Intent?) {
          sendEvent("onPackagesChanged", mapOf<String, Any>())
        }
      }
      val filter = IntentFilter().apply {
        addAction(Intent.ACTION_PACKAGE_ADDED)
        addAction(Intent.ACTION_PACKAGE_REMOVED)
        addAction(Intent.ACTION_PACKAGE_CHANGED)
        addDataScheme("package")
      }
      if (Build.VERSION.SDK_INT >= 33) {
        ctx.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
      } else {
        ctx.registerReceiver(receiver, filter)
      }
      packageReceiver = receiver
    }

    OnDestroy {
      packageReceiver?.let { r -> try { context?.unregisterReceiver(r) } catch (_: Exception) {} }
      packageReceiver = null
    }
  }
}
