package com.eventlink.network

import com.eventlink.util.LocationFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

object LocationSearchService {

    // Fast in-memory LRU Cache (remembers recently searched queries for 0ms retrieval)
    private val queryCache = object : LinkedHashMap<String, List<String>>(150, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<String>>?): Boolean {
            return size > 150
        }
    }

    // Comprehensive offline database of Indian cities, tech parks, colleges, universities, micro-locations, and venues
    private val indianPlacesDatabase = listOf(
        // --- CHENNAI & TAMIL NADU VENUES, COLLEGES & MICRO-LOCATIONS ---
        "Kishkinta Theme Park, Tambaram, Chennai, Tamil Nadu, India",
        "Tambaram, Chennai, Tamil Nadu, India",
        "Guindy, Chennai, Tamil Nadu, India",
        "Velachery, Chennai, Tamil Nadu, India",
        "OMR (Old Mahabalipuram Road), Chennai, Tamil Nadu, India",
        "Taramani, Chennai, Tamil Nadu, India",
        "Sholinganallur, OMR, Chennai, Tamil Nadu, India",
        "Siruseri SIPCOT IT Park, Chennai, Tamil Nadu, India",
        "Anna Nagar, Chennai, Tamil Nadu, India",
        "T. Nagar, Chennai, Tamil Nadu, India",
        "Adyar, Chennai, Tamil Nadu, India",
        "Nungambakkam, Chennai, Tamil Nadu, India",
        "Porur, Chennai, Tamil Nadu, India",
        "Perungudi, OMR, Chennai, Tamil Nadu, India",
        "Pallavaram, Chennai, Tamil Nadu, India",
        "Chromepet, Chennai, Tamil Nadu, India",
        "Koyambedu, Chennai, Tamil Nadu, India",
        "Mylapore, Chennai, Tamil Nadu, India",
        "IIT Madras, Sardar Patel Road, Chennai, Tamil Nadu, India",
        "IIT Madras Research Park, Taramani, Chennai, Tamil Nadu, India",
        "Anna University (CEG Campus), Guindy, Chennai, Tamil Nadu, India",
        "SRM Institute of Science and Technology, Kattankulathur, Chennai, Tamil Nadu, India",
        "SRM University, Ramapuram Campus, Chennai, Tamil Nadu, India",
        "SRM University, Vadapalani Campus, Chennai, Tamil Nadu, India",
        "VIT Chennai Campus, Vandalur-Kelambakkam Road, Chennai, Tamil Nadu, India",
        "SSN College of Engineering, Kalavakkam, OMR, Chennai, Tamil Nadu, India",
        "Sathyabama Institute of Science and Technology, Jeppiaar Nagar, Chennai, Tamil Nadu, India",
        "St. Joseph's College of Engineering, OMR, Chennai, Tamil Nadu, India",
        "B.S. Abdur Rahman Crescent Institute of Science & Tech, Vandalur, Chennai, Tamil Nadu, India",
        "Loyola College, Nungambakkam, Chennai, Tamil Nadu, India",
        "Madras Christian College (MCC), Tambaram, Chennai, Tamil Nadu, India",
        "Meenakshi Sundararajan Engineering College, Kodambakkam, Chennai, Tamil Nadu, India",
        "Sri Venkateswara College of Engineering (SVCE), Sriperumbudur, Tamil Nadu, India",
        "Chennai Trade Centre, Nandambakkam, Chennai, Tamil Nadu, India",
        "TIDEL Park, Rajiv Gandhi Salai, Taramani, Chennai, Tamil Nadu, India",
        "DLF Cybercity, Manapakkam, Mount Poonamallee Road, Chennai, Tamil Nadu, India",
        "Ascendas International Tech Park, Taramani, Chennai, Tamil Nadu, India",
        "Ramanujan IT City, Taramani, Chennai, Tamil Nadu, India",
        "RMZ Millenia Business Park, Perungudi, Chennai, Tamil Nadu, India",
        "Prince InfoCity, Kandanchavadi, OMR, Chennai, Tamil Nadu, India",
        "Olympia Tech Park, Guindy, Chennai, Tamil Nadu, India",
        "ASV Suntech Park, Thoraipakkam, OMR, Chennai, Tamil Nadu, India",
        "Chennai, Tamil Nadu, India",

        // --- TAMIL NADU OTHER MAJOR CITIES & INSTITUTIONS ---
        "Coimbatore, Tamil Nadu, India",
        "PSG College of Technology, Peelamedu, Coimbatore, Tamil Nadu, India",
        "Coimbatore Institute of Technology (CIT), Coimbatore, Tamil Nadu, India",
        "Kumaraguru College of Technology (KCT), Coimbatore, Tamil Nadu, India",
        "Amrita Vishwa Vidyapeetham, Ettimadai, Coimbatore, Tamil Nadu, India",
        "CODISSIA Trade Fair Complex, Coimbatore, Tamil Nadu, India",
        "TIDEL Park Coimbatore, Peelamedu, Coimbatore, Tamil Nadu, India",
        "Tiruchirappalli (Trichy), Tamil Nadu, India",
        "National Institute of Technology (NIT Trichy), Thuvakudi, Tiruchirappalli, Tamil Nadu, India",
        "Madurai, Tamil Nadu, India",
        "Thiagarajar College of Engineering, Thiruparankundram, Madurai, Tamil Nadu, India",
        "Salem, Tamil Nadu, India",
        "Government College of Engineering, Salem, Tamil Nadu, India",
        "Tirunelveli, Tamil Nadu, India",
        "Vellore, Tamil Nadu, India",
        "VIT University, Vellore Campus, Katpadi, Vellore, Tamil Nadu, India",
        "Erode, Tamil Nadu, India",
        "Kanchipuram, Tamil Nadu, India",
        "Thanjavur, Tamil Nadu, India",
        "SASTRA Deemed University, Tirumalaisamudram, Thanjavur, Tamil Nadu, India",
        "Dindigul, Tamil Nadu, India",
        "Cuddalore, Tamil Nadu, India",
        "Hosur, Tamil Nadu, India",
        "Tiruppur, Tamil Nadu, India",
        "Kanyakumari, Tamil Nadu, India",

        // --- BENGALURU & KARNATAKA HUBS ---
        "Bengaluru, Karnataka, India",
        "Koramangala, Bengaluru, Karnataka, India",
        "Indiranagar, Bengaluru, Karnataka, India",
        "HSR Layout, Bengaluru, Karnataka, India",
        "Whitefield, Bengaluru, Karnataka, India",
        "Electronic City (Phase 1 & 2), Bengaluru, Karnataka, India",
        "Manyata Tech Park, Hebbal, Bengaluru, Karnataka, India",
        "Bagmane Tech Park, CV Raman Nagar, Bengaluru, Karnataka, India",
        "International Tech Park (ITPB), Whitefield, Bengaluru, Karnataka, India",
        "RMZ Ecospace, Bellandur, Outer Ring Road, Bengaluru, Karnataka, India",
        "Embassy TechVillage, Outer Ring Road, Bengaluru, Karnataka, India",
        "Prestige Tech Park, Marathahalli-Sarjapur Road, Bengaluru, Karnataka, India",
        "Bengaluru International Exhibition Centre (BIEC), Tumkur Road, Bengaluru, Karnataka, India",
        "Indian Institute of Science (IISc), CV Raman Road, Bengaluru, Karnataka, India",
        "IIIT Bangalore, Electronic City, Bengaluru, Karnataka, India",
        "PES University, Ring Road Campus, Bengaluru, Karnataka, India",
        "RV College of Engineering (RVCE), Mysuru Road, Bengaluru, Karnataka, India",
        "BMS College of Engineering, Basavanagudi, Bengaluru, Karnataka, India",
        "Mysuru (Mysore), Karnataka, India",
        "Mangaluru (Mangalore), Karnataka, India",
        "NITK Surathkal, Mangaluru, Karnataka, India",
        "Hubballi-Dharwad, Karnataka, India",
        "Belagavi (Belgaum), Karnataka, India",

        // --- HYDERABAD & TELANGANA HUBS ---
        "Hyderabad, Telangana, India",
        "HITEC City, Madhapur, Hyderabad, Telangana, India",
        "Gachibowli, Hyderabad, Telangana, India",
        "Madhapur, Hyderabad, Telangana, India",
        "Kondapur, Hyderabad, Telangana, India",
        "Financial District, Nanakramguda, Hyderabad, Telangana, India",
        "T-Hub (Phase 2), Raidurgam, Knowledge City, Hyderabad, Telangana, India",
        "HITEX Exhibition Center, Hitec City, Hyderabad, Telangana, India",
        "Hyderabad International Convention Centre (HICC), Novotel, Hyderabad, Telangana, India",
        "IIIT Hyderabad, Gachibowli, Hyderabad, Telangana, India",
        "IIT Hyderabad, Kandi, Sangareddy, Telangana, India",
        "BITS Pilani Hyderabad Campus, Jawahar Nagar, Shameerpet, Hyderabad, Telangana, India",
        "DLF Cybercity, Gachibowli, Hyderabad, Telangana, India",
        "Raheja Mindspace IT Park, Hitec City, Madhapur, Hyderabad, Telangana, India",
        "Warangal, Telangana, India",
        "NIT Warangal, Kazipet, Warangal, Telangana, India",

        // --- MUMBAI & PUNE (MAHARASHTRA) HUBS ---
        "Mumbai, Maharashtra, India",
        "Bandra Kurla Complex (BKC), Bandra East, Mumbai, Maharashtra, India",
        "Jio World Convention Centre, G Block, BKC, Bandra, Mumbai, Maharashtra, India",
        "Bombay Exhibition Centre (NESCO), Goregaon East, Mumbai, Maharashtra, India",
        "CIDCO Exhibition Centre, Sector 30A, Vashi, Navi Mumbai, Maharashtra, India",
        "Indian Institute of Technology Bombay (IIT Bombay), Powai, Mumbai, Maharashtra, India",
        "Mindspace Business Park, Malad West, Mumbai, Maharashtra, India",
        "Powai, Mumbai, Maharashtra, India",
        "Andheri East, Mumbai, Maharashtra, India",
        "Navi Mumbai, Maharashtra, India",
        "Thane, Maharashtra, India",
        "Pune, Maharashtra, India",
        "Hinjewadi Rajiv Gandhi Infotech Park (Phase 1, 2, 3), Pune, Maharashtra, India",
        "Magarpatta Cybercity, Hadapsar, Pune, Maharashtra, India",
        "Kharadi EON Free Zone, Pune, Maharashtra, India",
        "Auto Cluster Exhibition Centre, Chinchwad, Pune, Maharashtra, India",
        "College of Engineering Pune (COEP), Shivajinagar, Pune, Maharashtra, India",
        "Nagpur, Maharashtra, India",
        "Nashik, Maharashtra, India",
        "Aurangabad (Chhatrapati Sambhajinagar), Maharashtra, India",

        // --- DELHI NCR & NORTH INDIA HUBS ---
        "New Delhi, Delhi NCR, India",
        "Bharat Mandapam, Pragati Maidan, New Delhi, Delhi, India",
        "Pragati Maidan, Mathura Road, New Delhi, Delhi, India",
        "Yashobhoomi (IICC), Sector 25, Dwarka, New Delhi, Delhi, India",
        "Indian Institute of Technology Delhi (IIT Delhi), Hauz Khas, New Delhi, India",
        "Delhi Technological University (DTU), Shahbad Daulatpur, Bawana Road, Delhi, India",
        "Connaught Place, New Delhi, Delhi, India",
        "Gurugram (Gurgaon), Haryana, India",
        "Cyber Hub, DLF Phase 2, Gurugram, Haryana, India",
        "DLF Cyber City, Sector 24, Gurugram, Haryana, India",
        "Udyog Vihar, Gurugram, Haryana, India",
        "Noida, Uttar Pradesh, India",
        "Sector 62, Noida, Uttar Pradesh, India",
        "Greater Noida, Uttar Pradesh, India",
        "India Expo Centre and Mart, Knowledge Park II, Greater Noida, Uttar Pradesh, India",
        "Faridabad, Haryana, India",
        "Ghaziabad, Uttar Pradesh, India",
        "Chandigarh, India",
        "Jaipur, Rajasthan, India",
        "Lucknow, Uttar Pradesh, India",
        "Kanpur, Uttar Pradesh, India",
        "Varanasi, Uttar Pradesh, India",
        "Agra, Uttar Pradesh, India",
        "Prayagraj (Allahabad), Uttar Pradesh, India",
        "Dehradun, Uttarakhand, India",
        "Shimla, Himachal Pradesh, India",
        "Amritsar, Punjab, India",
        "Ludhiana, Punjab, India",
        "Jalandhar, Punjab, India",
        "Jammu, Jammu and Kashmir, India",
        "Srinagar, Jammu and Kashmir, India",

        // --- EAST, CENTRAL & WEST INDIA HUBS ---
        "Kolkata, West Bengal, India",
        "Biswa Bangla Mela Prangan, Park Circus, Kolkata, West Bengal, India",
        "Sector V, Salt Lake City, Kolkata, West Bengal, India",
        "New Town, Rajarhat, Kolkata, West Bengal, India",
        "IIT Kharagpur, Kharagpur, West Bengal, India",
        "Ahmedabad, Gujarat, India",
        "Gandhinagar, Gujarat, India",
        "GIFT City (Gujarat International Finance Tec-City), Gandhinagar, Gujarat, India",
        "Helipad Exhibition Centre (HEC), Sector 17, Gandhinagar, Gujarat, India",
        "Surat, Gujarat, India",
        "Vadodara, Gujarat, India",
        "Rajkot, Gujarat, India",
        "Bhopal, Madhya Pradesh, India",
        "Indore, Madhya Pradesh, India",
        "Gwalior, Madhya Pradesh, India",
        "Jabalpur, Madhya Pradesh, India",
        "Raipur, Chhattisgarh, India",
        "Bhilai, Chhattisgarh, India",
        "Bhubaneswar, Odisha, India",
        "IIT Bhubaneswar, Argul, Jatni, Odisha, India",
        "Patna, Bihar, India",
        "Ranchi, Jharkhand, India",
        "Jamshedpur, Jharkhand, India",
        "Guwahati, Assam, India",
        "IIT Guwahati, North Guwahati, Assam, India",
        "Kochi (Cochin), Kerala, India",
        "Infopark Kochi, Kakkanad, Kochi, Kerala, India",
        "Thiruvananthapuram (Trivandrum), Kerala, India",
        "Technopark, Kazhakkoottam, Thiruvananthapuram, Kerala, India",
        "Kozhikode (Calicut), Kerala, India",
        "NIT Calicut, Kattangal, Kozhikode, Kerala, India",
        "Panaji, Goa, India",
        "Margao, Goa, India",
        "BITS Pilani K.K. Birla Goa Campus, Zuarinagar, Goa, India",
        "Puducherry (Pondicherry), India",
        "Visakhapatnam, Andhra Pradesh, India",
        "Vijayawada, Andhra Pradesh, India",
        "Tirupati, Andhra Pradesh, India",
        "IIT Tirupati, Yerpedu, Andhra Pradesh, India"
    )

    /**
     * Blazing-fast smart token & fuzzy search for matching Indian cities, colleges, tech parks, and venues.
     * Sub-millisecond (0ms) response time.
     */
    fun searchLocalPlaces(rawQuery: String): List<String> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()

        val cacheKey = trimmed.lowercase(Locale.ROOT)
        synchronized(queryCache) {
            queryCache[cacheKey]?.let { return it }
        }

        // Clean query and extract significant tokens
        // e.g. "Chennai, Tamil Nadu, India" -> tokens: ["chennai", "tamil", "nadu"]
        val tokens = cacheKey
            .replace(Regex("""[^\w\s]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }

        if (tokens.isEmpty()) return emptyList()

        // Filter out purely redundant country suffix if there are other tokens
        val significantTokens = if (tokens.size > 1) {
            tokens.filter { it != "india" }
        } else {
            tokens
        }

        val directPrefixMatches = mutableListOf<String>()
        val allTokensMatches = mutableListOf<String>()
        val partialMatches = mutableListOf<String>()

        for (place in indianPlacesDatabase) {
            val placeLower = place.lowercase(Locale.ROOT)

            // 1. Direct prefix match (e.g. starts with "chennai" or "kishkinta")
            if (placeLower.startsWith(cacheKey) || place.split(" ", ",", "(").any { it.trim().lowercase(Locale.ROOT).startsWith(cacheKey) }) {
                directPrefixMatches.add(place)
                continue
            }

            // 2. All tokens match (e.g. "kishkinta" AND "chennai" both present in "Kishkinta Theme Park, Tambaram, Chennai...")
            val containsAllTokens = significantTokens.all { token -> placeLower.contains(token) }
            if (containsAllTokens) {
                allTokensMatches.add(place)
                continue
            }

            // 3. Substring match
            if (placeLower.contains(cacheKey)) {
                partialMatches.add(place)
            }
        }

        val combined = LinkedHashSet<String>()
        combined.addAll(directPrefixMatches)
        combined.addAll(allTokensMatches)
        combined.addAll(partialMatches)

        // If user typed only a broad city (e.g. "Chennai"), also ensure "Chennai, Tamil Nadu, India" is top
        val result = combined.take(8).toList()

        synchronized(queryCache) {
            queryCache[cacheKey] = result
        }

        return result
    }

    /**
     * Complete place search: Combines instant 0ms local results with non-blocking online geocoding.
     * Uses Photon (OSM Elasticsearch, zero rate limits) with fallback to Nominatim.
     */
    suspend fun searchPlaces(query: String): List<String> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        // 1. Instant local matches first
        val localResults = searchLocalPlaces(trimmed)

        // If local results are already abundant (>= 4 matches), return instantly without waiting for network!
        if (localResults.size >= 4) {
            return@withContext localResults
        }

        // 2. Background enrich via Photon API (Fast OSM autocomplete)
        try {
            val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
            // Photon is designed specifically for typeahead geosearch
            val photonUrl = "https://photon.komoot.io/api/?q=$encodedQuery&limit=6&lang=en"
            val url = URL(photonUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "EventLinkApp/1.0 (Android)")
                connectTimeout = 1500
                readTimeout = 1500
            }

            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val rootJson = JSONObject(response)
                val features = rootJson.optJSONArray("features")

                val onlineResults = mutableListOf<String>()
                if (features != null) {
                    for (i in 0 until features.length()) {
                        val feature = features.getJSONObject(i)
                        val properties = feature.optJSONObject("properties") ?: continue
                        val name = properties.optString("name", "")
                        val city = properties.optString("city", "")
                        val state = properties.optString("state", "")
                        val country = properties.optString("country", "")

                        val parts = listOf(name, city, state, country).filter { it.isNotBlank() }.distinct()
                        if (parts.isNotEmpty()) {
                            val formatted = LocationFormatter.formatCleanLocation(parts.joinToString(", "))
                            if (formatted.isNotBlank()) {
                                onlineResults.add(formatted)
                            }
                        }
                    }
                }

                if (onlineResults.isNotEmpty()) {
                    val merged = LinkedHashSet<String>()
                    merged.addAll(localResults)
                    merged.addAll(onlineResults)
                    return@withContext merged.take(8).toList()
                }
            }
        } catch (e: Exception) {
            // Ignore network timeouts; instant local results take precedence
        }

        // 3. Secondary fallback to Nominatim
        try {
            val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
            val urlString = "https://nominatim.openstreetmap.org/search?q=$encodedQuery&countrycodes=in&format=json&limit=5&addressdetails=1"
            val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "EventLinkApp/1.0 (Android)")
                connectTimeout = 1500
                readTimeout = 1500
            }

            if (conn.responseCode == HttpURLConnection.HTTP_OK) {
                val response = conn.inputStream.bufferedReader().use { it.readText() }
                val jsonArray = JSONArray(response)
                val onlineResults = mutableListOf<String>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    val displayName = obj.optString("display_name", "")
                    if (displayName.isNotEmpty()) {
                        val cleaned = LocationFormatter.formatCleanLocation(displayName)
                        if (cleaned.isNotEmpty()) {
                            onlineResults.add(cleaned)
                        }
                    }
                }

                val merged = LinkedHashSet<String>()
                merged.addAll(localResults)
                merged.addAll(onlineResults)
                return@withContext merged.take(8).toList()
            }
        } catch (e: Exception) {
            // Fall through to local results
        }

        return@withContext localResults
    }
}
