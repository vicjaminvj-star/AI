package com.example.brain.engines

import com.example.brain.models.MemoryRecord
import com.example.data.model.ConciergePlan
import com.example.data.model.NeighbourhoodPlace
import com.example.data.model.PlaceCategory
import com.example.data.model.PlanStop
import com.example.data.model.UserPreferences
import com.example.data.model.WalkingPace
import com.example.data.repository.DemoCatalogue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Deterministic personalised neighbourhood walking route generator and live ETA scheduler.
 * Uses schematic map coordinates converted to realistic walking leg distances and
 * user-selected pace to calculate real-time arrival and departure clock times per stop.
 */
object WalkingRoutePlanner {

    private const val MAP_TO_KM_SCALE = 2.8

    fun formatClock(epochMillis: Long): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.US)
        return formatter.format(Date(epochMillis))
    }

    fun legDistanceKm(from: NeighbourhoodPlace, to: NeighbourhoodPlace): Double {
        val dx = (to.mapX - from.mapX).toDouble()
        val dy = (to.mapY - from.mapY).toDouble()
        val km = hypot(dx, dy) * MAP_TO_KM_SCALE
        return (km.coerceIn(0.3, 2.4) * 10.0).roundToInt() / 10.0
    }

    fun walkingMinutes(distanceKm: Double, pace: WalkingPace): Int {
        val rawMinutes = (distanceKm / pace.kmPerHour) * 60.0
        return max(4, rawMinutes.roundToInt())
    }

    fun buildPersonalizedWalkingPlan(
        preferences: UserPreferences,
        memories: List<MemoryRecord>,
        pace: WalkingPace = WalkingPace.STANDARD,
        targetMinutes: Int = 90,
        includeCafeStops: Boolean = true,
        startEpochMillis: Long = System.currentTimeMillis(),
    ): ConciergePlan {
        val queryTokens = buildString {
            if (includeCafeStops) append("quiet café coffee ")
            if (preferences.preferQuietWorkspaces) append("quiet focus wifi ")
            if (preferences.prioritiseRewards) append("deals reward verified ")
            memories.filter { it.isEnabled }.take(3).forEach { append("${it.title} ") }
        }.trim().ifEmpty { "neighbourhood walk café" }

        val ranked = KnowledgeDiscoveryEngine.rankPlaces(
            query = queryTokens,
            preferences = preferences,
        ).map { it.first }

        val pool = ranked.ifEmpty { DemoCatalogue.allPlaces }
        val selected = mutableListOf<NeighbourhoodPlace>()

        if (includeCafeStops) {
            pool.firstOrNull { it.category == PlaceCategory.CAFE }?.let(selected::add)
        }
        for (candidate in pool) {
            if (selected.size >= 4) break
            if (candidate.id in selected.map { it.id }) continue
            if (!includeCafeStops && candidate.category == PlaceCategory.CAFE) continue
            selected.add(candidate)
            val estMinutes = estimateTotalMinutes(selected, pace)
            if (selected.size >= 2 && estMinutes >= targetMinutes - 10) break
        }
        // Guarantee at least 2 stops even if filters are strict
        if (selected.size < 2) {
            DemoCatalogue.allPlaces.forEach { fallback ->
                if (selected.size < 2 && selected.none { it.id == fallback.id }) {
                    selected.add(fallback)
                }
            }
        }

        // Order greedily by nearest-neighbour starting from closest venue to keep walking smooth
        val ordered = mutableListOf<NeighbourhoodPlace>()
        val remaining = selected.sortedBy { it.distanceKm }.toMutableList()
        if (remaining.isNotEmpty()) {
            ordered.add(remaining.removeAt(0))
            while (remaining.isNotEmpty()) {
                val last = ordered.last()
                val nextIdx = remaining.indices.minByOrNull { legDistanceKm(last, remaining[it]) } ?: 0
                ordered.add(remaining.removeAt(nextIdx))
            }
        }

        val cafeCount = ordered.count { it.category == PlaceCategory.CAFE }
        val title = when {
            includeCafeStops && cafeCount >= 2 -> "Personalised Café Walk"
            includeCafeStops && cafeCount == 1 -> "Neighbourhood Walk & Café"
            else -> "Local Highlights Walk"
        }
        val subtitle = "${pace.label} pace · ~$targetMinutes min target · Live ETAs"

        val baseStops = ordered.mapIndexed { idx, place ->
            PlanStop(
                stopId = "${place.id}_${idx}_$startEpochMillis",
                place = place,
                estimatedLegKm = if (idx == 0) (place.distanceKm * 10.0).roundToInt() / 10.0 else legDistanceKm(ordered[idx - 1], place),
                estimatedStayMinutes = place.suggestedStayMinutes.coerceIn(20, 45),
                stayLabel = "${place.suggestedStayMinutes.coerceIn(20, 45)} min",
                travelTip = if (idx == 0) {
                    "Start here · ${place.noiseLevel.substringBefore(" ·")}"
                } else {
                    "Scenic walk from stop $idx"
                },
            )
        }

        return recomputeSchedule(
            plan = ConciergePlan(
                id = "walk_${startEpochMillis}",
                title = title,
                subtitle = subtitle,
                categoryLabel = "Walking Route",
                stops = baseStops,
                isSaved = false,
                isDemoAiGenerated = false,
                pace = pace,
            ),
            pace = pace,
            startEpochMillis = startEpochMillis,
        )
    }

    /**
     * Recomputes real walking leg distances, minutes, and clock ETAs across all stops
     * whenever stops are reordered, removed, or the user changes walking pace.
     */
    fun recomputeSchedule(
        plan: ConciergePlan,
        pace: WalkingPace = plan.pace,
        startEpochMillis: Long = System.currentTimeMillis(),
    ): ConciergePlan {
        if (plan.stops.isEmpty()) return plan.copy(pace = pace)
        var cursorMillis = startEpochMillis
        val updatedStops = plan.stops.mapIndexed { idx, stop ->
            val legKm = if (idx == 0) {
                (stop.place.distanceKm * 10.0).roundToInt() / 10.0
            } else {
                legDistanceKm(plan.stops[idx - 1].place, stop.place)
            }
            val walkMins = walkingMinutes(legKm, pace)
            cursorMillis += walkMins * 60_000L
            val arrival = formatClock(cursorMillis)
            val departureMillis = cursorMillis + stop.estimatedStayMinutes * 60_000L
            val departure = formatClock(departureMillis)
            cursorMillis = departureMillis

            stop.copy(
                estimatedLegKm = legKm,
                walkingLegMinutes = walkMins,
                arrivalEtaLabel = arrival,
                departureEtaLabel = departure,
                travelTip = if (idx == 0) {
                    "Walk $walkMins min ($legKm km) to start · ${stop.place.noiseLevel.substringBefore(" ·")}"
                } else {
                    "$walkMins min walk (${String.format(Locale.US, "%.1f", legKm)} km) from stop $idx"
                },
            )
        }
        return plan.copy(
            stops = updatedStops,
            pace = pace,
        )
    }

    private fun estimateTotalMinutes(places: List<NeighbourhoodPlace>, pace: WalkingPace): Int {
        var total = 0
        places.forEachIndexed { idx, place ->
            total += place.suggestedStayMinutes.coerceIn(20, 45)
            if (idx > 0) {
                total += walkingMinutes(legDistanceKm(places[idx - 1], place), pace)
            }
        }
        return total
    }
}
