package kurumi.unshackle

import kurumi.unshackle.core.common.AppJson
import kurumi.unshackle.core.network.DetailEnvelope
import kurumi.unshackle.core.network.TitlesEnvelope
import kurumi.unshackle.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DiscoverModelsTest {
    @Test
    fun `titles envelope parses popular edges`() {
        val json = """
            {"data":{"popularTitles":{"edges":[{"node":{"id":"ts1","objectType":"MOVIE","content":{"title":"Dune","originalReleaseYear":2021,"runtime":155,"ageCertification":"12","genres":[{"translation":"Science Fiction"}],"posterUrl":"/poster/x.jpg","backdrops":[{"backdropUrl":"/backdrop/x.jpg"}]}}}]}}}
        """.trimIndent()

        val envelope = AppJson.decodeFromString<TitlesEnvelope>(json)
        val node = envelope.data?.popularTitles?.edges?.single()?.node

        assertNotNull(node)
        assertEquals("Dune", node?.content?.title)
        assertEquals(2021, node?.content?.originalReleaseYear)
        assertEquals("/backdrop/x.jpg", node?.content?.backdrops?.firstOrNull()?.backdropUrl)
    }

    @Test
    fun `titles envelope parses production countries`() {
        val json = """
            {"data":{"popularTitles":{"edges":[{"node":{"id":"ts9","objectType":"SHOW","content":{"title":"The Rules","productionCountries":["TH","SG"]}}}]}}}
        """.trimIndent()

        val envelope = AppJson.decodeFromString<TitlesEnvelope>(json)
        val content = envelope.data?.popularTitles?.edges?.single()?.node?.content

        assertEquals(listOf("TH", "SG"), content?.productionCountries)
    }

    @Test
    fun `detail envelope maps the package field`() {
        val json = """
            {"data":{"node":{"id":"ts2","objectType":"SHOW","content":{"title":"Severance"},"offers":[{"monetizationType":"FLATRATE","standardWebURL":"https://tv.apple.com/x","package":{"packageId":2,"clearName":"Apple TV","technicalName":"atv","icon":"/icon/atv.png"}}]}}}
        """.trimIndent()

        val envelope = AppJson.decodeFromString<DetailEnvelope>(json)
        val offer = envelope.data?.node?.offers?.single()

        assertEquals("Apple TV", offer?.packageInfo?.clearName)
        assertEquals(2, offer?.packageInfo?.packageId)
        assertEquals("https://tv.apple.com/x", offer?.standardWebURL)
    }

    @Test
    fun `theme mode resolves system and explicit values`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.from(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.from("system"))
        assertEquals(ThemeMode.DARK, ThemeMode.from("dark"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.from("light"))
    }
}
