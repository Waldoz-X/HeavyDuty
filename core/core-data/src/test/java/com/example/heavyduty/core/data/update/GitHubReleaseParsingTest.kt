package com.example.heavyduty.core.data.update

import com.example.heavyduty.core.domain.model.AppVersion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** GitHub's answers, as saved from the real thing and as a tampered one could look. */
class GitHubReleaseParsingTest {

    private fun answer(
        tag: String = "v0.2.2",
        assetName: String = "HeavyDuty.apk",
        url: String = OFFICIAL,
        body: String = "**Nuevo**\\n- Algo"
    ) = """
        {"tag_name":"$tag","name":"HeavyDuty $tag","body":"$body",
         "assets":[{"name":"$assetName","browser_download_url":"$url","size":4708921}]}
    """.trimIndent()

    @Test
    fun aRealAnswerBecomesTheRelease() {
        val release = parseLatestRelease(answer())!!

        assertEquals(AppVersion(0, 2, 2), release.version)
        assertEquals(OFFICIAL, release.downloadUrl)
        assertEquals("Nuevo\nAlgo", release.notes)
    }

    @Test
    fun anAnswerTheAppCantOfferIsNoRelease() {
        assertNull(parseLatestRelease(answer(url = "https://evil.example/HeavyDuty.apk")))
        assertNull(parseLatestRelease(answer(assetName = "Other.apk")))
        assertNull(parseLatestRelease(answer(tag = "latest")))
        assertNull(parseLatestRelease("""{"message":"API rate limit exceeded"}"""))
        assertNull(parseLatestRelease("<html>not json</html>"))
        assertNull(parseLatestRelease(""))
    }

    private companion object {
        const val OFFICIAL = "https://github.com/Waldoz-X/HeavyDuty/releases/download/v0.2.2/HeavyDuty.apk"
    }
}
