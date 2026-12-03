package com.zoneofyourown.solar.glance

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.zoneofyourown.solar.MainActivity
import com.zoneofyourown.solar.R
import com.zoneofyourown.solar.core.*
import com.zoneofyourown.solar.data.PreferencesStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class SolarWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeout(9_000) {
                    if (intent.action == GlanceController.HIDE_CARD) PreferencesStore(context).setLockScreenCard(false)
                    GlanceController.refresh(context)
                }
            } catch (error: Exception) {
                Log.w("SolarWidget", "Could not refresh widget", error)
            } finally { pending.finish() }
        }
    }
}

object GlanceController {
    const val OPEN_PLACE = "com.zoneofyourown.solar.OPEN_WIDGET_PLACE"
    const val REFRESH = "com.zoneofyourown.solar.REFRESH_WIDGET"
    const val HIDE_CARD = "com.zoneofyourown.solar.HIDE_LOCK_CARD"
    const val CHANNEL = "solar_lock_card"
    const val NOTIFICATION_ID = 523
    private val lock = Mutex()
    private const val INTERVAL = 30 * 60 * 1_000L

    fun canNotify(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return NotificationManagerCompat.from(context).areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun openIntent(context: Context): Intent = Intent(context, MainActivity::class.java)
        .setAction(OPEN_PLACE).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    fun openPendingIntent(context: Context): PendingIntent = PendingIntent.getActivity(context, 523, openIntent(context),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    private fun broadcast(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(context, 0,
        Intent(context, SolarWidgetProvider::class.java).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    suspend fun refresh(context: Context) = withContext(Dispatchers.IO) {
        lock.withLock {
            val app = context.applicationContext
            // Read inside the lock so an older background update cannot restore a deleted place.
            val settings = PreferencesStore(app).preferences.first()
            val place = settings.places.find { it.id == settings.widgetPlaceId }
            val now = Instant.now()
            val widgets = AppWidgetManager.getInstance(app)
            val ids = widgets.getAppWidgetIds(ComponentName(app, SolarWidgetProvider::class.java))
            for (id in ids) {
                val views = if (Build.VERSION.SDK_INT >= 31) RemoteViews(mapOf(
                    SizeF(150f, 105f) to widgetViews(app, place, now, compact = true, settings = settings, short = true),
                    SizeF(150f, 155f) to widgetViews(app, place, now, compact = true, settings = settings),
                    SizeF(250f, 170f) to widgetViews(app, place, now, compact = false, settings = settings),
                )) else {
                    val heightKey = if (app.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
                        AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
                    val height = widgets.getAppWidgetOptions(id).getInt(heightKey, 240)
                    val widthKey = if (app.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
                        AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
                    val width = widgets.getAppWidgetOptions(id).getInt(widthKey, 300)
                    widgetViews(app, place, now, compact = height < 170 || width < 250, settings = settings, short = height < 155)
                }
                widgets.updateAppWidget(id, views)
            }
            val manager = app.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Solar time on lock screen", NotificationManager.IMPORTANCE_LOW).apply {
                description = "A quiet clock card for your chosen place"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            })
            val notify = settings.lockScreenCard && place != null && canNotify(app)
            if (notify) {
                val title = if (settings.lockScreenPlaceName) place!!.name else "Solar Time"
                val card = NotificationCompat.Builder(app, CHANNEL)
                    .setSmallIcon(R.drawable.ic_sun_notification)
                    .setContentTitle(title).setContentText("Approx. solar time · tap to open")
                    .setContentIntent(openPendingIntent(app)).setDeleteIntent(broadcast(app, HIDE_CARD))
                    .setCustomContentView(notificationViews(app, place!!, now, title, expanded = false))
                    .setCustomBigContentView(notificationViews(app, place, now, title, expanded = true))
                    .setStyle(NotificationCompat.DecoratedCustomViewStyle())
                    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                    .setOnlyAlertOnce(true).setSilent(true).setShowWhen(false)
                    .setAutoCancel(false).setCategory(NotificationCompat.CATEGORY_STATUS)
                    .addAction(0, "Hide", broadcast(app, HIDE_CARD))
                    .build()
                try { manager.notify(NOTIFICATION_ID, card) } catch (_: SecurityException) { manager.cancel(NOTIFICATION_ID) }
            } else manager.cancel(NOTIFICATION_ID)
            val alarm = app.getSystemService(AlarmManager::class.java)
            val operation = broadcast(app, REFRESH)
            if (ids.isNotEmpty() || notify) {
                // No exact alarm, wake lock, GPS or foreground service. Hosts tick the TextClocks.
                alarm.setInexactRepeating(AlarmManager.RTC, System.currentTimeMillis() + INTERVAL, INTERVAL, operation)
            } else alarm.cancel(operation)
        }
    }

    fun widgetViews(context: Context, place: SavedPlace?, now: Instant, compact: Boolean = false, settings: ClockPreferences = ClockPreferences(), short: Boolean = false): RemoteViews {
        val views = RemoteViews(context.packageName, WidgetStyle.layout(settings.visualTheme, compact, short))
        WidgetStyle.apply(context, views, settings, compact || short)
        views.setOnClickPendingIntent(R.id.glance_root, openPendingIntent(context))
        views.setOnClickPendingIntent(R.id.glance_refresh, broadcast(context, REFRESH))
        views.setTextViewText(R.id.glance_place, place?.name ?: "Choose a place")
        views.setViewVisibility(R.id.glance_content, if (place == null) View.GONE else View.VISIBLE)
        views.setViewVisibility(R.id.glance_empty, if (place == null) View.VISIBLE else View.GONE)
        if (place != null) fillClocks(views, place, now, events = !compact && !short, showZoneName = false, shortLabels = true)
        return views
    }

    fun notificationViews(context: Context, place: SavedPlace, now: Instant, title: String, expanded: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, if (expanded) R.layout.solar_notification_expanded else R.layout.solar_notification)
        views.setTextViewText(R.id.glance_place, title)
        views.setOnClickPendingIntent(R.id.glance_root, openPendingIntent(context))
        setClock(views, R.id.glance_solar, SolarGlance.clockZone(now, place.coordinates.longitude))
        if (expanded) fillClocks(views, place, now, events = true, showZoneName = false)
        return views
    }

    private fun setClock(views: RemoteViews, id: Int, zone: String) {
        views.setString(id, "setTimeZone", zone)
        views.setCharSequence(id, "setFormat12Hour", "HH:mm")
        views.setCharSequence(id, "setFormat24Hour", "HH:mm")
    }

    private fun fillClocks(views: RemoteViews, place: SavedPlace, now: Instant, events: Boolean, showZoneName: Boolean = true, shortLabels: Boolean = false) {
        val zone = place.zoneId?.let(ZoneId::of) ?: ZoneId.systemDefault()
        setClock(views, R.id.glance_solar, SolarGlance.clockZone(now, place.coordinates.longitude))
        setClock(views, R.id.glance_local, zone.id)
        val zoneLabel = if (showZoneName) zone.id.substringAfterLast('/').replace('_', ' ')
            else DateTimeFormatter.ofPattern("z", Locale.US).withZone(zone).format(now)
        val shortZone = zoneLabel.replace(Regex("^GMT([+-])0?(\\d+):00$"), "UTC$1$2")
        val label = if (place.zoneId == null) {
            if (shortLabels) "Phone · no place zone" else "Phone time · place zone unknown"
        } else if (shortLabels) "Local · $shortZone" else "Local time · $zoneLabel"
        views.setTextViewText(R.id.glance_local_label, label)
        views.setContentDescription(R.id.glance_local_label, if (place.zoneId == null) "Phone time; place time zone unknown" else "Local time in ${zone.id}")
        if (events) {
            val day = SunCalculator.day(now.atZone(zone).toLocalDate(), place.coordinates, zone)
            val time = DateTimeFormatter.ofPattern("HH:mm", Locale.US).withZone(zone)
            val date = day.date.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
            val text = when (day.state) {
                DaylightState.ALL_DAY -> "$date · Sun stays above the horizon"
                DaylightState.ALL_NIGHT -> "$date · Sun stays below the horizon"
                else -> "$date · Sunrise ${day.sunrise?.let(time::format) ?: "—"} · Sunset ${day.sunset?.let(time::format) ?: "—"}"
            }
            val visibleText = if (shortLabels && day.state == DaylightState.RISES_AND_SETS) text.replace("Sunrise ", "↑ ").replace("Sunset ", "↓ ") else text
            views.setTextViewText(R.id.glance_events, visibleText)
            views.setContentDescription(R.id.glance_events, text)
        }
    }

    fun requestPin(context: Context, place: SavedPlace, settings: ClockPreferences = ClockPreferences()): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val extras = Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, widgetViews(context, place, Instant.now(), settings = settings))
        }
        return manager.requestPinAppWidget(ComponentName(context, SolarWidgetProvider::class.java), extras, null)
    }
}
