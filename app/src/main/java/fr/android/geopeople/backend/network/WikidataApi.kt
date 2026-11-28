package fr.android.geopeople.backend.network

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class WikidataPerson(
    val birthDate: String?,
    val deathDate: String?,
    val birthPlace: String?,
    val occupation: String?,
    val imageUrl: String?,
)

object WikidataApi {
    private const val API_URL = "https://www.wikidata.org/w/api.php"
    private const val USER_AGENT = "GeoPeople/1.0 (Android school project)"

    suspend fun searchEntityId(name: String): String? = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(name, "UTF-8")
            val url = "$API_URL?action=wbsearchentities&search=$encoded&language=fr&limit=1&format=json"
            val json = fetchJson(url)
            val search = json?.optJSONArray("search")
            if (json != null && search != null && search.length() > 0) {
                search.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("WikidataApi", "Recherche échouée: ${e.message}")
            null
        }
    }

    suspend fun getPersonDetails(entityId: String): WikidataPerson? = withContext(Dispatchers.IO) {
        try {
            val url =
                "$API_URL?action=wbgetentities&ids=$entityId&props=claims&languages=fr&format=json"
            val json = fetchJson(url)
            val entity = json?.optJSONObject("entities")?.optJSONObject(entityId)
            val claims = entity?.optJSONObject("claims")

            if (json != null && entity != null && claims != null) {
                val birthDate = formatWikidataTime(extractTimeValue(claims, "P569"))
                val deathDate = formatWikidataTime(extractTimeValue(claims, "P570"))
                val birthPlaceId = extractEntityId(claims, "P19")
                val occupationId = extractEntityId(claims, "P106")
                val imageFileName = extractStringValue(claims, "P18")

                val labelIds = listOfNotNull(birthPlaceId, occupationId).distinct()
                val labels = if (labelIds.isNotEmpty()) fetchLabels(labelIds) else emptyMap()

                WikidataPerson(
                    birthDate = birthDate,
                    deathDate = deathDate,
                    birthPlace = birthPlaceId?.let { labels[it] },
                    occupation = occupationId?.let { labels[it] },
                    imageUrl = imageFileName?.let { commonsImageUrl(it) },
                )
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("WikidataApi", "Détails échoués: ${e.message}")
            null
        }
    }

    fun wikidataPageUrl(entityId: String): String =
        "https://www.wikidata.org/wiki/$entityId"

    /** P18 → fichier Commons, servi via Special:FilePath (redirige vers le JPEG). */
    fun commonsImageUrl(fileName: String): String {
        val path = fileName.trim().replace(" ", "_")
        return "https://commons.wikimedia.org/wiki/Special:FilePath/$path?width=400"
    }

    private fun extractStringValue(claims: JSONObject, property: String): String? {
        val claimList = claims.optJSONArray(property) ?: return null
        if (claimList.length() == 0) return null
        val mainsnak = claimList.getJSONObject(0).optJSONObject("mainsnak") ?: return null
        val datavalue = mainsnak.optJSONObject("datavalue") ?: return null
        return datavalue.optString("value").takeIf { it.isNotBlank() }
    }

    private fun extractTimeValue(claims: JSONObject, property: String): String? {
        val claimList = claims.optJSONArray(property) ?: return null
        if (claimList.length() == 0) return null
        val mainsnak = claimList.getJSONObject(0).optJSONObject("mainsnak") ?: return null
        val datavalue = mainsnak.optJSONObject("datavalue") ?: return null
        return datavalue.optJSONObject("value")?.optString("time")
    }

    private fun extractEntityId(claims: JSONObject, property: String): String? {
        val claimList = claims.optJSONArray(property) ?: return null
        if (claimList.length() == 0) return null
        val mainsnak = claimList.getJSONObject(0).optJSONObject("mainsnak") ?: return null
        val datavalue = mainsnak.optJSONObject("datavalue") ?: return null
        return datavalue.optJSONObject("value")?.optString("id")
    }

    private fun formatWikidataTime(time: String?): String? {
        if (time.isNullOrBlank()) return null
        // Ex: "+1802-02-26T00:00:00Z" → "26/02/1802"
        val cleaned = time.removePrefix("+").substringBefore("T")
        val parts = cleaned.split("-")
        if (parts.size != 3) return cleaned
        return "${parts[2]}/${parts[1]}/${parts[0]}"
    }

    private fun fetchLabels(ids: List<String>): Map<String, String> {
        val url =
            "$API_URL?action=wbgetentities&ids=${ids.joinToString("|")}&props=labels&languages=fr|en&format=json"
        val json = fetchJson(url) ?: return emptyMap()
        val entities = json.optJSONObject("entities") ?: return emptyMap()
        val result = mutableMapOf<String, String>()
        for (key in entities.keys()) {
            val entity = entities.optJSONObject(key) ?: continue
            val labels = entity.optJSONObject("labels") ?: continue
            val label = labels.optJSONObject("fr")?.optString("value")
                ?: labels.optJSONObject("en")?.optString("value")
            if (!label.isNullOrBlank()) result[key] = label
        }
        return result
    }

    private fun fetchJson(urlString: String): JSONObject? {
        val connection = URL(urlString).openConnection() as HttpURLConnection
        connection.requestMethod = "GET"
        connection.setRequestProperty("User-Agent", USER_AGENT)
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        return try {
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val body = connection.inputStream.bufferedReader().readText()
                JSONObject(body)
            } else null
        } finally {
            connection.disconnect()
        }
    }
}
