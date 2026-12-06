package com.kieronquinn.app.smartspacer.plugin.googlehealth.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import com.kieronquinn.app.smartspacer.plugin.googlehealth.R
import kotlin.math.abs

enum class HealthMetric(
    @StringRes val label: Int,
    val icon: String,
    @DrawableRes val iconFilled: Int,
    @DrawableRes val iconOutline: Int = iconFilled
) {
    STEPS(
        R.string.metric_steps,
        "gs_steps_fill1_vd_24",
        R.drawable.gs_steps_fill1_vd_24,
        R.drawable.gs_steps_vd_theme_24
    ),
    RUN_DISTANCE(
        R.string.metric_run_distance,
        "gs_fitbit_run_fill1_vd_24",
        R.drawable.gs_fitbit_run_fill1_vd_24
    ),
    DISTANCE(
        R.string.metric_distance,
        "gs_distance_fill1_vd_24",
        R.drawable.gs_distance_fill1_vd_24,
        R.drawable.gs_distance_vd_theme_24
    ),
    EXERCISE_DAYS(
        R.string.metric_exercise_days,
        "gs_exercise_fill1_vd_theme_24",
        R.drawable.gs_exercise_fill1_vd_theme_24,
        R.drawable.gs_exercise_vd_theme_24
    ),
    ACTIVE_ZONE_MINUTES(
        R.string.metric_active_zone_minutes,
        "gs_azm_fill1_vd_24",
        R.drawable.gs_azm_fill1_vd_24,
        R.drawable.gs_azm_vd_theme_24
    ),
    CALORIES_BURNED(
        R.string.metric_calories_burned,
        "gs_fitbit_calories_fill1_vd_theme_24",
        R.drawable.gs_fitbit_calories_fill1_vd_theme_24,
        R.drawable.gs_fitbit_calories_vd_theme_24
    ),
    FLOORS(
        R.string.metric_floors,
        "gs_floor_fill1_vd_24",
        R.drawable.gs_floor_fill1_vd_24
    ),
    READINESS(
        R.string.metric_readiness,
        "gs_fitbit_readiness_fill1_vd_theme_24",
        R.drawable.gs_fitbit_readiness_fill1_vd_theme_24
    ),
    HEART_RATE(
        R.string.metric_heart_rate,
        "gs_fitbit_heart_rate_fill1_vd_theme_24",
        R.drawable.gs_fitbit_heart_rate_fill1_vd_theme_24,
        R.drawable.gs_fitbit_heart_rate_vd_theme_24
    ),
    CARDIO_LOAD(
        R.string.metric_cardio_load,
        "gs_cardio_load_fill1_vd_theme_24",
        R.drawable.gs_cardio_load_fill1_vd_theme_24,
        R.drawable.gs_cardio_load_vd_theme_24
    ),
    SLEEP(
        R.string.metric_sleep,
        "gs_sleep_auto_fill1_vd_theme_24",
        R.drawable.gs_sleep_auto_fill1_vd_theme_24,
        R.drawable.gs_sleep_auto_vd_theme_24
    ),
    CALORIES(
        R.string.metric_calories,
        "gs_nutrition_fill1_vd_theme_24",
        R.drawable.gs_nutrition_fill1_vd_theme_24,
        R.drawable.gs_nutrition_vd_theme_24
    ),
    HYDRATION(
        R.string.metric_hydration,
        "gs_water_full_fill1_vd_theme_24",
        R.drawable.gs_water_full_fill1_vd_theme_24,
        R.drawable.gs_water_full_vd_theme_24
    ),
    WEIGHT(
        R.string.metric_weight,
        "gs_monitor_weight_fill1_vd_theme_24",
        R.drawable.gs_monitor_weight_fill1_vd_theme_24,
        R.drawable.gs_monitor_weight_vd_theme_24
    );

    companion object {
        private const val ICON_SIZE = 48

        fun forDrawable(context: Context, drawable: Drawable): HealthMetric? {
            val targetBitmap = drawable.toNormalizedBitmap(ICON_SIZE)
            return entries.firstOrNull { metric ->
                val filledBitmap = ContextCompat.getDrawable(context, metric.iconFilled)
                    ?.toNormalizedBitmap(ICON_SIZE)
                if (filledBitmap != null && targetBitmap.matchesIcon(filledBitmap, metric.name)) {
                    return@firstOrNull true
                }
                if (metric.iconOutline != metric.iconFilled) {
                    val outlineBitmap = ContextCompat.getDrawable(context, metric.iconOutline)
                        ?.toNormalizedBitmap(ICON_SIZE)
                    if (outlineBitmap != null && targetBitmap.matchesIcon(outlineBitmap, metric.name)) {
                        return@firstOrNull true
                    }
                }
                false
            }
        }

        private fun Drawable.toNormalizedBitmap(size: Int): Bitmap {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val drawableMut = constantState?.newDrawable()?.mutate() ?: mutate()
            drawableMut.setTint(Color.WHITE)
            drawableMut.setBounds(0, 0, size, size)
            drawableMut.draw(canvas)
            return bitmap
        }

        private fun Bitmap.matchesIcon(other: Bitmap, name: String, maxDiffRatio: Float = 0.05f): Boolean {
            if (width != other.width || height != other.height) return false
            if (sameAs(other)) return true

            val pixels1 = IntArray(width * height)
            val pixels2 = IntArray(width * height)
            getPixels(pixels1, 0, width, 0, 0, width, height)
            other.getPixels(pixels2, 0, width, 0, 0, width, height)

            var diffCount = 0
            val maxDiff = (pixels1.size * maxDiffRatio).toInt()
            for (i in pixels1.indices) {
                val alpha1 = (pixels1[i] ushr 24)
                val alpha2 = (pixels2[i] ushr 24)
                if (abs(alpha1 - alpha2) > 20) {
                    diffCount++
                    if (diffCount > maxDiff) {
                        return false
                    }
                }
            }
            return true
        }
    }
}