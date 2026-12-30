package com.kieronquinn.app.smartspacer.plugin.uber.notifications

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.service.notification.StatusBarNotification
import android.util.Log
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.RemoteViews
import android.widget.TextView
import androidx.core.graphics.drawable.toBitmap
import com.kieronquinn.app.smartspacer.plugin.uber.R
import com.kieronquinn.app.smartspacer.plugin.uber.UberPlugin.Companion.PACKAGE_NAME
import com.kieronquinn.app.smartspacer.plugin.uber.model.NotificationData
import kotlin.math.roundToInt

private const val LEGACY_LAYOUT = "ub__rich_notification_custom_big"
private const val LEGACY_TITLE = "ub__rich_notification_title"
private const val LEGACY_SUBTITLE = "ub__rich_notification_subtitle"
private const val LEGACY_EXPANDED_TITLE = "ub__rich_notification_expanded_title"
private const val LEGACY_EXPANDED_SUBTITLE = "ub__rich_notification_expanded_subtitle"
private const val LEGACY_DRIVER = "ub__rich_notification_big_left_image"
private const val LEGACY_CAR = "ub__rich_notification_big_right_image"
private const val TRIP_LAYOUT = "ub__ooa_layout_rider_trip_expanded"
private const val TRIP_HEADER = "ub__ooa_layout_expanded_rider_trip_header"
private const val TRIP_BODY = "ub__ooa_layout_expanded_rider_trip_body"
private const val TRIP_TEXT = "ub__ooa_element_text"
private const val TRIP_PROGRESS = "ub__ooa_layout_rider_trip_expanded_progress_container"
private const val TRIP_SIMPLE_PROGRESS = "ub__ooa_element_simple_progress"
private const val TRIP_ACCESSORY = "ub__ooa_layout_rider_trip_expanded_accessory_container"
private const val TRIP_DRIVER = "ub__ooa_element_expanded_driver_image"
private const val TRIP_CAR = "ub__ooa_element_expanded_vehicle_image"
private const val TRIP_VEHICLE_PLATE = "ub__ooa_element_expanded_vehicle_plate"
private const val TRIP_VEHICLE_MODEL = "ub__ooa_element_expanded_vehicle_model"
private const val EXPANDED_EDGE_DISTANCE = "progress_bar_expanded_screen_edges_distance_s"
private const val DEFAULT_EDGE_DISTANCE_DP = 110

internal fun RemoteViews.parseCustomUberRide(
    context: Context,
    notification: StatusBarNotification
): NotificationData? {
    return try {
        val uberContext = context.createPackageContext(PACKAGE_NAME, Context.CONTEXT_IGNORE_SECURITY)
        val layout = uberContext.resources.getResourceEntryName(layoutId)
        if (layout != TRIP_LAYOUT && layout != LEGACY_LAYOUT) return null

        val root = apply(uberContext, null)
        val currentLayout = layout == TRIP_LAYOUT
        val title: String
        val subtitle: String
        val expandedTitle: String?
        val expandedSubtitle: String?
        val progressView: View?
        if (currentLayout) {
            // The header and body reuse the same text ID.
            title = root.tripText(uberContext, TRIP_HEADER) ?: return null
            subtitle = root.tripText(uberContext, TRIP_BODY).orEmpty()
            val accessory = root.visibleView<View>(uberContext, TRIP_ACCESSORY)
            expandedTitle = accessory?.visibleText(uberContext, TRIP_VEHICLE_PLATE)
            expandedSubtitle = accessory?.visibleText(uberContext, TRIP_VEHICLE_MODEL)
            progressView = root.visibleView<View>(uberContext, TRIP_PROGRESS)
        } else {
            val compactTitle = root.visibleText(uberContext, LEGACY_TITLE)
            val compactSubtitle = root.visibleText(uberContext, LEGACY_SUBTITLE)
            expandedTitle = root.visibleText(uberContext, LEGACY_EXPANDED_TITLE)
                ?: compactTitle ?: return null
            expandedSubtitle = root.visibleText(uberContext, LEGACY_EXPANDED_SUBTITLE)
                ?: compactSubtitle.orEmpty()
            title = compactTitle ?: expandedTitle
            subtitle = compactSubtitle ?: expandedSubtitle
            progressView = root
        }
        val progress = progressView?.tripProgress(uberContext)
        if (!currentLayout && progress == null) return null

        NotificationData(
            notification = notification,
            icon = notification.uberIcon(context),
            title = title,
            subtitle = subtitle,
            progress = progress,
            progressCar = progressView?.tripImage(uberContext, "progress_bar_indicator"),
            driver = root.tripImage(uberContext, if (currentLayout) TRIP_DRIVER else LEGACY_DRIVER),
            car = root.tripImage(uberContext, if (currentLayout) TRIP_CAR else LEGACY_CAR),
            expandedTitle = expandedTitle,
            expandedSubtitle = expandedSubtitle
        )
    } catch (e: Exception) {
        Log.d("UberNotificationFallbacks", "Error parsing custom Uber ride notification", e)
        null
    }
}

private fun StatusBarNotification.uberIcon(context: Context): Icon {
    return notification.smallIcon ?: Icon.createWithResource(context, R.drawable.ic_uber)
}

private fun View.tripText(context: Context, container: String): String? {
    return visibleView<View>(context, container)?.visibleText(context, TRIP_TEXT)
}

private fun View.visibleText(context: Context, name: String): String? {
    return visibleView<TextView>(context, name)?.text?.toString()?.takeIf { it.isNotBlank() }
}

private fun View.tripImage(context: Context, name: String): Bitmap? {
    val drawable = visibleView<ImageView>(context, name)?.drawable ?: return null
    if (drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) return null
    return try {
        drawable.toBitmap()
    } catch (e: Exception) {
        Log.d("UberNotificationFallbacks", "Error reading optional Uber artwork", e)
        null
    }
}

private fun View.tripProgress(context: Context): Float? {
    visibleView<FrameLayout>(context, "progress_bar_filled")?.let { bar ->
        val metrics = context.resources.displayMetrics
        val edgeId = context.resources.getIdentifier(EXPANDED_EDGE_DISTANCE, "dimen", PACKAGE_NAME)
        val edges = if (edgeId != 0) {
            context.resources.getDimensionPixelSize(edgeId)
        } else {
            (DEFAULT_EDGE_DISTANCE_DP * metrics.density).roundToInt()
        }
        if (bar.paddingLeft >= 0) {
            progressFraction(bar.paddingLeft, metrics.widthPixels - edges)?.let { return it }
        }
    }
    val bar = visibleView<ProgressBar>(context, TRIP_SIMPLE_PROGRESS) ?: return null
    if (bar.isIndeterminate) return null
    return progressFraction(bar.progress, bar.max)
}

private fun progressFraction(value: Int, max: Int): Float? {
    if (max <= 0) return null
    return value.coerceIn(0, max) / max.toFloat()
}

private inline fun <reified T : View> View.visibleView(context: Context, name: String): T? {
    val id = context.resources.getIdentifier(name, "id", PACKAGE_NAME)
    if (id == 0) return null
    val found = findViewById<View>(id) as? T ?: return null
    var current: View? = found
    while (current != null) {
        if (current.visibility != View.VISIBLE) return null
        if (current === this) return found
        current = current.parent as? View
    }
    return null
}
