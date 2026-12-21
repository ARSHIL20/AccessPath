package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.model.AccessibilityProfile
import com.example.model.AiSummary
import com.example.model.PassportProfile
import com.example.model.PlaceWithStats
import com.example.model.SuitabilityStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Generates accessibility summaries from verified venue records, barrier alerts,
 * and community reviews.
 *
 * Security note: Direct GEMINI_API_KEY access via BuildConfig is intended only for
 * local developer testing. Production releases should proxy Gemini API calls
 * through a dedicated backend service with authentication and rate limiting.
 */
class GeminiAiService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateCommunitySummary(
        placeStats: PlaceWithStats,
        passportProfile: PassportProfile? = null
    ): AiSummary = withContext(Dispatchers.IO) {
        val apiKey = try {
            BuildConfig.GEMINI_API_KEY
        } catch (_: Exception) {
            ""
        }
        val hasValidKey = apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY"
        val profileId = passportProfile?.id ?: AccessibilityProfile.GENERAL.id

        if (hasValidKey) {
            val models = listOf("gemini-2.5-flash", "gemini-1.5-flash")
            for (model in models) {
                try {
                    val prompt = buildPrompt(placeStats, passportProfile)
                    val responseText = callGeminiApi(apiKey, model, prompt)
                    val parsed = parseAiResponse(
                        placeId = placeStats.place.id,
                        jsonText = responseText,
                        reviewCount = placeStats.reviews.size,
                        profileId = profileId
                    )
                    if (parsed != null) {
                        return@withContext parsed
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (e: Exception) {
                    // Never log API keys, URLs with keys, or user PII
                    Log.w("GeminiAiService", "Cloud AI summary attempt failed for model=$model (${e.javaClass.simpleName})")
                }
            }
        }

        // Offline / fallback deterministic synthesis grounded strictly in venue evidence & alerts
        synthesizeFromVenueData(placeStats, passportProfile)
    }

    private fun buildPrompt(
        placeStats: PlaceWithStats,
        passportProfile: PassportProfile?
    ): String {
        val place = placeStats.place
        // Omit reviewer personal names to avoid transmitting unnecessary PII
        val reviewsText = if (placeStats.reviews.isEmpty()) {
            "No user reviews yet. Amenities: ${place.amenityDetails.joinToString(", ")}."
        } else {
            placeStats.reviews.joinToString("\n---\n") { rev ->
                "Perspective: ${rev.authorRole}\n" +
                    "Scores -> Step-Free: ${rev.stepFreeRating}/5, Lifts: ${rev.liftsRating}/5, Washrooms: ${rev.washroomsRating}/5, Seating: ${rev.seatingRating}/5, Wayfinding: ${rev.wayfindingRating}/5\n" +
                    "Observation: ${rev.comment}"
            }
        }

        val alertsText = if (placeStats.activeBarriers.isEmpty()) {
            "No active barrier alerts."
        } else {
            placeStats.activeBarriers.joinToString("; ") {
                "[${it.severity.label}] ${it.stage.title}: ${it.title} (${it.status.label})"
            }
        }

        val sensoryText = place.sensoryDetails?.let {
            "Noise: ${it.noiseLevel}; Lighting: ${it.lightingCondition}; Crowding: ${it.crowdingLevel}; Quiet Space: ${it.quietSpaceAvailable ?: "Unknown"}"
        } ?: "Sensory details not recorded."

        val profileContext = passportProfile?.let {
            "Active visitor passport: ${it.name}. Essential needs: ${it.essentialRequirements.joinToString { r -> r.label }}."
        } ?: "General accessibility overview."

        return """
            You are AccessPath's accessibility audit assistant. Analyze only verified venue facts, alerts, and community reviews for:
            Venue: ${place.name} (${place.category})
            Location: ${place.address}, ${place.neighborhood}
            $profileContext
            Active Barrier Alerts: $alertsText
            Sensory Environment: $sensoryText
            Registered Amenities: ${place.amenityDetails.joinToString("; ")}
            Scores: Overall ${String.format(Locale.US, "%.1f", placeStats.overallScore)}/5 (Step-Free: ${String.format(Locale.US, "%.1f", placeStats.stepFreeScore)}, Lifts: ${String.format(Locale.US, "%.1f", placeStats.liftsScore)}, Washrooms: ${String.format(Locale.US, "%.1f", placeStats.washroomsScore)}, Seating: ${String.format(Locale.US, "%.1f", placeStats.seatingScore)}, Wayfinding: ${String.format(Locale.US, "%.1f", placeStats.wayfindingScore)})

            Reviews:
            $reviewsText

            Return raw JSON strictly matching this schema:
            {
              "headline": "4-7 word factual accessibility headline",
              "verdict": "1-2 sentence balanced summary noting any active barriers first",
              "strengths": ["Evidence-backed strength 1", "Strength 2"],
              "cautions": ["Specific documented barrier, unknown info, or advisory"],
              "practicalTip": "1-sentence actionable arrival or route tip"
            }
        """.trimIndent()
    }

    private fun callGeminiApi(apiKey: String, model: String, prompt: String): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"

        val requestJson = JSONObject().apply {
            val contentsArray = JSONArray().apply {
                val contentObj = JSONObject().apply {
                    val partsArray = JSONArray().apply {
                        put(JSONObject().put("text", prompt))
                    }
                    put("parts", partsArray)
                }
                put(contentObj)
            }
            put("contents", contentsArray)
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseMimeType", "application/json")
                    put("temperature", 0.2)
                }
            )
        }

        val request = Request.Builder()
            .url(url)
            .post(requestJson.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw RuntimeException("HTTP ${response.code}")
            }
            val responseBody = response.body?.string() ?: throw RuntimeException("Empty response")
            val root = JSONObject(responseBody)
            val candidates = root.optJSONArray("candidates")
            val candidate = candidates?.optJSONObject(0)
            val content = candidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val firstPart = parts?.optJSONObject(0)
            return firstPart?.optString("text") ?: ""
        }
    }

    private fun parseAiResponse(
        placeId: String,
        jsonText: String,
        reviewCount: Int,
        profileId: String
    ): AiSummary? {
        return try {
            val cleanJson = jsonText.trim()
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()

            val obj = JSONObject(cleanJson)
            val headline = obj.optString("headline", "Accessibility Overview")
            val verdict = obj.optString("verdict", "Summary generated from recorded venue details.")

            val strengthsList = mutableListOf<String>()
            val strengthsArray = obj.optJSONArray("strengths")
            if (strengthsArray != null) {
                for (i in 0 until strengthsArray.length()) {
                    strengthsArray.optString(i).takeIf { it.isNotBlank() }?.let { strengthsList.add(it) }
                }
            }

            val cautionsList = mutableListOf<String>()
            val cautionsArray = obj.optJSONArray("cautions")
            if (cautionsArray != null) {
                for (i in 0 until cautionsArray.length()) {
                    cautionsArray.optString(i).takeIf { it.isNotBlank() }?.let { cautionsList.add(it) }
                }
            }

            val practicalTip = obj.optString(
                "practicalTip",
                "Verify main entrance signage and step-free route indicators upon arrival."
            )
            val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())

            AiSummary(
                placeId = placeId,
                headline = headline,
                overallVerdict = verdict,
                strengths = if (strengthsList.isEmpty()) listOf("Step-free entry details recorded") else strengthsList,
                cautions = cautionsList,
                practicalTip = practicalTip,
                generatedDate = dateStr,
                reviewCountAnalyzed = reviewCount,
                confidenceBadge = "Cloud AI Summary",
                isCloudAiGenerated = true,
                profileContextId = profileId
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Offline / fallback deterministic synthesizer strictly grounded in actual venue
     * attributes, barrier alerts, Can I Visit status, and reviews.
     */
    fun synthesizeFromVenueData(
        placeStats: PlaceWithStats,
        passportProfile: PassportProfile? = null
    ): AiSummary {
        val place = placeStats.place
        val score = placeStats.overallScore
        val reviews = placeStats.reviews
        val activeBarriers = placeStats.activeBarriers
        val canIVisit = placeStats.canIVisit
        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        val profileId = passportProfile?.id ?: AccessibilityProfile.GENERAL.id

        val headline = when {
            activeBarriers.any { it.severity.name == "CRITICAL" } ->
                "Active Critical Barrier Reported"
            canIVisit?.status == SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS ->
                "Essential Requirement Not Met"
            canIVisit?.status == SuitabilityStatus.INSUFFICIENT_INFO ->
                "Incomplete Accessibility Evidence"
            score >= 4.6f -> "Well-Documented Barrier-Free Venue"
            score >= 4.0f -> "Dependable Access Across Main Zones"
            else -> "Mixed Access: Review Specific Stages"
        }

        val verdict = buildString {
            if (activeBarriers.isNotEmpty()) {
                val topAlert = activeBarriers.first()
                append("Active alert at ${topAlert.stage.title}: ${topAlert.title}. ")
            }
            if (canIVisit != null) {
                append("${canIVisit.explanation} ")
            } else if (reviews.isNotEmpty()) {
                append("Based on ${reviews.size} community entries (${String.format(Locale.US, "%.1f", score)}/5 average), ")
                append("${place.name} provides ${place.amenityDetails.firstOrNull()?.lowercase(Locale.US) ?: "recorded accessible entry"}.")
            } else {
                append("${place.name} has ${place.amenityDetails.size} recorded accessibility features and ${placeStats.confidenceLevel.label.lowercase(Locale.US)}.")
            }
        }.trim()

        val strengths = mutableListOf<String>()
        if (placeStats.stepFreeScore >= 4.0f) strengths.add("Level or ramped primary route recorded (${String.format(Locale.US, "%.1f", placeStats.stepFreeScore)}/5)")
        if (placeStats.liftsScore >= 4.0f) strengths.add("Elevator access documented (${String.format(Locale.US, "%.1f", placeStats.liftsScore)}/5)")
        if (placeStats.washroomsScore >= 4.0f) strengths.add("Accessible washroom facilities noted (${String.format(Locale.US, "%.1f", placeStats.washroomsScore)}/5)")
        if (placeStats.wayfindingScore >= 4.0f) strengths.add("Wayfinding and signage rated ${String.format(Locale.US, "%.1f", placeStats.wayfindingScore)}/5")
        place.amenityDetails.take(2).forEach { amenity ->
            if (strengths.none { it.equals(amenity, ignoreCase = true) }) {
                strengths.add(amenity)
            }
        }
        if (strengths.isEmpty()) {
            strengths.add("Venue overview recorded for ${place.category}")
        }

        val cautions = mutableListOf<String>()
        activeBarriers.forEach { barrier ->
            cautions.add("${barrier.severity.label} (${barrier.stage.title}): ${barrier.title}")
        }
        canIVisit?.essentialChecks
            ?.filter { it.availability.name != "AVAILABLE" && it.availability.name != "NOT_APPLICABLE" }
            ?.forEach { check ->
                cautions.add("${check.requirement.label}: ${check.availability.label} (${check.evidence})")
            }
        place.sensoryDetails?.let { sensory ->
            if (sensory.quietSpaceAvailable == false) {
                cautions.add("No dedicated quiet sensory space recorded (${sensory.noiseLevel})")
            }
        }
        if (cautions.isEmpty() && placeStats.seatingScore < 3.9f) {
            cautions.add("Moderate rest seating intervals (${String.format(Locale.US, "%.1f", placeStats.seatingScore)}/5)")
        }
        if (cautions.isEmpty()) {
            cautions.add("Confirm current status on arrival if relying on a single lift or automatic door.")
        }

        val practicalTip = when {
            activeBarriers.isNotEmpty() ->
                "Check the active alert details before arriving at ${place.address} (${place.openingHours})."
            place.sensoryDetails?.sensoryNotes?.isNotBlank() == true ->
                place.sensoryDetails.sensoryNotes
            else ->
                "Hours: ${place.openingHours}. Primary access route located at ${place.address}."
        }

        return AiSummary(
            placeId = place.id,
            headline = headline,
            overallVerdict = verdict,
            strengths = strengths.distinct().take(4),
            cautions = cautions.distinct().take(4),
            practicalTip = practicalTip,
            generatedDate = dateStr,
            reviewCountAnalyzed = reviews.size,
            confidenceBadge = "Offline Local Summary",
            isCloudAiGenerated = false,
            profileContextId = profileId
        )
    }

    suspend fun answerAccessibilityQuery(
        query: String,
        places: List<PlaceWithStats>,
        activeProfile: PassportProfile,
        cityName: String
    ): AskAccessPathResult = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) {
            return@withContext AskAccessPathResult(
                answer = "Ask about step-free entry, washrooms, quiet sensory spaces, lifts, or active barriers in $cityName.",
                referencedPlaceIds = emptyList(),
                isCloudAi = false
            )
        }

        val relevant = rankVenuesForQuery(cleanQuery, places).take(4)
        val apiKey = runCatching { BuildConfig.GEMINI_API_KEY }.getOrDefault("")
        val hasValidKey = apiKey.isNotBlank() && apiKey != "MY_GEMINI_API_KEY"

        if (hasValidKey && relevant.isNotEmpty()) {
            try {
                val contextText = relevant.joinToString("\n") { stats ->
                    val p = stats.place
                    val alerts = if (stats.activeBarriers.isEmpty()) "None" else stats.activeBarriers.joinToString { it.title }
                    "- ${p.name} (${p.category}, ${p.neighborhood}): Status=${stats.canIVisit?.status?.label ?: "Unknown"}, Score=${String.format(Locale.US, "%.1f", stats.overallScore)}/5, ActiveAlerts=$alerts, Amenities=${p.amenityDetails.take(3).joinToString("; ")}, QuietSpace=${p.sensoryDetails?.quietSpaceAvailable ?: "Unknown"}"
                }
                val prompt = """
                    You are Ask AccessPath, an accessibility guidance assistant for $cityName.
                    Active profile: ${activeProfile.name} (Essentials: ${activeProfile.essentialRequirements.joinToString { it.label }}).
                    User question: "$cleanQuery"
                    Loaded venue records (USE ONLY THESE FACTS; NEVER INVENT VENUES OR FACILITIES):
                    $contextText
                    Respond concisely in 3-4 helpful sentences highlighting verified options, any active barrier alerts, and explicitly state when information is unknown or unverified.
                """.trimIndent()
                val text = callGeminiTextApi(apiKey, "gemini-2.5-flash", prompt)
                if (text.isNotBlank()) {
                    return@withContext AskAccessPathResult(
                        answer = text.trim(),
                        referencedPlaceIds = relevant.map { it.place.id },
                        isCloudAi = true
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w("GeminiAiService", "Ask AccessPath cloud fallback (${e.javaClass.simpleName})")
            }
        }

        synthesizeAskAnswer(cleanQuery, relevant, activeProfile, cityName)
    }

    private fun callGeminiTextApi(apiKey: String, model: String, prompt: String): String {
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val requestJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            put("generationConfig", JSONObject().put("temperature", 0.2))
        }
        val request = Request.Builder()
            .url(url)
            .post(requestJson.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw RuntimeException("HTTP ${response.code}")
            val body = response.body?.string() ?: throw RuntimeException("Empty")
            return JSONObject(body)
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
        }
    }

    private fun rankVenuesForQuery(query: String, places: List<PlaceWithStats>): List<PlaceWithStats> {
        val tokens = query.lowercase(Locale.US)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 }
        return places.sortedByDescending { stats ->
            val p = stats.place
            var score = when (stats.canIVisit?.status) {
                SuitabilityStatus.SUITABLE -> 5
                SuitabilityStatus.PARTIALLY_SUITABLE -> 3
                SuitabilityStatus.INSUFFICIENT_INFO -> 1
                SuitabilityStatus.DOES_NOT_MEET_ESSENTIALS -> -2
                null -> 0
            }
            val haystack = buildString {
                append(p.name).append(' ')
                append(p.category).append(' ')
                append(p.neighborhood).append(' ')
                append(p.description).append(' ')
                append(p.amenityDetails.joinToString(" ")).append(' ')
                append(p.sensoryDetails?.sensoryNotes.orEmpty())
            }.lowercase(Locale.US)
            tokens.forEach { t ->
                if (haystack.contains(t)) score += 4
            }
            if (tokens.any { it in listOf("quiet", "calm", "sensory", "noise") } && p.sensoryDetails?.quietSpaceAvailable == true) {
                score += 6
            }
            if (tokens.any { it in listOf("ramp", "step", "wheelchair", "lift", "elevator") } && stats.stepFreeScore >= 4.2f) {
                score += 4
            }
            score
        }
    }

    private fun synthesizeAskAnswer(
        query: String,
        relevant: List<PlaceWithStats>,
        activeProfile: PassportProfile,
        cityName: String
    ): AskAccessPathResult {
        if (relevant.isEmpty()) {
            return AskAccessPathResult(
                answer = "No loaded venues in $cityName currently match \"$query\". Try switching cities or adding a community venue with verified access details.",
                referencedPlaceIds = emptyList(),
                isCloudAi = false
            )
        }
        val suitableOnes = relevant.filter {
            it.canIVisit?.status == SuitabilityStatus.SUITABLE ||
                it.canIVisit?.status == SuitabilityStatus.PARTIALLY_SUITABLE
        }
        val lead = suitableOnes.firstOrNull() ?: relevant.first()
        val answerText = buildString {
            append("Based on loaded $cityName records for ${activeProfile.name}: ")
            if (suitableOnes.isNotEmpty()) {
                append("Top verified option: ${lead.place.name} (${lead.place.category}, ${lead.place.neighborhood}) — ${lead.canIVisit?.headline ?: "Accessible"}. ")
                lead.place.amenityDetails.firstOrNull()?.let { append("Documented detail: $it. ") }
                if (suitableOnes.size > 1) {
                    val others = suitableOnes.drop(1).take(2).joinToString(", ") { it.place.name }
                    append("Also suitable: $others. ")
                }
            } else {
                append("Closest matches in our dataset have barriers or unverified essentials for your profile (${lead.place.name}: ${lead.canIVisit?.headline ?: "Verify on arrival"}). ")
            }
            val blocked = relevant.filter { it.activeBarriers.isNotEmpty() }
            if (blocked.isNotEmpty()) {
                val b = blocked.first()
                append("Alert note: ${b.place.name} currently has an open report (${b.activeBarriers.first().title}).")
            } else {
                append("Tap any venue card below to check stage-by-stage verification and freshness.")
            }
        }
        return AskAccessPathResult(
            answer = answerText,
            referencedPlaceIds = relevant.map { it.place.id },
            isCloudAi = false
        )
    }
}

data class AskAccessPathResult(
    val answer: String,
    val referencedPlaceIds: List<String>,
    val isCloudAi: Boolean
)
