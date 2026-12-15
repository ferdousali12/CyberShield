package com.example.cybershield.data.repository

import com.example.cybershield.data.model.ScanResultModel
import com.example.cybershield.data.model.ThreatLevel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import java.net.URI

class PhishingRepository {
    suspend fun analyzeUrl(url: String): Result<ScanResultModel> = withContext(Dispatchers.IO) {
        try {
            val address = url.trim()
            val parsedUrl = URI(if ("://" in address) address else "https://$address")
            require(parsedUrl.scheme.equals("http", true) || parsedUrl.scheme.equals("https", true)) {
                "Enter an HTTP or HTTPS website address."
            }
            require(!parsedUrl.host.isNullOrBlank()) { "Enter a valid website domain." }
            val reputation = UrlReputationLookup.check(parsedUrl)

            val normalizedUrl = parsedUrl.toString().lowercase()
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

            if (parsedUrl.host.trimEnd('.').substringAfterLast('.').lowercase() in setOf("xyz", "info", "top", "free")) {
                riskScore += 40
                reasons.add("Uses a suspicious Top-Level Domain (TLD) frequently associated with phishing campaigns.")
            }

            if (normalizedUrl.contains("@") || normalizedUrl.contains("--")) {
                riskScore += 45
                reasons.add("Contains obfuscation patterns or ambiguous redirect characters.")
            }

            if (reputation.blocked) riskScore = 95
            reasons.add(0, reputation.explanation)
            val source = reputation.source
            val threatLevel = when {
                riskScore >= 70 -> ThreatLevel.DANGEROUS
                riskScore >= 35 -> ThreatLevel.SUSPICIOUS
                else -> ThreatLevel.SAFE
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
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
