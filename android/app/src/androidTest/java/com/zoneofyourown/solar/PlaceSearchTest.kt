package com.zoneofyourown.solar

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zoneofyourown.solar.location.parsePhotonPlaces
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaceSearchTest {
    @Test fun readsLongitudeFirstAndKeepsSameNamesInDifferentRegions() {
        val results = parsePhotonPlaces("""{"type":"FeatureCollection","features":[
            {"geometry":{"type":"Point","coordinates":[2.2945,48.85826]},"properties":{"osm_type":"W","osm_id":1,"name":"Tower","city":"Paris","country":"France"}},
            {"geometry":{"type":"Point","coordinates":[-70.5,44.2]},"properties":{"osm_type":"N","osm_id":2,"name":"Tower","city":"Paris","state":"Maine","country":"United States"}}
        ]}""")
        assertEquals(2, results.size)
        assertEquals(48.85826, results[0].coordinates.latitude, 0.00001)
        assertEquals(2.2945, results[0].coordinates.longitude, 0.00001)
        assertEquals("Paris, France", results[0].region)
        assertTrue(results[1].region.contains("Maine"))
        assertNotEquals(results[0].id, results[1].id)
    }

    @Test fun acceptsZeroAndChineseAddressAndSkipsMalformedRecords() {
        val results = parsePhotonPlaces("""{"type":"FeatureCollection","features":[
            {"geometry":{"type":"Point","coordinates":[0,0]},"properties":{"street":"人民路","housenumber":"12","country":"中国"}},
            {"geometry":{"type":"Point","coordinates":[0,91]},"properties":{"name":"Bad latitude"}},
            {"geometry":{"type":"Polygon","coordinates":[]},"properties":{"name":"Wrong shape"}},
            {"geometry":{"type":"Point","coordinates":[null,1]},"properties":{"name":"Missing longitude"}},
            {}
        ]}""")
        assertEquals(1, results.size)
        assertEquals("12 人民路", results.single().name)
        assertEquals(0.0, results.single().coordinates.longitude, 0.0)
        assertEquals("中国", results.single().region)
    }

    @Test fun removesDuplicateIdsAndRejectsNonSearchResponses() {
        val feature = """{"geometry":{"type":"Point","coordinates":[1,2]},"properties":{"osm_type":"N","osm_id":1,"name":"Place"}}"""
        assertEquals(1, parsePhotonPlaces("""{"type":"FeatureCollection","features":[$feature,$feature]}""").size)
        assertTrue(parsePhotonPlaces("""{"type":"FeatureCollection","features":[]}""").isEmpty())
        assertTrue(runCatching { parsePhotonPlaces("""{"error":"Unavailable"}""") }.isFailure)
    }
}
