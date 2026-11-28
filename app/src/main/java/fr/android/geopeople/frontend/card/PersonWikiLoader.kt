package fr.android.geopeople.frontend.card

import android.graphics.Bitmap
import fr.android.geopeople.backend.data.Test
import fr.android.geopeople.backend.network.WikidataApi
import fr.android.geopeople.backend.network.WikidataPerson
import fr.android.geopeople.backend.network.Wikipedia
import fr.android.geopeople.backend.network.WikipediaApi

data class PersonWikiProfile(
    val summary: Wikipedia?,
    val wikidata: WikidataPerson?,
    val wikidataId: String?,
) {
    val imageUrl: String?
        get() = wikidata?.imageUrl ?: summary?.thumbnailUrl
}

object PersonWikiLoader {
    private val profileCache = mutableMapOf<String, PersonWikiProfile?>()
    private val bitmapCache = mutableMapOf<String, Bitmap?>()

    suspend fun loadProfile(personName: String): PersonWikiProfile? {
        if (personName.isBlank() || personName == Test.DEBUG_CARD_NAME) return null
        profileCache[personName]?.let { return it }

        val wiki = WikipediaApi.getSummary(personName)
        val entityId = wiki?.wikidataId ?: WikidataApi.searchEntityId(personName)
        val wikidata = entityId?.let { WikidataApi.getPersonDetails(it) }
        return PersonWikiProfile(wiki, wikidata, entityId).also {
            profileCache[personName] = it
        }
    }

    suspend fun loadBitmap(personName: String): Bitmap? {
        if (personName.isBlank() || personName == Test.DEBUG_CARD_NAME) return null
        bitmapCache[personName]?.let { return it }

        val url = loadProfile(personName)?.imageUrl ?: return null
        val bitmap = WikipediaApi.getImage(url)
        if (bitmap != null) bitmapCache[personName] = bitmap
        return bitmap
    }
}
