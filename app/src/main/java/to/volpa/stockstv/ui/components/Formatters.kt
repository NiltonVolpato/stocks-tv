package to.volpa.stockstv.ui.components

import to.volpa.stockstv.data.model.TimeRange
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object Formatters {

    fun formatPrice(price: Double, includeCurrencySymbol: Boolean = true): String {
        if (!price.isFinite()) return "--"
        val pattern = when {
            abs(price) >= 1000.0 -> "#,##0.00"
            abs(price) >= 1.0 -> "0.00"
            abs(price) == 0.0 -> "0.00"
            else -> "0.0000"
        }
        val formatted = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(price)
        return if (includeCurrencySymbol) "$$formatted" else formatted
    }

    fun formatSignedChange(change: Double): String {
        if (!change.isFinite()) return "--"
        val sign = if (change >= 0.0) "+" else "-"
        val absolute = abs(change)
        val pattern = when {
            absolute >= 1000.0 -> "#,##0.00"
            absolute >= 1.0 || absolute == 0.0 -> "0.00"
            else -> "0.000"
        }
        val formatted = DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(absolute)
        return "$sign$formatted"
    }

    fun formatSignedPercent(percent: Double): String {
        if (!percent.isFinite()) return "--"
        val sign = if (percent >= 0.0) "+" else "-"
        val formatted = DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(abs(percent))
        return "$sign$formatted%"
    }

    fun formatChangeWithPercent(change: Double, percent: Double): String {
        val arrow = if (change >= 0.0) "▲" else "▼"
        val absChange = abs(change)
        val changePattern = if (absChange >= 1000.0) "#,##0.00" else "0.00"
        val formattedChange = DecimalFormat(changePattern, DecimalFormatSymbols(Locale.US)).format(absChange)
        val formattedPercent = DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(abs(percent))
        return "$arrow $formattedChange ($formattedPercent%)"
    }

    fun formatCompactVolume(volume: Long?): String {
        if (volume == null || volume < 0L) return "—"
        return when {
            volume >= 1_000_000_000_000L -> formatScaled(volume / 1_000_000_000_000.0, "T")
            volume >= 1_000_000_000L -> formatScaled(volume / 1_000_000_000.0, "B")
            volume >= 1_000_000L -> formatScaled(volume / 1_000_000.0, "M")
            volume >= 1_000L -> formatScaled(volume / 1_000.0, "K")
            else -> DecimalFormat("#,##0", DecimalFormatSymbols(Locale.US)).format(volume)
        }
    }

    fun formatAxisPrice(price: Double): String {
        if (!price.isFinite()) return ""
        val pattern = when {
            abs(price) >= 1000.0 -> "#,##0"
            abs(price) >= 10.0 -> "0.00"
            abs(price) >= 1.0 -> "0.00"
            else -> "0.000"
        }
        return DecimalFormat(pattern, DecimalFormatSymbols(Locale.US)).format(price)
    }

    fun formatAxisTimestamp(
        epochSeconds: Long,
        timeRange: TimeRange,
        timezoneId: String? = null,
    ): String {
        val pattern = when (timeRange) {
            TimeRange.ONE_DAY -> "h:mm a"
            TimeRange.FIVE_DAYS -> "EEE ha"
            TimeRange.ONE_MONTH, TimeRange.SIX_MONTHS, TimeRange.YEAR_TO_DATE -> "MMM d"
            TimeRange.ONE_YEAR -> "MMM ''yy"
            TimeRange.FIVE_YEARS -> "yyyy"
        }
        val formatter = SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = timezoneId?.let { TimeZone.getTimeZone(it) } ?: TimeZone.getDefault()
        }
        return formatter.format(Date(epochSeconds * 1000L))
    }

    fun formatUpdatedTime(epochMillis: Long, timezoneId: String? = null): String {
        val formatter = SimpleDateFormat("h:mm a", Locale.US).apply {
            if (timezoneId != null) {
                timeZone = TimeZone.getTimeZone(timezoneId)
            }
        }
        return formatter.format(Date(epochMillis))
    }

    fun computeRangeFraction(current: Double, low: Double, high: Double): Float {
        if (!current.isFinite() || !low.isFinite() || !high.isFinite()) return 0.5f
        val span = high - low
        if (span <= 0.0) return 0.5f
        return ((current - low) / span).toFloat().coerceIn(0f, 1f)
    }

    private fun formatScaled(value: Double, suffix: String): String {
        val formatted = DecimalFormat("0.00", DecimalFormatSymbols(Locale.US)).format(value)
        return "$formatted$suffix"
    }
}
