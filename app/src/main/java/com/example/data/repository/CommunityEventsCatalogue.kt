package com.example.data.repository

import com.example.data.model.NeighbourhoodPlace

enum class CommunityEventType(val label: String, val filterLabel: String, val badgeLabel: String) {
    POP_UP(label = "Pop-Up", filterLabel = "Pop-Ups", badgeLabel = "WEEKEND POP-UP"),
    FARMERS_MARKET(label = "Market", filterLabel = "Markets", badgeLabel = "FARMERS MARKET"),
    MEETUP(label = "Meetup", filterLabel = "Meetups", badgeLabel = "MEETUP"),
}

data class CommunityEventItem(
    val id: String,
    val title: String,
    val type: CommunityEventType,
    val dateTimeLabel: String,
    val hostLabel: String,
    val summary: String,
    val distanceKm: Double,
    val place: NeighbourhoodPlace,
    val baseGoingCount: Int,
    val capacityLabel: String,
    val bulletinNote: String,
    val isPinned: Boolean = false,
)

/**
 * Sample localized community events and bulletin board entries tied to real
 * [DemoCatalogue] venues. Clearly labelled as illustrative sample posts in UI.
 */
object CommunityEventsCatalogue {

    fun buildEvents(neighbourhoodLabel: String): List<CommunityEventItem> {
        val cleanArea = neighbourhoodLabel
            .replace("(Demo)", "", ignoreCase = true)
            .trim()
            .ifEmpty { "Central District" }

        val defs = listOf(
            EventDef(
                id = "evt_sunlit_farmers_market",
                title = "$cleanArea Saturday Farmers Market",
                type = CommunityEventType.FARMERS_MARKET,
                dateTimeLabel = "Sat · 08:30 – 13:00",
                hostLabel = "Glasshouse Growers Co-op",
                summary = "Seasonal heirloom produce, raw honey, micro-roaster tastings, and sourdough stalls.",
                placeId = "courtyard_design_market",
                baseGoingCount = 68,
                capacityLabel = "Free entry",
                bulletinNote = "Bring a tote bag · Acoustic folk at 10:30",
                isPinned = true,
            ),
            EventDef(
                id = "evt_linen_weekend_popup",
                title = "Independent Makers & Linen Pop-Up",
                type = CommunityEventType.POP_UP,
                dateTimeLabel = "Sat–Sun · 11:00 – 17:30",
                hostLabel = "Atelier Linen Collective",
                summary = "Weekend showcase of small-batch ceramics, botanical candles, and hand-dyed textiles.",
                placeId = "atelier_linen",
                baseGoingCount = 41,
                capacityLabel = "Open studio",
                bulletinNote = "Meet 8 local designers · Gift wrapping on site",
                isPinned = true,
            ),
            EventDef(
                id = "evt_morning_coffee_meetup",
                title = "Quiet Builders & Creators Coffee",
                type = CommunityEventType.MEETUP,
                dateTimeLabel = "Sun · 09:30 – 11:00",
                hostLabel = "$cleanArea Neighbours",
                summary = "Casual table meetup for designers, writers, and remote folks swapping project notes.",
                placeId = "brewlane_cafe",
                baseGoingCount = 19,
                capacityLabel = "25 spots",
                bulletinNote = "Look for the blue notebook on the window bench",
            ),
            EventDef(
                id = "evt_garden_harvest_market",
                title = "Sunday Botanical & Herb Market",
                type = CommunityEventType.FARMERS_MARKET,
                dateTimeLabel = "Sun · 10:00 – 15:00",
                hostLabel = "Conservatory Urban Farm",
                summary = "Fresh cut flowers, potted culinary herbs, loose-leaf teas, and backyard compost tips.",
                placeId = "garden_house_cafe",
                baseGoingCount = 52,
                capacityLabel = "Free entry",
                bulletinNote = "Free herb planting demo at 12:00",
            ),
            EventDef(
                id = "evt_ceramics_seconds_popup",
                title = "Mercer Studio Seconds & Glaze Pop-Up",
                type = CommunityEventType.POP_UP,
                dateTimeLabel = "Sat · 12:00 – 16:30",
                hostLabel = "Mercer Ceramic Studio",
                summary = "One-off stoneware mugs, bowls, and sample glazes at neighbour-friendly studio prices.",
                placeId = "mercer_ceramics",
                baseGoingCount = 34,
                capacityLabel = "Early arrival",
                bulletinNote = "Wheel-throwing Q&A every hour",
            ),
            EventDef(
                id = "evt_vinyl_neighbour_meetup",
                title = "Evening Vinyl & Tea Listening Meetup",
                type = CommunityEventType.MEETUP,
                dateTimeLabel = "Sat · 18:00 – 20:00",
                hostLabel = "Elmwood Listening Club",
                summary = "Bring a favourite record side and unwind over oolong flights with local music fans.",
                placeId = "solace_listening_hour",
                baseGoingCount = 16,
                capacityLabel = "22 seats",
                bulletinNote = "Mellow ambient & jazz records this week",
            ),
        )

        return defs.mapNotNull { d ->
            val place = DemoCatalogue.byId(d.placeId) ?: return@mapNotNull null
            CommunityEventItem(
                id = d.id,
                title = d.title,
                type = d.type,
                dateTimeLabel = d.dateTimeLabel,
                hostLabel = d.hostLabel,
                summary = d.summary,
                distanceKm = place.distanceKm,
                place = place,
                baseGoingCount = d.baseGoingCount,
                capacityLabel = d.capacityLabel,
                bulletinNote = d.bulletinNote,
                isPinned = d.isPinned,
            )
        }
    }

    fun filterEvents(
        events: List<CommunityEventItem>,
        selectedType: CommunityEventType?,
        maxDistanceKm: Float,
    ): List<CommunityEventItem> {
        val byType = if (selectedType == null) events else events.filter { it.type == selectedType }
        val inRadius = byType.filter { it.distanceKm <= maxDistanceKm.toDouble() }
        // Keep the board helpful if the user chooses a very tight radius
        return inRadius.ifEmpty { byType }
            .sortedWith(compareByDescending<CommunityEventItem> { it.isPinned }.thenBy { it.distanceKm })
    }

    fun displayGoingCount(event: CommunityEventItem, isRsvped: Boolean): Int =
        event.baseGoingCount + if (isRsvped) 1 else 0

    fun rsvpReferenceCode(event: CommunityEventItem): String {
        val tag = when (event.type) {
            CommunityEventType.POP_UP -> "PU"
            CommunityEventType.FARMERS_MARKET -> "FM"
            CommunityEventType.MEETUP -> "MT"
        }
        val hash = (event.id.hashCode() and 0x7FFFFFFF) % 9000 + 1000
        return "RSVP-$tag-$hash"
    }

    private data class EventDef(
        val id: String,
        val title: String,
        val type: CommunityEventType,
        val dateTimeLabel: String,
        val hostLabel: String,
        val summary: String,
        val placeId: String,
        val baseGoingCount: Int,
        val capacityLabel: String,
        val bulletinNote: String,
        val isPinned: Boolean = false,
    )
}
