package com.example.cybershield.data.repository

import com.example.cybershield.BuildConfig
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.IDN
import java.net.URI
import java.net.URL
import java.net.URLEncoder

internal data class LiveUrlReputation(val source: String, val explanation: String, val blocked: Boolean = false)

internal object UrlReputationLookup {
    fun check(url: URI): LiveUrlReputation {
        val key = BuildConfig.SAFE_BROWSING_API_KEY.trim()
        if (key.isNotEmpty() && url.userInfo == null) {
            google(url, key)?.let { return it }
        }

        val host = url.host.orEmpty().trimEnd('.')
        if (!host.contains('.') || host.any { it == ':' } || host.all { it.isDigit() || it == '.' }) {
            return LiveUrlReputation("local", "Live domain reputation is unavailable for this address. Showing local checks.")
        }
        return cloudflare(host)
            ?: LiveUrlReputation("local", "Live reputation was unavailable. Showing local checks.")
    }

    private fun google(url: URI, key: String): LiveUrlReputation? {
        // A fragment is interpreted by the browser and is unnecessary for the reputation request.
        val lookupUrl = url.toASCIIString().substringBefore('#')
        val body = JSONObject().apply {
            put("client", JSONObject().put("clientId", "cybershield").put("clientVersion", BuildConfig.VERSION_NAME))
            put("threatInfo", JSONObject().apply {
                put("threatTypes", JSONArray(listOf("MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION")))
                put("platformTypes", JSONArray().put("ANY_PLATFORM"))
                put("threatEntryTypes", JSONArray().put("URL"))
                put("threatEntries", JSONArray().put(JSONObject().put("url", lookupUrl)))
            })
        }
        val address = "https://safebrowsing.googleapis.com/v4/threatMatches:find?key=" + URLEncoder.encode(key, "UTF-8")
        val response = request(address, body) ?: return null
        val matches = response.optJSONArray("matches")
        if (matches != null && matches.length() > 0) {
            return LiveUrlReputation("safe_browsing", "Google Safe Browsing matched this URL to a known threat.", blocked = true)
        }
        if (response.has("matches") && matches == null) return null
        return LiveUrlReputation("safe_browsing", "Google Safe Browsing completed the URL lookup and returned no match.")
    }

    private fun cloudflare(host: String): LiveUrlReputation? {
        val domain = IDN.toASCII(host, IDN.USE_STD3_ASCII_RULES)
        val address = "https://security.cloudflare-dns.com/dns-query?type=A&name=" + URLEncoder.encode(domain, "UTF-8")
        val response = request(address) ?: return null
        val answers = response.optJSONArray("Answer") ?: JSONArray()
        val addresses = (0 until answers.length()).mapNotNull { index ->
            val answer = answers.optJSONObject(index)
            answer?.takeIf { it.optInt("type") == 1 }?.optString("data")?.takeIf(String::isNotBlank)
        }
        return classifyDomain(response.optInt("Status", -1), addresses)
    }

    internal fun classifyDomain(status: Int, addresses: List<String>): LiveUrlReputation? {
        if (status != 0 || addresses.isEmpty()) return null
        if ("0.0.0.0" in addresses) {
            return LiveUrlReputation("cloudflare_dns", "Cloudflare flagged this domain for phishing or malware.", blocked = true)
        }
        return LiveUrlReputation("cloudflare_dns", "Cloudflare returned no block for this domain. The URL path was assessed with local checks.")
    }

    private fun request(address: String, body: JSONObject? = null): JSONObject? {
        val connection = URL(address).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.instanceFollowRedirects = false
            if (body == null) {
                connection.setRequestProperty("Accept", "application/dns-json")
            } else {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.bufferedWriter(Charsets.UTF_8).use { it.write(body.toString()) }
            }
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            JSONObject(connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        } finally {
            connection.disconnect()
        }
    }
}
