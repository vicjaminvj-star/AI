package com.example.data.remote

import com.example.data.model.NeighbourhoodPlace
import com.example.data.repository.DemoCatalogue
import org.json.JSONObject

/**
 * Maps the live Haggler API's matchedPlaces onto the existing Android Brain's
 * place model. Unknown IDs are ignored (never substituted with demo inventory).
 * Live records intentionally carry no invented ratings, offers, hours, or HC.
 */
object HagglerPlaceMapper {
    fun map(response: HagglerAskResponse): List<NeighbourhoodPlace> {
        val places = response.payload.optJSONArray("matchedPlaces") ?: return emptyList()
        return buildList {
            for (index in 0 until places.length()) {
                val item = places.optJSONObject(index) ?: continue
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = item.optString("name").takeIf { it.isNotBlank() } ?: continue
                val categoryText = item.optString("category", item.optString("categoryLabel", "Shopping"))
                val category = when {
                    categoryText.contains("coffee", true) || categoryText.contains("cafe", true) || categoryText.contains("café", true) -> com.example.data.model.PlaceCategory.CAFE
                    categoryText.contains("bakery", true) -> com.example.data.model.PlaceCategory.BAKERY
                    categoryText.contains("event", true) -> com.example.data.model.PlaceCategory.EVENT
                    categoryText.contains("wellness", true) || categoryText.contains("lifestyle", true) -> com.example.data.model.PlaceCategory.WELLNESS
                    else -> com.example.data.model.PlaceCategory.SHOPPING
                }
                val address = item.optString("address").takeIf { it.isNotBlank() } ?: item.optString("locality", "Address unavailable")
                val hours = item.optString("openingHoursIst").takeIf { it.isNotBlank() } ?: "Hours unavailable"
                val description = item.optString("description").takeIf { it.isNotBlank() } ?: "Verified Haggler merchant listing."
                add(
                    NeighbourhoodPlace(
                        id = id,
                        name = name,
                        category = category,
                        distanceKm = item.optDouble("distanceMeters", Double.NaN).takeIf { it.isFinite() && it >= 0 }?.div(1000.0) ?: 0.0,
                        rating = item.optDouble("ratingAverage", 0.0).coerceIn(0.0, 5.0),
                        reviewCount = item.optInt("reviewCount", 0).coerceAtLeast(0),
                        imageResId = DemoCatalogue.allPlaces.firstOrNull { it.id == id }?.imageResId ?: 0,
                        address = address,
                        hours = hours,
                        noiseLevel = "Not specified",
                        wifiInfo = "Check with merchant",
                        priceTier = "Price varies",
                        offer = com.example.data.model.PlaceOffer(
                            type = com.example.data.model.OfferType.DISCOUNT,
                            badgeValue = "No verified offer",
                            badgeSuffix = "",
                            verifiedVisit = false,
                            termsNote = "No reward or offer is asserted by this integration.",
                        ),
                        description = description,
                        highlights = emptyList(),
                        suggestedStayMinutes = 30,
                        suggestedStayLabel = "About 30 min",
                        mapX = 0.5f,
                        mapY = 0.5f,
                        tags = listOf(category.label, "local", "haggler"),
                        isDemoData = false,
                    )
                )
            }
        }
    }
}
