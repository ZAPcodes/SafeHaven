package com.example.saathi.ui.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.saathi.ai.GeminiConfig
import com.example.saathi.data.ProfileRepository
import com.example.saathi.data.UserEntity
import com.google.android.gms.location.LocationServices
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.*

data class SafetyState(
    val locationName: String = "Locating...",
    val countryName: String = "",
    val safetyScore: Int = 0,
    val riskLevel: String = "Analyzing...",
    val nearbyZones: List<SafeZone> = emptyList(),
    val cityKnowledge: CityKnowledge? = null,
    val isKnowledgeLoading: Boolean = false,
    val knowledgeError: String? = null,
    val isDarkMode: Boolean = true
)

data class CityKnowledge(
    val famous: String,
    val localLaws: String,
    val dressCode: String,
    val tipping: String,
    val scams: String,
    val transport: String
)

data class SafeZone(
    val name: String,
    val type: String,
    val distance: String,
    val iconType: String,
    val lat: Double,
    val lng: Double
)

class SafetyViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SafetyState())
    val uiState: StateFlow<SafetyState> = _uiState

    private val cityKnowledgeCache = mutableMapOf<String, CityKnowledge>()
    private var lastFetchedCity: String? = null

    private val generativeModel = GenerativeModel(
        modelName = GeminiConfig.MODEL_NAME,
        apiKey = GeminiConfig.API_KEY
    )

    private val countryAliases = mapOf(
        "united states of america" to "united states",
        "usa" to "united states",
        "u s a" to "united states",
        "u s" to "united states",
        "u s virgin islands" to "us virgin islands",
        "uk" to "united kingdom",
        "u k" to "united kingdom",
        "uae" to "united arab emirates",
        "drc" to "democratic republic of the congo",
        "democratic republic of congo" to "democratic republic of the congo",
        "cote d ivoire" to "ivory coast",
        "republic of korea" to "south korea",
        "dprk" to "north korea"
    )

    private val safetyIndexByCountry = mapOf(
        "papua new guinea" to 19.1,
        "venezuela" to 19.6,
        "haiti" to 19.9,
        "afghanistan" to 25.2,
        "south africa" to 25.5,
        "honduras" to 28.1,
        "trinidad and tobago" to 28.8,
        "syria" to 32.5,
        "jamaica" to 32.6,
        "guyana" to 33.1,
        "peru" to 33.1,
        "democratic republic of the congo" to 33.3,
        "nigeria" to 33.8,
        "cameroon" to 34.3,
        "angola" to 34.5,
        "bolivia" to 35.8,
        "brazil" to 36.0,
        "namibia" to 36.2,
        "argentina" to 36.8,
        "somalia" to 37.5,
        "ecuador" to 38.1,
        "yemen" to 38.3,
        "bangladesh" to 38.4,
        "puerto rico" to 38.6,
        "colombia" to 38.7,
        "mozambique" to 39.0,
        "chile" to 39.3,
        "zimbabwe" to 39.6,
        "dominican republic" to 40.0,
        "paraguay" to 40.5,
        "us virgin islands" to 40.8,
        "guatemala" to 42.7,
        "bahamas" to 43.1,
        "el salvador" to 43.6,
        "fiji" to 43.6,
        "france" to 44.2,
        "libya" to 44.2,
        "ivory coast" to 44.3,
        "kenya" to 44.9,
        "uganda" to 45.9,
        "costa rica" to 46.1,
        "tanzania" to 46.5,
        "algeria" to 47.0,
        "mexico" to 47.1,
        "uruguay" to 47.5,
        "maldives" to 47.6,
        "belize" to 48.2,
        "botswana" to 48.3,
        "myanmar" to 48.5,
        "kyrgyzstan" to 48.6,
        "nicaragua" to 49.2,
        "iran" to 49.2,
        "ethiopia" to 49.6,
        "mongolia" to 49.7,
        "mauritius" to 49.8,
        "cambodia" to 50.3,
        "belgium" to 50.8,
        "united states" to 50.8,
        "ireland" to 51.0,
        "new zealand" to 51.2,
        "belarus" to 51.5,
        "united kingdom" to 51.7,
        "malaysia" to 52.0,
        "sweden" to 52.1,
        "australia" to 52.5,
        "italy" to 52.7,
        "morocco" to 53.0,
        "ukraine" to 53.1,
        "lebanon" to 53.1,
        "egypt" to 53.6,
        "indonesia" to 53.6,
        "zambia" to 53.6,
        "greece" to 53.8,
        "canada" to 54.4,
        "kazakhstan" to 54.8,
        "senegal" to 54.9,
        "tunisia" to 55.1,
        "barbados" to 55.3,
        "moldova" to 55.4,
        "sudan" to 55.6,
        "india" to 55.8,
        "albania" to 55.9,
        "philippines" to 56.5,
        "malta" to 57.0,
        "palestine" to 57.0,
        "panama" to 57.2,
        "pakistan" to 57.6,
        "sri lanka" to 57.6,
        "kosovo" to 58.4,
        "turkey" to 58.5,
        "north macedonia" to 58.6,
        "bosnia and herzegovina" to 58.7,
        "iraq" to 59.5,
        "ghana" to 59.8,
        "vietnam" to 59.9,
        "jordan" to 60.3,
        "cuba" to 61.2,
        "germany" to 61.6,
        "north korea" to 61.6,
        "russia" to 61.8,
        "spain" to 62.4,
        "serbia" to 63.0,
        "thailand" to 63.4,
        "latvia" to 63.7,
        "nepal" to 63.9,
        "bulgaria" to 64.5,
        "montenegro" to 65.6,
        "hungary" to 66.5,
        "norway" to 66.7,
        "cyprus" to 66.7,
        "luxembourg" to 66.8,
        "lithuania" to 66.8,
        "portugal" to 67.0,
        "romania" to 67.2,
        "kuwait" to 67.4,
        "israel" to 68.2,
        "azerbaijan" to 68.4,
        "slovakia" to 68.9,
        "cayman islands" to 69.5,
        "brunei" to 70.6,
        "south korea" to 71.0,
        "poland" to 71.3,
        "austria" to 71.5,
        "switzerland" to 72.6,
        "finland" to 73.5,
        "czech republic" to 73.6,
        "rwanda" to 73.7,
        "georgia" to 73.8,
        "denmark" to 73.8,
        "uzbekistan" to 73.8,
        "monaco" to 74.1,
        "iceland" to 74.5,
        "netherlands" to 74.5,
        "slovenia" to 75.5,
        "croatia" to 75.7,
        "saudi arabia" to 76.7,
        "estonia" to 76.8,
        "china" to 76.9,
        "japan" to 77.2,
        "singapore" to 77.5,
        "bahrain" to 77.7,
        "armenia" to 77.9,
        "hong kong" to 78.6,
        "isle of man" to 79.1,
        "oman" to 81.6,
        "macao" to 81.8,
        "taiwan" to 83.0,
        "qatar" to 84.8,
        "andorra" to 84.8,
        "united arab emirates" to 86.0
    )

    private fun normalizeCountry(name: String): String {
        return name
            .lowercase(Locale.US)
            .replace(Regex("\\(.*?\\)"), "")
            .replace(Regex("[^a-z\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun lookupSafetyScore(countryName: String): Int {
        if (countryName.isBlank()) return 50
        val normalized = normalizeCountry(countryName)
        val key = countryAliases[normalized] ?: normalized
        val safetyIndex = safetyIndexByCountry[key]
        return safetyIndex?.toInt() ?: 50
    }

    @SuppressLint("MissingPermission")
    fun updateLocation(context: Context) {
        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
        fusedLocationClient.lastLocation.addOnSuccessListener { location ->
            location?.let { userLoc ->
                updateLocationFromCoordinates(context, userLoc.latitude, userLoc.longitude)
            }
        }
    }

    fun updateLocationFromCoordinates(context: Context, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            val addr = withContext(Dispatchers.IO) {
                val geocoder = Geocoder(context, Locale.getDefault())
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
            val cityName = addr?.let {
                val city = it.locality ?: it.subAdminArea ?: it.adminArea ?: "Unknown"
                val country = it.countryName ?: ""
                if (country.isNotEmpty()) "$city, $country" else city
            } ?: "Unknown Location"
            val country = addr?.countryName ?: ""

            val safetyScore = lookupSafetyScore(country)

            _uiState.value = _uiState.value.copy(
                locationName = cityName,
                countryName = country,
                safetyScore = safetyScore,
                riskLevel = when {
                    safetyScore > 80 -> "Safe"
                    safetyScore > 60 -> "Moderate"
                    else -> "Caution"
                },
                nearbyZones = listOf(
                    SafeZone(
                        "Local Center", "Safe Point", "0.5 km", "safety",
                        latitude + 0.005, longitude + 0.005
                    ),
                    SafeZone(
                        "Central Station", "Police", "1.1 km", "police",
                        latitude - 0.003, longitude + 0.002
                    )
                )
            )
            
            fetchCityKnowledge(cityName)
        }
    }

    private fun fetchCityKnowledge(locationName: String) {
        if (locationName == "Unknown Location" || locationName.isEmpty()) return
        
        // Skip if we already fetched for this city or it's the same as last attempt
        if (locationName == lastFetchedCity && _uiState.value.cityKnowledge != null) return
        
        // Check cache first
        cityKnowledgeCache[locationName.lowercase()]?.let { cached ->
            _uiState.value = _uiState.value.copy(
                cityKnowledge = cached,
                isKnowledgeLoading = false,
                knowledgeError = null
            )
            lastFetchedCity = locationName
            return
        }

        viewModelScope.launch {
            lastFetchedCity = locationName
            _uiState.value = _uiState.value.copy(isKnowledgeLoading = true, cityKnowledge = null, knowledgeError = null)
            val prompt = """
                You are a travel safety expert. Provide a concise guide for: $locationName.
                Return ONLY a JSON object with these EXACT keys: 
                "famous", "localLaws", "dressCode", "tipping", "scams", "transport".
                Keep each answer under 15 words.
                Example format: {"famous": "...", "localLaws": "...", ...}
            """.trimIndent()

            try {
                val response = withContext(Dispatchers.IO) {
                    generativeModel.generateContent(prompt)
                }
                val text = response.text ?: ""
                Log.d("SafetyViewModel", "AI Response: ${text.take(100)}...")
                val knowledge = parseCityKnowledge(text)
                    ?: CityKnowledge(
                        famous = "Information not available.",
                        localLaws = "Information not available.",
                        dressCode = "Information not available.",
                        tipping = "Information not available.",
                        scams = "Information not available.",
                        transport = "Information not available."
                    )
                
                // Update cache
                cityKnowledgeCache[locationName.lowercase()] = knowledge

                _uiState.value = _uiState.value.copy(
                    cityKnowledge = knowledge,
                    isKnowledgeLoading = false,
                    knowledgeError = null
                )
            } catch (e: Exception) {
                Log.e("SafetyViewModel", "AI Generation Error: ${e.message}", e)
                val errorMessage = if (e.message?.contains("quota", ignoreCase = true) == true) {
                    "Daily insight limit reached. Try again later."
                } else {
                    "Unable to load insights right now."
                }
                
                _uiState.value = _uiState.value.copy(
                    isKnowledgeLoading = false,
                    cityKnowledge = CityKnowledge(
                        famous = errorMessage,
                        localLaws = errorMessage,
                        dressCode = errorMessage,
                        tipping = errorMessage,
                        scams = errorMessage,
                        transport = errorMessage
                    ),
                    knowledgeError = e.localizedMessage ?: "Unknown error"
                )
            }
        }
    }

    private fun parseCityKnowledge(text: String): CityKnowledge? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null

        // Try standard JSON parsing first
        try {
            val jsonStartIndex = trimmed.indexOf("{")
            val jsonEndIndex = trimmed.lastIndexOf("}")
            if (jsonStartIndex != -1 && jsonEndIndex != -1 && jsonEndIndex > jsonStartIndex) {
                val jsonStr = trimmed.substring(jsonStartIndex, jsonEndIndex + 1)
                val json = JSONObject(jsonStr)
                return CityKnowledge(
                    famous = json.optString("famous", "Information not available."),
                    localLaws = json.optString("localLaws", "Information not available."),
                    dressCode = json.optString("dressCode", "Information not available."),
                    tipping = json.optString("tipping", "Information not available."),
                    scams = json.optString("scams", "Information not available."),
                    transport = json.optString("transport", "Information not available.")
                )
            }
        } catch (e: Exception) {
            Log.e("SafetyViewModel", "JSON Parsing Error: ${e.message}")
        }

        // Fallback to basic key/value extraction
        return CityKnowledge(
            famous = extractTextKey(trimmed, "famous"),
            localLaws = extractTextKey(trimmed, "localLaws"),
            dressCode = extractTextKey(trimmed, "dressCode"),
            tipping = extractTextKey(trimmed, "tipping"),
            scams = extractTextKey(trimmed, "scams"),
            transport = extractTextKey(trimmed, "transport")
        )
    }

    private fun extractTextKey(text: String, key: String): String {
        // More robust key extraction that handles markdown and simple formatting
        val pattern = "(?i)$key\\s*[:\\- ]\\s*(.+)".toRegex()
        return pattern.find(text)?.groupValues?.get(1)?.trim()?.replace(Regex("[^a-zA-Z0-9\\s,.]"), "") ?: "Information not available."
    }

    // Removed the problematic extractJsonKey as it's replaced by JSONObject

    suspend fun getCurrentUser(context: Context): UserEntity? {
        val profileRepo = ProfileRepository(context)
        return profileRepo.getCurrentUser()
    }

    suspend fun getEmbassyAddressAI(nationality: String, location: String, country: String): String? {
        val targetNationality = if (nationality == "Not Specified" || nationality.isEmpty()) "Indian" else nationality
        
        val prompt = """
            What is the official physical address of the $targetNationality embassy (or the nearest consulate) in $country? 
            The user is currently in $location, $country.
            
            Return ONLY the address. Do not include any other text or explanation.
        """.trimIndent()
        
        return try {
            val response = generativeModel.generateContent(prompt)
            response.text?.trim()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getEmergencyNumberAI(type: String, location: String, country: String): String? {
        val prompt = """
            What is the official emergency phone number for $type in $country ($location)? 
            
            IMPORTANT: Return ONLY the digits and optional '+'. No words.
            Example: 911 or 112
        """.trimIndent()
        
        return try {
            val response = generativeModel.generateContent(prompt)
            val text = response.text ?: ""
            val cleaned = text.filter { it.isDigit() || it == '+' }
            if (cleaned.length >= 3) cleaned else null
        } catch (e: Exception) {
            null
        }
    }

    fun updateLocationFromName(context: Context, locationName: String) {
        viewModelScope.launch {
            val geocoder = Geocoder(context, Locale.getDefault())
            try {
                val addresses = geocoder.getFromLocationName(locationName, 1)
                addresses?.firstOrNull()?.let { addr ->
                    updateLocationFromCoordinates(context, addr.latitude, addr.longitude)
                }
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun syncTheme(context: Context) {
        viewModelScope.launch {
            getCurrentUser(context)?.let {
                _uiState.value = _uiState.value.copy(isDarkMode = it.isDarkModeEnabled)
            }
        }
    }
}
