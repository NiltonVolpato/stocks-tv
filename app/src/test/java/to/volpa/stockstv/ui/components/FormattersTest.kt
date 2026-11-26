package to.volpa.stockstv.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattersTest {

    @Test
    fun formatPrice_handlesStandardHighAndSubDollarValues() {
        assertEquals("$213.90", Formatters.formatPrice(213.9))
        assertEquals("$7,182.78", Formatters.formatPrice(7182.78))
        assertEquals("7,182.78", Formatters.formatPrice(7182.78, includeCurrencySymbol = false))
        assertEquals("$0.4521", Formatters.formatPrice(0.4521))
        assertEquals("--", Formatters.formatPrice(Double.NaN))
    }

    @Test
    fun formatSignedValuesAndCombinedBadge() {
        assertEquals("+1.50", Formatters.formatSignedChange(1.5))
        assertEquals("-6.82", Formatters.formatSignedChange(-6.82))
        assertEquals("+0.42%", Formatters.formatSignedPercent(0.42))
        assertEquals("-2.26%", Formatters.formatSignedPercent(-2.26))
        assertEquals("▲ 1.50 (0.42%)", Formatters.formatChangeWithPercent(1.5, 0.42))
        assertEquals("▼ 6.82 (1.37%)", Formatters.formatChangeWithPercent(-6.82, -1.37))
    }

    @Test
    fun formatCompactVolume_scalesThousandsMillionsBillionsTrillions() {
        assertEquals("—", Formatters.formatCompactVolume(null))
        assertEquals("950", Formatters.formatCompactVolume(950L))
        assertEquals("12.50K", Formatters.formatCompactVolume(12_500L))
        assertEquals("53.06M", Formatters.formatCompactVolume(53_060_252L))
        assertEquals("3.47B", Formatters.formatCompactVolume(3_465_619_000L))
        assertEquals("1.20T", Formatters.formatCompactVolume(1_200_000_000_000L))
    }

    @Test
    fun computeRangeFraction_clampsAndHandlesDegenerateSpan() {
        assertEquals(0.5f, Formatters.computeRangeFraction(150.0, 100.0, 200.0), 0.0001f)
        assertEquals(0.0f, Formatters.computeRangeFraction(80.0, 100.0, 200.0), 0.0001f)
        assertEquals(1.0f, Formatters.computeRangeFraction(250.0, 100.0, 200.0), 0.0001f)
        assertEquals(0.5f, Formatters.computeRangeFraction(100.0, 100.0, 100.0), 0.0001f)
    }

    @Test
    fun computeAxisSampleIndices_spreadsEvenlyAcrossSeries() {
        assertEquals(listOf(0, 24, 49, 74, 99), computeAxisSampleIndices(size = 100, count = 5))
        assertEquals(listOf(0, 1, 2), computeAxisSampleIndices(size = 3, count = 5))
        assertEquals(emptyList<Int>(), computeAxisSampleIndices(size = 0, count = 5))
    }
}
