package com.example

import com.example.data.repository.CommunityEventType
import com.example.data.repository.CommunityEventsCatalogue
import com.example.data.repository.DemoCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommunityEventsUnitTest {

    private val rsvpCodeRegex = Regex("""^RSVP-(PU|FM|MT)-\d{4}$""")

    @Test
    fun buildEvents_localizesAreaIncludesAllTypesAndMapsToVerifiedVenues() {
        val events = CommunityEventsCatalogue.buildEvents("Riverwalk (Demo)")

        assertTrue("Expected at least 6 sample community events", events.size >= 6)
        assertTrue(events.any { it.type == CommunityEventType.FARMERS_MARKET })
        assertTrue(events.any { it.type == CommunityEventType.POP_UP })
        assertTrue(events.any { it.type == CommunityEventType.MEETUP })
        assertTrue(events.any { it.title.contains("Riverwalk") })
        assertTrue(events.none { it.title.contains("(Demo)") })

        events.forEach { event ->
            assertNotNull(
                "Event ${event.id} must link to a real DemoCatalogue venue",
                DemoCatalogue.byId(event.place.id),
            )
            val code = CommunityEventsCatalogue.rsvpReferenceCode(event)
            assertTrue("Code $code did not match expected RSVP format", rsvpCodeRegex.matches(code))
        }
    }

    @Test
    fun filterEvents_filtersByTypeSortsPinnedFirstAndHandlesTightRadius() {
        val events = CommunityEventsCatalogue.buildEvents("Central District")

        val marketsOnly = CommunityEventsCatalogue.filterEvents(
            events = events,
            selectedType = CommunityEventType.FARMERS_MARKET,
            maxDistanceKm = 5.0f,
        )
        assertTrue(marketsOnly.isNotEmpty())
        assertTrue(marketsOnly.all { it.type == CommunityEventType.FARMERS_MARKET })
        assertTrue("Pinned market should appear first", marketsOnly.first().isPinned)

        val fallbackRadius = CommunityEventsCatalogue.filterEvents(
            events = events,
            selectedType = CommunityEventType.MEETUP,
            maxDistanceKm = 0.2f,
        )
        assertTrue("Tight radius should gracefully fall back to matching type", fallbackRadius.isNotEmpty())
        assertTrue(fallbackRadius.all { it.type == CommunityEventType.MEETUP })
    }

    @Test
    fun displayGoingCount_incrementsByOneWhenRsvped() {
        val event = CommunityEventsCatalogue.buildEvents("Central District").first()
        assertEquals(event.baseGoingCount, CommunityEventsCatalogue.displayGoingCount(event, isRsvped = false))
        assertEquals(event.baseGoingCount + 1, CommunityEventsCatalogue.displayGoingCount(event, isRsvped = true))
    }
}
