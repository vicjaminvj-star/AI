package com.example.data.repository

import com.example.data.model.ConciergePlan
import com.example.data.model.ConversationEntry
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.OfferType
import com.example.data.model.PlaceCategory
import com.example.data.model.PlanStop
import com.example.data.model.UserPreferences
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.UUID

/**
 * Placeholder sample implementation used while Firebase AI Logic is disabled.
 * Every response is clearly labelled as a demonstration preview using
 * illustrative neighbourhood listings.
 */
class PlaceholderAiRepository : AiRepository {
    override val isLiveAiConnected: Boolean = false

    override suspend fun interpretQuery(
        query: String,
        preferences: UserPreferences,
        previousEntry: ConversationEntry?,
    ): ConversationEntry {
        // Gentle pause so the organic AI sculpture animation communicates thoughtful response
        delay(550L)

        val lower = query.lowercase(Locale.US)
        val distanceMatch = Regex("""(\d+(?:\.\d+)?)\s*km""").find(lower)
        val requestedMaxKm = distanceMatch?.groupValues?.getOrNull(1)?.toFloatOrNull()
            ?: preferences.maxDistanceKm

        val pool = DemoCatalogue.allPlaces
            .filter { it.distanceKm <= maxOf(requestedMaxKm, 2.0f) || requestedMaxKm >= 2.5f }
            .ifEmpty { DemoCatalogue.allPlaces }

        val wantsShopping = listOf("shop", "deal", "discount", "boutique", "ceramic", "gift", "linen", "buy")
            .any { it in lower }
        val wantsEvents = listOf("event", "happening", "around", "today", "market", "music", "tonight", "weekend")
            .any { it in lower }
        val wantsMoreLike = "more like" in lower || "similar" in lower || "another" in lower
        val wantsCloser = "closer" in lower || "nearest" in lower || "walk" in lower || "under 1" in lower
        val wantsQuiet = "quiet" in lower || "work" in lower || "focus" in lower || "laptop" in lower ||
            "study" in lower || preferences.preferQuietWorkspaces
        val wantsRewards = "reward" in lower || "hc" in lower || "coin" in lower || "offer" in lower ||
            preferences.prioritiseRewards
        val wantsDessert = "pastry" in lower || "bakery" in lower || "dessert" in lower || "croissant" in lower

        val scored = pool.map { place ->
            var score = 0.0
            if (wantsShopping && place.category == PlaceCategory.SHOPPING) score += 6.0
            if (wantsEvents && place.category == PlaceCategory.EVENT) score += 6.0
            if (wantsDessert && place.category == PlaceCategory.BAKERY) score += 7.0
            if (!wantsShopping && !wantsEvents && place.category == PlaceCategory.CAFE) score += 5.0
            if (wantsQuiet && place.tags.any { it in listOf("quiet", "work", "calm") }) score += 2.5
            if (wantsRewards && place.offer.type == OfferType.REWARD_HC) score += 1.6
            if (wantsRewards && place.offer.verifiedVisit) score += 1.2
            if (wantsCloser) score += (3.0 - place.distanceKm).coerceAtLeast(0.0) * 2.0
            if (wantsMoreLike && previousEntry != null && place.id !in previousEntry.recommendedPlaceIds) {
                score += 3.2
            }
            if (lower.contains("garden") && place.id == "garden_house_cafe") score += 4.0
            if (lower.contains("brewlane") && place.id == "brewlane_cafe") score += 4.0
            score += place.rating * 0.6
            place to score
        }.sortedByDescending { it.second }.map { it.first }

        val picked = scored.take(3)
        val summary = buildString {
            when {
                wantsShopping -> append("Here are 3 sample neighbourhood boutiques with illustrative deals near you:")
                wantsEvents -> append("Here’s what’s happening in the sample neighbourhood guide today:")
                wantsDessert -> append("Here are 3 calm spots pairing pastries, coffee, and sample offers:")
                wantsMoreLike -> append("Keeping your preferences in mind, here are 3 more nearby sample picks:")
                else -> append("Here are 3 great cafés near you for a focused work session, with sample offers:")
            }
        }

        val chips = when {
            wantsShopping -> listOf("Plan a shopping trip", "More like this", "Show on map")
            wantsEvents -> listOf("Plan today’s route", "More like this", "Show on map")
            else -> listOf("Plan a café hop", "More like this", "Show on map")
        }

        return ConversationEntry(
            id = UUID.randomUUID().toString(),
            query = query.trim(),
            responseSummary = summary,
            recommendedPlaceIds = picked.map { it.id },
            followUpChips = chips,
            isDemoResponse = true,
        )
    }

    override suspend fun buildPlan(
        queryContext: String,
        places: List<NeighbourhoodPlace>,
        preferences: UserPreferences,
    ): ConciergePlan {
        delay(480L)
        val lower = queryContext.lowercase(Locale.US)
        val ordered = places.ifEmpty { DemoCatalogue.allPlaces.take(3) }.take(4)

        val isShopping = ordered.any { it.category == PlaceCategory.SHOPPING } || "shop" in lower
        val isEvent = ordered.any { it.category == PlaceCategory.EVENT } || "event" in lower || "happening" in lower

        val title = when {
            isShopping -> "Your Shopping Plan"
            isEvent -> "Your Neighbourhood Loop"
            else -> "Your Café Plan"
        }
        val subtitle = when {
            isShopping -> "A curated independent boutique route near you"
            isEvent -> "A relaxed local discovery walk with sample stops"
            else -> "A quiet, productive café hop near you"
        }

        val stops = ordered.mapIndexed { index, place ->
            PlanStop(
                stopId = "${place.id}_$index",
                place = place,
                estimatedLegKm = if (index == 0) place.distanceKm else (place.distanceKm * 0.95).coerceAtLeast(0.6),
                estimatedStayMinutes = place.suggestedStayMinutes,
                stayLabel = place.suggestedStayLabel,
                travelTip = if (index == 0) {
                    "Start here · ${place.hours}"
                } else {
                    "~${(8 + index * 4)} min pleasant walk from stop $index"
                },
            )
        }

        return ConciergePlan(
            id = "plan_${System.currentTimeMillis()}",
            title = title,
            subtitle = subtitle,
            categoryLabel = if (isShopping) "Shopping" else if (isEvent) "Local Events" else "Café Hop",
            stops = stops,
            isSaved = false,
            isDemoAiGenerated = true,
        )
    }

    override suspend fun refinePlan(
        currentPlan: ConciergePlan,
        instruction: String,
        preferences: UserPreferences,
    ): ConciergePlan {
        delay(420L)
        val lower = instruction.lowercase(Locale.US)
        var stops = currentPlan.stops.toMutableList()

        when {
            "short" in lower || "quick" in lower || "faster" in lower -> {
                stops = stops.sortedBy { it.place.distanceKm }.take(2).toMutableList()
            }
            "bakery" in lower || "pastry" in lower || "breakfast" in lower -> {
                val bakery = DemoCatalogue.byId("kindred_bakehouse")
                if (bakery != null && stops.none { it.place.id == bakery.id }) {
                    stops.add(
                        0,
                        PlanStop(
                            stopId = "${bakery.id}_${System.currentTimeMillis()}",
                            place = bakery,
                            estimatedLegKm = bakery.distanceKm,
                            estimatedStayMinutes = bakery.suggestedStayMinutes,
                            stayLabel = bakery.suggestedStayLabel,
                            travelTip = "Added morning stop via your note",
                        ),
                    )
                }
            }
            "reward" in lower || "verified" in lower || "coin" in lower -> {
                stops = stops.sortedByDescending {
                    (if (it.place.offer.verifiedVisit) 2 else 0) +
                        (if (it.place.offer.type == OfferType.REWARD_HC) 1 else 0)
                }.toMutableList()
            }
            "swap" in lower || "reverse" in lower -> {
                stops.reverse()
            }
            "add" in lower || "more" in lower -> {
                val extra = DemoCatalogue.allPlaces.firstOrNull { candidate ->
                    stops.none { it.place.id == candidate.id }
                }
                if (extra != null) {
                    stops.add(
                        PlanStop(
                            stopId = "${extra.id}_${System.currentTimeMillis()}",
                            place = extra,
                            estimatedLegKm = extra.distanceKm,
                            estimatedStayMinutes = extra.suggestedStayMinutes,
                            stayLabel = extra.suggestedStayLabel,
                            travelTip = "Added from sample neighbourhood guide",
                        ),
                    )
                }
            }
        }

        val reIndexed = stops.mapIndexed { idx, stop ->
            stop.copy(
                estimatedLegKm = stop.place.distanceKm,
                travelTip = if (idx == 0) {
                    "Start here · ${stop.place.hours}"
                } else {
                    "~${10 + idx * 3} min pleasant walk from stop $idx"
                },
            )
        }

        return currentPlan.copy(
            subtitle = "Refined (demo): “${instruction.trim().take(48)}”",
            stops = reIndexed,
            isSaved = false,
            isDemoAiGenerated = true,
        )
    }
}
