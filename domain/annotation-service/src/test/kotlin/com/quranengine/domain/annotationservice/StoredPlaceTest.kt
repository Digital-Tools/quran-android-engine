package com.quranengine.domain.annotationservice

import com.quranengine.model.quranannotations.NamedPlace
import org.junit.Assert.assertEquals
import org.junit.Test

class StoredPlaceTest {
    @Test
    fun readsBackWhatItWrote() {
        val places = listOf(
            StoredPlace("a", "Khitma ya Ramadhani", NamedPlace.Color.GOLD, 2, 255),
            StoredPlace("b", "Review", NamedPlace.Color.BLUE, 114, 1),
        )
        assertEquals(places, StoredPlace.parse(StoredPlace.format(places)))
    }

    @Test
    fun skipsWhatItCannotRead() {
        assertEquals(emptyList<StoredPlace>(), StoredPlace.parse(""))
        assertEquals(emptyList<StoredPlace>(), StoredPlace.parse("a\tname\tPINK\t1\t1\nhalf"))
    }
}
