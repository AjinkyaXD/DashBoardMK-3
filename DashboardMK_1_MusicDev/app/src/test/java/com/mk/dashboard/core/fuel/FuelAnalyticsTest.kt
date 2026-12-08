package com.mk.dashboard.core.fuel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class FuelAnalyticsTest {
    private val zone = ZoneId.of("UTC")
    private fun day(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()
    private fun e(id: Long, t: Long, odo: Double, l: Double, price: Double, full: Boolean) = FuelEntry(id, t, odo, l, price, full)

    // full 1000 -> partial 1200 (3 L) -> full 1400 (3 L) -> full 1700 (4 L)
    private val entries = listOf(
        e(1, day(2026, 1, 5), 1000.0, 8.0, 100.0, true),
        e(2, day(2026, 1, 20), 1200.0, 3.0, 100.0, false),
        e(3, day(2026, 2, 3), 1400.0, 3.0, 110.0, true),
        e(4, day(2026, 2, 25), 1700.0, 4.0, 110.0, true),
    )

    @Test fun segmentsUseFullToFullWithPartialsIncluded() {
        val s = FuelAnalytics.segments(entries)
        assertEquals(2, s.size)
        assertEquals(400.0, s[0].distanceKm, 1e-9); assertEquals(6.0, s[0].litres, 1e-9)    // 3 + 3, first fill excluded
        assertEquals(300.0, s[1].distanceKm, 1e-9); assertEquals(4.0, s[1].litres, 1e-9)
    }

    @Test fun efficiencyIsWeightedNotAverageOfRatios() {
        val sum = FuelAnalytics.summary(entries, null, null)
        assertEquals((400.0 + 300.0) / (6.0 + 4.0), sum.measuredKmPerL!!, 1e-9)           // 70, not (66.67+75)/2
        assertEquals(75.0, sum.bestKmPerL!!, 1e-9)
        assertEquals(2, sum.segmentCount)
    }

    @Test fun partialFillsBeforeTheFirstFullTankAreIgnored() {
        val list = listOf(e(1, day(2026, 1, 1), 100.0, 2.0, 100.0, false)) + entries
        assertEquals(2, FuelAnalytics.segments(list).size)
    }

    @Test fun noFullToFullPairMeansNoMeasuredEfficiency() {
        val sum = FuelAnalytics.summary(entries.take(2), null, null)
        assertNull(sum.measuredKmPerL); assertNull(sum.bestKmPerL); assertNull(sum.costPerKm)
    }

    @Test fun nonPositiveDistanceSegmentsAreDropped() {
        val bad = listOf(e(1, day(2026, 1, 1), 1000.0, 8.0, 100.0, true), e(2, day(2026, 1, 9), 900.0, 5.0, 100.0, true))
        assertTrue(FuelAnalytics.segments(bad).isEmpty())
    }

    @Test fun periodFilterSumsOnlyThatMonth() {
        val (from, to) = FuelAnalytics.monthRange(YearMonth.of(2026, 2), zone)
        val sum = FuelAnalytics.summary(entries, from, to)
        assertEquals(2, sum.entryCount)
        assertEquals(7.0, sum.litres, 1e-9)
        assertEquals(3.0 * 110 + 4.0 * 110, sum.totalCost, 1e-9)
        assertEquals(110.0, sum.avgPricePerLitre!!, 1e-9)
        assertEquals(2, sum.segmentCount)                       // both segments end in February
        assertEquals(500.0, sum.distanceKm!!, 1e-9)            // 1200 (last fill before Feb) -> 1700
    }

    @Test fun costPerKmComesFromSegments() {
        val sum = FuelAnalytics.summary(entries, null, null)
        assertEquals((3.0 * 100 + 3.0 * 110 + 4.0 * 110) / 700.0, sum.costPerKm!!, 1e-9)
    }

    @Test fun monthlySeriesIsOldestFirstAndZeroFilled() {
        val s = FuelAnalytics.monthlySpend(entries, YearMonth.of(2026, 3), 4, zone)
        assertEquals(listOf(YearMonth.of(2025, 12), YearMonth.of(2026, 1), YearMonth.of(2026, 2), YearMonth.of(2026, 3)), s.map { it.first })
        assertEquals(0.0, s[0].second, 0.0)
        assertEquals(8.0 * 100 + 3.0 * 100, s[1].second, 1e-9)
        assertEquals(0.0, s[3].second, 0.0)
    }
}
