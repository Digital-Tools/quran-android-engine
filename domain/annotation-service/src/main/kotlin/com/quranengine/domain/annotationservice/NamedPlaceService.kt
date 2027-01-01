package com.quranengine.domain.annotationservice

import com.quranengine.core.preferences.PreferenceKey
import com.quranengine.core.preferences.Preferences
import com.quranengine.model.quranannotations.NamedPlace
import com.quranengine.model.qurankit.AyahNumber
import com.quranengine.model.qurankit.Page
import com.quranengine.model.qurankit.Quran
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * Keeps up to three named places. Each one remembers the first ayah of its page,
 * so it stays at the same words when the reader changes mushaf.
 */
class NamedPlaceService(private val preferences: Preferences) {

    private val stored = MutableStateFlow(StoredPlace.parse(preferences.valueForKey(KEY)))

    fun places(quran: Quran): Flow<List<NamedPlace>> = stored.map { places ->
        places.mapNotNull { place ->
            AyahNumber(quran, place.sura, place.ayah)?.let {
                NamedPlace(id = place.id, name = place.name, color = place.color, page = it.page)
            }
        }
    }

    /** Does nothing without a name or when there are three places already. */
    fun add(name: String, page: Page) {
        val clean = cleaned(name) ?: return
        if (stored.value.size >= MAX_PLACES) return
        val used = stored.value.map { it.color }
        val color = NamedPlace.Color.entries.first { it !in used }
        val ayah = page.firstVerse
        save(stored.value + StoredPlace(UUID.randomUUID().toString(), clean, color, ayah.sura.suraNumber, ayah.ayah))
    }

    fun move(id: String, page: Page) {
        val ayah = page.firstVerse
        update(id) { it.copy(sura = ayah.sura.suraNumber, ayah = ayah.ayah) }
    }

    fun rename(id: String, name: String) {
        val clean = cleaned(name) ?: return
        update(id) { it.copy(name = clean) }
    }

    fun remove(id: String) = save(stored.value.filter { it.id != id })

    private fun update(id: String, change: (StoredPlace) -> StoredPlace) =
        save(stored.value.map { if (it.id == id) change(it) else it })

    private fun save(places: List<StoredPlace>) {
        preferences.setValue(StoredPlace.format(places), KEY)
        stored.value = places
    }

    companion object {
        const val MAX_PLACES = 3
        const val MAX_NAME_LENGTH = 30
        private val KEY = PreferenceKey("named-places", "")

        private fun cleaned(name: String): String? =
            name.replace(Regex("\\s+"), " ").trim().take(MAX_NAME_LENGTH).ifEmpty { null }
    }
}

/** One line per place, its fields between tabs; a name never has either. */
internal data class StoredPlace(
    val id: String,
    val name: String,
    val color: NamedPlace.Color,
    val sura: Int,
    val ayah: Int,
) {
    companion object {
        fun format(places: List<StoredPlace>): String =
            places.joinToString("\n") { "${it.id}\t${it.name}\t${it.color}\t${it.sura}\t${it.ayah}" }

        fun parse(text: String): List<StoredPlace> = text.lines().mapNotNull { line ->
            val fields = line.split("\t")
            if (fields.size != 5) return@mapNotNull null
            StoredPlace(
                id = fields[0],
                name = fields[1],
                color = NamedPlace.Color.entries.firstOrNull { it.name == fields[2] } ?: return@mapNotNull null,
                sura = fields[3].toIntOrNull() ?: return@mapNotNull null,
                ayah = fields[4].toIntOrNull() ?: return@mapNotNull null,
            )
        }
    }
}
