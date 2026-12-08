package com.mk.dashboard.core.fuel

import java.time.YearMonth
import java.time.ZoneId

/** Distance between two consecutive FULL-tank fills and the litres needed to refill: a MEASURED efficiency sample. */
data class EfficiencySegment(val endMs: Long, val distanceKm: Double, val litres: Double, val cost: Double) {
    val kmPerL: Double get() = distanceKm / litres
}

data class FuelSummary(
    val entryCount: Int = 0,
    val totalCost: Double = 0.0,
    val litres: Double = 0.0,
    val avgPricePerLitre: Double? = null,
    /** Odometer distance covered up to the last refuel in the period. Approximate by nature. */
    val distanceKm: Double? = null,
    /** Weighted full-to-full efficiency: total km / total litres over the period's segments. */
    val measuredKmPerL: Double? = null,
    val bestKmPerL: Double? = null,
    val costPerKm: Double? = null,
    val segmentCount: Int = 0,
)

object FuelAnalytics {

    /**
     * Full-to-full method. A segment ends at each full-tank entry that follows an earlier full-tank entry.
     * Litres = every fill after the earlier full tank, up to and including this one (the earlier fill itself is excluded).
     * Partial fills before the first full tank are ignored. Non-positive distances are dropped.
     */
    fun segments(entries: List<FuelEntry>): List<EfficiencySegment> {
        val sorted = entries.sortedWith(compareBy({ it.timestampMs }, { it.odometerKm }))
        val out = mutableListOf<EfficiencySegment>()
        var prevFull: FuelEntry? = null
        var litres = 0.0
        var cost = 0.0
        for (e in sorted) {
            val base = prevFull
            if (base == null) {
                if (e.fullTank) { prevFull = e; litres = 0.0; cost = 0.0 }
                continue
            }
            litres += e.litres
            cost += e.totalCost
            if (e.fullTank) {
                val distance = e.odometerKm - base.odometerKm
                if (distance > 0 && litres > 0) out += EfficiencySegment(e.timestampMs, distance, litres, cost)
                prevFull = e; litres = 0.0; cost = 0.0
            }
        }
        return out
    }

    /** [fromMs] inclusive, [toMs] exclusive; null = unbounded. */
    fun summary(entries: List<FuelEntry>, fromMs: Long?, toMs: Long?): FuelSummary {
        fun inRange(t: Long) = (fromMs == null || t >= fromMs) && (toMs == null || t < toMs)
        val sorted = entries.sortedWith(compareBy({ it.timestampMs }, { it.odometerKm }))
        val inPeriod = sorted.filter { inRange(it.timestampMs) }
        val totalCost = inPeriod.sumOf { it.totalCost }
        val litres = inPeriod.sumOf { it.litres }

        val distance = if (inPeriod.isEmpty()) null else {
            val baseline = sorted.lastOrNull { fromMs != null && it.timestampMs < fromMs } ?: inPeriod.first()
            (inPeriod.last().odometerKm - baseline.odometerKm).takeIf { it > 0 }
        }

        val segs = segments(entries).filter { inRange(it.endMs) }
        val segKm = segs.sumOf { it.distanceKm }
        val segL = segs.sumOf { it.litres }
        return FuelSummary(
            entryCount = inPeriod.size,
            totalCost = totalCost,
            litres = litres,
            avgPricePerLitre = if (litres > 0) totalCost / litres else null,
            distanceKm = distance,
            measuredKmPerL = if (segs.isNotEmpty() && segL > 0) segKm / segL else null,
            bestKmPerL = segs.maxOfOrNull { it.kmPerL },
            costPerKm = if (segs.isNotEmpty() && segKm > 0) segs.sumOf { it.cost } / segKm else null,
            segmentCount = segs.size,
        )
    }

    /** Spend per month for the [months] months ending at [last], oldest first. */
    fun monthlySpend(entries: List<FuelEntry>, last: YearMonth, months: Int, zone: ZoneId): List<Pair<YearMonth, Double>> =
        (months - 1 downTo 0).map { back ->
            val ym = last.minusMonths(back.toLong())
            val (from, to) = monthRange(ym, zone)
            ym to entries.filter { it.timestampMs in from until to }.sumOf { it.totalCost }
        }

    fun monthRange(ym: YearMonth, zone: ZoneId): Pair<Long, Long> =
        ym.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli() to
            ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()

    fun yearRange(year: Int, zone: ZoneId): Pair<Long, Long> =
        java.time.LocalDate.of(year, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli() to
            java.time.LocalDate.of(year + 1, 1, 1).atStartOfDay(zone).toInstant().toEpochMilli()
}
