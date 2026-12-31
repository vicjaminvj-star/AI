package com.example.data.remote

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HagglerPlaceMapperTest {
    @Test fun mapsLivePlaceWithoutInventingRewardOrDemoFlag() {
        val response = HagglerAskResponse(
            ok = true,
            source = "inventory_search",
            matchedPlaceIds = listOf("live-shop-1"),
            payload = JSONObject().put("matchedPlaces", JSONArray().put(
                JSONObject()
                    .put("id", "live-shop-1")
                    .put("name", "Local Shop")
                    .put("category", "Shopping")
                    .put("distanceMeters", 850)
                    .put("ratingAverage", 4.2)
                    .put("reviewCount", 12)
                    .put("address", "Main Road")
            )),
        )
        val place = HagglerPlaceMapper.map(response).single()
        assertEquals("live-shop-1", place.id)
        assertEquals("Local Shop", place.name)
        assertEquals(0.85, place.distanceKm, 0.001)
        assertFalse(place.isDemoData)
        assertEquals("No verified offer", place.offer.badgeValue)
    }

    @Test fun emptyLiveCatalogueStaysEmpty() {
        val response = HagglerAskResponse(true, "inventory_search", emptyList(), JSONObject().put("matchedPlaces", JSONArray()))
        assertEquals(emptyList<Any>(), HagglerPlaceMapper.map(response))
    }
}
