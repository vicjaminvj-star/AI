package com.example.data.model

import androidx.annotation.DrawableRes

enum class PlaceCategory(val label: String) {
    CAFE("Café"),
    SHOPPING("Shopping"),
    EVENT("Local Event"),
    BAKERY("Bakery"),
    WELLNESS("Lifestyle"),
}

enum class OfferType {
    REWARD_HC,
    DISCOUNT,
    VERIFIED_VISIT,
}

data class PlaceOffer(
    val type: OfferType,
    val badgeValue: String,
    val badgeSuffix: String,
    val verifiedVisit: Boolean = false,
    val termsNote: String = "Demonstration offer only — not redeemable in store.",
)

data class NeighbourhoodPlace(
    val id: String,
    val name: String,
    val category: PlaceCategory,
    val distanceKm: Double,
    val rating: Double,
    val reviewCount: Int,
    @DrawableRes val imageResId: Int,
    val address: String,
    val hours: String,
    val noiseLevel: String,
    val wifiInfo: String,
    val priceTier: String,
    val offer: PlaceOffer,
    val description: String,
    val highlights: List<String>,
    val suggestedStayMinutes: Int,
    val suggestedStayLabel: String,
    val mapX: Float, // normalized 0.12f..0.88f on schematic neighbourhood map
    val mapY: Float, // normalized 0.14f..0.84f on schematic neighbourhood map
    val tags: List<String>,
    val isDemoData: Boolean = true,
) {
    val distanceLabel: String
        get() = String.format(java.util.Locale.US, "%.1f km", distanceKm)
}

enum class WalkingPace(val label: String, val kmPerHour: Double) {
    RELAXED("Relaxed", 3.8),
    STANDARD("Standard", 4.8),
    BRISK("Brisk", 5.8),
}

data class PlanStop(
    val stopId: String,
    val place: NeighbourhoodPlace,
    val estimatedLegKm: Double,
    val estimatedStayMinutes: Int,
    val stayLabel: String,
    val travelTip: String,
    val isExpanded: Boolean = false,
    val walkingLegMinutes: Int = 12,
    val arrivalEtaLabel: String? = null,
    val departureEtaLabel: String? = null,
)

data class ConciergePlan(
    val id: String,
    val title: String,
    val subtitle: String,
    val categoryLabel: String,
    val stops: List<PlanStop>,
    val isSaved: Boolean = false,
    val isDemoAiGenerated: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val pace: WalkingPace = WalkingPace.STANDARD,
) {
    val totalDistanceKm: Double
        get() = stops.sumOf { it.estimatedLegKm }

    val totalDistanceLabel: String
        get() = String.format(java.util.Locale.US, "%.1f km", totalDistanceKm)

    val totalWalkingMinutes: Int
        get() = stops.drop(1).sumOf { it.walkingLegMinutes }

    val totalDurationMinutes: Int
        get() = stops.sumOf { it.estimatedStayMinutes } + totalWalkingMinutes

    val totalDurationLabel: String
        get() {
            val hours = totalDurationMinutes / 60.0
            return if (hours >= 1.0) {
                val rounded = Math.round(hours * 2.0) / 2.0
                if (rounded % 1.0 == 0.0) "~${rounded.toInt()} hr" else "~$rounded hr"
            } else {
                "~${totalDurationMinutes} min"
            }
        }
}

data class ConversationEntry(
    val id: String,
    val query: String,
    val responseSummary: String,
    val recommendedPlaceIds: List<String>,
    val followUpChips: List<String>,
    val timestamp: Long = System.currentTimeMillis(),
    val isDemoResponse: Boolean = true,
)

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System"),
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val maxDistanceKm: Float = 2.5f,
    val preferQuietWorkspaces: Boolean = true,
    val prioritiseRewards: Boolean = true,
    val reducedMotion: Boolean = false,
    val proactiveSuggestionsEnabled: Boolean = true,
    val neighbourhoodLabel: String = "Central District (Demo)",
)

enum class SculptureMood {
    IDLE,
    TYPING,
    THINKING,
    RESPONDING,
}

enum class AppScreen {
    HOME,
    RECOMMENDATIONS,
    PLAN,
}

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Thinking : AiResponseState
    data class Success(val entry: ConversationEntry) : AiResponseState
    data class Error(val message: String) : AiResponseState
}
