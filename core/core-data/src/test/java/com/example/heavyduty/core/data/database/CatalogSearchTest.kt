package com.example.heavyduty.core.data.database

import com.example.heavyduty.core.data.database.SeedData.ExerciseDto
import com.example.heavyduty.core.data.database.mapper.toDomain
import com.example.heavyduty.core.domain.model.Exercise
import com.example.heavyduty.core.domain.model.MuscleGroup
import com.example.heavyduty.core.domain.model.searchExercises
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * The search over the real bundled catalog, as a lifter types it: the plain exercise comes first,
 * before its variants. A fake list can't catch what the 1324 real names do to the order.
 */
class CatalogSearchTest {

    private val defaultLocale = Locale.getDefault()

    @Before
    fun spanish() = Locale.setDefault(Locale.forLanguageTag("es"))

    @After
    fun restore() = Locale.setDefault(defaultLocale)

    private fun first(query: String) = catalog.searchExercises(query).first().name

    @Test
    fun pluralsFindThePlainExerciseFirst() {
        assertEquals("Dominada", first("dominadas"))
        assertEquals("Dominada", first("dominada"))
        assertEquals("Flexión", first("flexiones"))
    }

    @Test
    fun commonSearchesStartWithTheClassic() {
        assertEquals("Press de banca con barra", first("press banca"))
        assertEquals("Peso muerto con barra", first("peso muerto"))
        assertEquals("Fondos de pecho", first("fondos"))
        assertEquals("Elevación lateral con mancuernas", first("elevaciones laterales"))
        assertEquals("Sentadilla completa con barra", first("sentadilla"))
        assertEquals("Remo inclinado con barra", first("remo"))
        assertEquals("Curl con barra", first("curl"))
    }

    @Test
    fun aMuscleInTheSearchMeansExercisesForThatMuscle() {
        // "bíceps" also means "curl": a forearm curl ("Curl de dedos") used to come first.
        assertEquals("Curl con barra", first("curl biceps"))
        assertEquals(MuscleGroup.BICEPS, catalog.searchExercises("curl biceps").take(3).map { it.muscleGroup }.distinct().single())
        // A muscle alone lists its classics, not names that merely contain the word.
        assertEquals("Press de banca con barra", first("pecho"))
        assertEquals("Jalón de tríceps en polea", first("triceps"))
        assertEquals("Elevación de talones de pie con barra", first("gemelos"))
    }

    private companion object {
        val catalog: List<Exercise> by lazy {
            val gson = Gson()
            val names: Map<String, String> =
                gson.fromJson(File("src/main/assets/exercise_names_es.json").readText(), object : TypeToken<Map<String, String>>() {}.type)
            val dtos: List<ExerciseDto> =
                gson.fromJson(File("src/main/assets/exercises.json").readText(), object : TypeToken<List<ExerciseDto>>() {}.type)
            dtos.mapIndexed { i, dto -> dto.toEntity(names).copy(id = i + 1L).toDomain() }
        }
    }
}
