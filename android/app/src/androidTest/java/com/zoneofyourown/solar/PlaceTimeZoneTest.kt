package com.zoneofyourown.solar

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zoneofyourown.solar.location.parsePlaceTimeZone
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class PlaceTimeZoneTest {
    @Test fun keepsTheNamedZoneSoWinterAndSummerUseTheirOwnOffsets() {
        val zone = ZoneId.of(parsePlaceTimeZone("""{"timezone":"Europe/Paris","current_utc_offset_seconds":3600}"""))
        assertEquals(3600, zone.rules.getOffset(Instant.parse("2026-01-15T12:00:00Z")).totalSeconds)
        assertEquals(7200, zone.rules.getOffset(Instant.parse("2026-07-15T12:00:00Z")).totalSeconds)
    }

    @Test fun supportsQuarterHourOffsets() {
        val zone = ZoneId.of(parsePlaceTimeZone("""{"timezone":"Asia/Kathmandu"}"""))
        assertEquals(20_700, zone.rules.getOffset(Instant.parse("2026-11-18T12:00:00Z")).totalSeconds)
    }

    @Test fun rejectsMissingUnknownOrFixedOffsetResponses() {
        for (json in listOf("{}", "null", "not json", """{"timezone":null}""", """{"timezone":"No/Such_Place"}""", """{"timezone":"+02:00"}""")) {
            assertTrue("Must reject: $json", runCatching { parsePlaceTimeZone(json) }.isFailure)
        }
    }
}
