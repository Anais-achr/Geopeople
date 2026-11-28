package fr.android.geopeople.backend.network

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Wikipedia(
    val title: String,
    val description: String,
    val extract: String,
    val thumbnailUrl: String?,
    val pageUrl: String?,
    val wikidataId: String?,
)

object WikipediaApi {
    suspend fun getSummary(pageName: String): Wikipedia? = withContext(Dispatchers.IO) {
        val url =
            URL("https://fr.wikipedia.org/api/rest_v1/page/summary/${pageName.replace(" ", "_")}")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().readText()
                val json = JSONObject(response)
                val wikidataId = json.optString("wikibase_item").takeIf { it.isNotBlank() }
                Wikipedia(
                    title = json.optString("title"),
                    description = json.optString("description"),
                    extract = json.optString("extract"),
                    thumbnailUrl = json.optJSONObject("thumbnail")?.optString("source"),
                    pageUrl = json.optJSONObject("content_urls")
                        ?.optJSONObject("desktop")
                        ?.optString("page"),
                    wikidataId = wikidataId,
                )
            } else null
        } catch (e: Exception) {
            Log.e("WikipediaApi", "Erreur: ${e.message}")
            null
        } finally {
            connection.disconnect()
        }
    }

    suspend fun getImage(url: String): Bitmap? = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.use { BitmapFactory.decodeStream(it) }
            } else null
        } catch (e: Exception) {
            Log.e("WikipediaApi", "Image: ${e.message}")
            null
        } finally {
            connection.disconnect()
        }
    }
}
