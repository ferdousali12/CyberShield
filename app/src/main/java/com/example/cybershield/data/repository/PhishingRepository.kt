package com.example.cybershield.data.repository

import com.example.cybershield.BuildConfig
import com.example.cybershield.data.model.ScanResultModel
import com.example.cybershield.data.model.ThreatLevel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class PhishingRepository {
    suspend fun analyzeUrl(url: String): Result<ScanResultModel> = withContext(Dispatchers.IO) {
        try {
            val apiKey = BuildConfig.SAFE_BROWSING_API_KEY
            var safeBrowsingThreatFound = false
            var threatTypeDesc = ""
            var networkErrorOccurred = false

            // 1. Try Google Safe Browsing Lookup API if key is present
            if (!apiKey.isBlank()) {
                try {
                    val apiEndpoint = "https://safebrowsing.googleapis.com/v4/threatMatches:find?key=$apiKey"
                    val connection = URL(apiEndpoint).openConnection() as HttpURLConnection
                    connection.requestMethod = "POST"
                    connection.setRequestProperty("Content-Type", "application/json")
                    connection.doOutput = true
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000

                    val requestJson = JSONObject().apply {
                        put("client", JSONObject().put("clientId", "cybershield").put("clientVersion", "2.0"))
                        put("threatInfo", JSONObject().apply {
                            put("threatTypes", JSONArray(listOf("MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION")))
                            put("platformTypes", JSONArray(listOf("ANDROID")))
                            put("threatEntryTypes", JSONArray(listOf("URL")))
                            put("threatEntries", JSONArray().put(JSONObject().put("url", url)))
                        })
                    }

                    OutputStreamWriter(connection.outputStream).use { it.write(requestJson.toString()) }

                    val responseCode = connection.responseCode
                    if (responseCode == 200) {
                        val responseStr = connection.inputStream.bufferedReader().use { it.readText() }
                        val jsonResponse = JSONObject(responseStr)
                        if (jsonResponse.has("matches")) {
                            val matches = jsonResponse.getJSONArray("matches")
                            if (matches.length() > 0) {
                                safeBrowsingThreatFound = true
                                val firstMatch = matches.getJSONObject(0)
                                threatTypeDesc = firstMatch.optString("threatType", "KNOWN_THREAT").lowercase().replace("_", " ")
                            }
                        }
                    } else {
                        networkErrorOccurred = true
                    }
                } catch (_: Exception) {
                    networkErrorOccurred = true
                }
            }

            // 2. Local heuristic checks
            val normalizedUrl = url.lowercase().trim()
            val reasons = mutableListOf<String>()
            var riskScore = 10

            if (!normalizedUrl.startsWith("https://")) {
                riskScore += 30
                reasons.add("Insecure protocol: URL does not use HTTPS encryption.")
            }

            if (normalizedUrl.contains("login") || normalizedUrl.contains("verify") || normalizedUrl.contains("secure") || normalizedUrl.contains("account")) {
                riskScore += 35
                reasons.add("Contains high-risk credential harvesting keywords ('login', 'verify', 'secure').")
            }

            if (normalizedUrl.contains(".xyz") || normalizedUrl.contains(".info") || normalizedUrl.contains(".top") || normalizedUrl.contains(".free")) {
                riskScore += 40
                reasons.add("Uses a suspicious Top-Level Domain (TLD) frequently associated with phishing campaigns.")
            }

            if (normalizedUrl.contains("@") || normalizedUrl.contains("--")) {
                riskScore += 45
                reasons.add("Contains obfuscation patterns or ambiguous redirect characters.")
            }

            val threatLevel: ThreatLevel
            val source: String

            if (safeBrowsingThreatFound) {
                threatLevel = ThreatLevel.DANGEROUS
                riskScore = 95
                reasons.clear()
                reasons.add("Listed as a known threat by Google Safe Browsing ($threatTypeDesc).")
                source = "safe_browsing"
            } else {
                threatLevel = when {
                    riskScore >= 70 -> ThreatLevel.DANGEROUS
                    riskScore >= 35 -> ThreatLevel.SUSPICIOUS
                    else -> ThreatLevel.SAFE
                }
                if (reasons.isEmpty()) {
                    reasons.add("Not found in Google's threat list.")
                }
                source = "safe_browsing"
            }

            if (networkErrorOccurred) {
                reasons.add("Live check unavailable, showing basic analysis.")
            }

            val result = ScanResultModel(
                url = url,
                threatLevel = threatLevel,
                riskScore = riskScore.coerceIn(0, 100),
                reasons = reasons,
                source = source
            )

            // Save result to Firestore users/{uid}/scans
            try {
                val uid = FirebaseAuth.getInstance().currentUser?.uid
                if (uid != null) {
                    val db = FirebaseFirestore.getInstance()
                    val scanData = hashMapOf(
                        "type" to "URL",
                        "target" to url,
                        "result" to when (threatLevel) {
                            ThreatLevel.SAFE -> "Safe"
                            ThreatLevel.SUSPICIOUS -> "Suspicious"
                            ThreatLevel.DANGEROUS -> "Phishing"
                        },
                        "source" to source,
                        "scannedAt" to System.currentTimeMillis()
                    )
                    db.collection("users").document(uid).collection("scans").add(scanData)
                }
            } catch (_: Exception) {}

            Result.success(result)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
