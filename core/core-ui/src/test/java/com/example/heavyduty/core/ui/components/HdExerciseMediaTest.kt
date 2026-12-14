package com.example.heavyduty.core.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.heavyduty.core.domain.model.Exercise
import com.example.heavyduty.core.domain.model.ExerciseType
import com.example.heavyduty.core.domain.model.MuscleGroup
import com.example.heavyduty.core.ui.theme.HeavyDutyTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "es")
class HdExerciseMediaTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(url: String) = compose.setContent {
        HeavyDutyTheme {
            HdExerciseMedia(url = url, contentDescription = "Press de banca", modifier = Modifier.size(64.dp))
        }
    }

    @Test
    fun `an exercise without media shows the placeholder icon`() {
        show(url = "")

        compose.onNodeWithTag(EXERCISE_MEDIA_FALLBACK_TAG).assertIsDisplayed()
    }

    @Test
    fun `media that fails to load falls back to the placeholder icon instead of a blank box`() {
        show(url = "file:///no/such/exercise.png")

        compose.waitUntil(timeoutMillis = 5_000) {
            compose.onAllNodesWithTag(EXERCISE_MEDIA_FALLBACK_TAG).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag(EXERCISE_MEDIA_FALLBACK_TAG).assertIsDisplayed()
    }

    @Test
    fun `the credit names Gym visual and links to its site`() {
        compose.setContent { HeavyDutyTheme { HdExerciseMediaCredit() } }

        compose.onNodeWithText("© Gym visual — gymvisual.com").assertIsDisplayed()
    }

    @Test
    fun `only catalog exercises with media must carry the credit`() {
        val catalog = Exercise(
            name = "Press de banca",
            imageUrl = "https://example.org/0025.png",
            muscleGroup = MuscleGroup.CHEST,
            exerciseType = ExerciseType.STRENGTH
        )

        assertTrue(catalog.hasCatalogMedia)
        assertFalse(catalog.copy(imageUrl = "").hasCatalogMedia)
        assertFalse(catalog.copy(isCustom = true).hasCatalogMedia)
    }
}
