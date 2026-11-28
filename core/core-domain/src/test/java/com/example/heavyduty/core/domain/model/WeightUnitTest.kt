package com.example.heavyduty.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WeightUnitTest {

    @Test
    fun `a typed weight comes back exactly as typed`() {
        for (lb in listOf(17.5f, 12.5f, 22.5f, 135f, 2.5f)) assertEquals(lb, lb.toKgFrom(WeightUnit.LB).kgToTyped(WeightUnit.LB))
        for (kg in listOf(61.25f, 11.25f, 60.9f, 100f)) assertEquals(kg, kg.kgToTyped(WeightUnit.KG))
    }

    @Test
    fun `a conversion rounds to a loadable step, halves up`() {
        assertEquals(132.5f, 60f.kgToRounded(WeightUnit.LB)) // 132.28 lb
        assertEquals(61.25f, 135f.toKgFrom(WeightUnit.LB).kgToRounded(WeightUnit.KG)) // 61.235 kg
        assertEquals(17.5f, 17.5f.toKgFrom(WeightUnit.LB).kgToRounded(WeightUnit.LB))
        // Ties go up, both of them: 12.5 → 12 next to 17.5 → 18 was the old half-to-even rounding.
        assertEquals(12.25f, 12.125f.kgToRounded(WeightUnit.KG))
        assertEquals(12.5f, 12.375f.kgToRounded(WeightUnit.KG))
        assertEquals(1.25f, 1.25f.kgToRounded(WeightUnit.KG))
    }

    @Test
    fun `shown exactly in the unit it was typed in, rounded in the other`() {
        val kg = 17.5f.toKgFrom(WeightUnit.LB)

        assertEquals(17.5f, kg.kgShownIn(WeightUnit.LB, typedIn = WeightUnit.LB))
        assertEquals(8f, kg.kgShownIn(WeightUnit.KG, typedIn = WeightUnit.LB)) // 7.94 kg
        assertEquals(60.9f, 60.9f.kgShownIn(WeightUnit.KG, typedIn = WeightUnit.KG))
        assertEquals(61f, 60.9f.kgShownIn(WeightUnit.KG, typedIn = null))
    }

    @Test
    fun `a set shows its weight in its own unit exactly`() {
        val set = WorkoutSet(weight = 12.5f.toKgFrom(WeightUnit.LB), weightUnit = WeightUnit.LB)

        assertEquals(12.5f, set.weightIn(WeightUnit.LB))
        assertEquals(60.9f, WorkoutSet(weight = 60.9f).weightIn(WeightUnit.KG)) // logged before units were saved
    }
}
