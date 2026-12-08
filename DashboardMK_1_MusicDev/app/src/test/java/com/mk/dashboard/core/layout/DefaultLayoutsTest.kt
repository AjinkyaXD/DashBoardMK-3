package com.mk.dashboard.core.layout

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultLayoutsTest {
    private val widgets = DefaultLayouts.cluster(profileId = 7)

    @Test fun everyWidgetFitsTheGrid() {
        widgets.forEach { assertTrue("${it.typeId} ${it.rect}", GridLayout.fits(it.rect)) }
    }

    @Test fun noWidgetsOverlap() {
        for (i in widgets.indices) for (j in i + 1 until widgets.size) {
            assertTrue(
                "${widgets[i].typeId} overlaps ${widgets[j].typeId}",
                !widgets[i].rect.overlaps(widgets[j].rect)
            )
        }
    }

    @Test fun onlyKnownBuiltinTypesAreUsed() {
        widgets.forEach { assertTrue(it.typeId, it.typeId in WidgetTypes.BUILTIN) }
    }

    @Test fun reproducesTheReferenceCluster() {
        assertEquals(1, widgets.count { it.typeId == WidgetTypes.SPEEDOMETER_ARC })
        assertEquals(1, widgets.count { it.typeId == WidgetTypes.GEAR_SUGGESTION })
        assertEquals(
            setOf("range", "avg_speed", "trip", "odometer"),
            widgets.filter { it.typeId == WidgetTypes.INFO_PANEL }.map { it.config["metric"] }.toSet()
        )
    }

    @Test fun temporaryIdsAreNegativeAndUnique() {
        assertTrue(widgets.all { it.id < 0 })
        assertEquals(widgets.size, widgets.map { it.id }.toSet().size)
        assertTrue(widgets.all { it.profileId == 7L })
    }
}
