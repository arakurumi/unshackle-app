package kurumi.unshackle

import kurumi.unshackle.core.common.AppJson
import kurumi.unshackle.core.network.DetailEnvelope
import kurumi.unshackle.core.network.TitlesEnvelope
import kurumi.unshackle.data.repository.DiscoveryRepository
import kurumi.unshackle.domain.model.DiscoverTitle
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

    private fun title(id: String, type: String = "MOVIE") = DiscoverTitle(
        id = id,
        objectType = type,
        title = "Title $id",
        year = 2024,
        posterUrl = null,
        backdropUrl = null,
        genres = emptyList(),
        synopsis = null,
        productionCountries = emptyList(),
        runtime = null,
    )

    @Test
    fun `hero alternates shows and movies capped at four each`() {
        val movies = (1..16).map { title("m$it") }
        val shows = (1..16).map { title("s$it", "SHOW") }

        val hero = DiscoveryRepository.mergeHero(movies, shows)

        assertEquals(8, hero.size)
        assertEquals(listOf("s1", "m1", "s2", "m2"), hero.take(4).map { it.id })
        assertEquals(4, hero.count { it.id.startsWith("m") })
        assertEquals(4, hero.count { it.id.startsWith("s") })
    }

    @Test
    fun `hero handles a short side and duplicate ids`() {
        val movies = listOf(title("m1"), title("shared"))
        val shows = listOf(title("s1", "SHOW"), title("shared", "SHOW"))

        assertEquals(
            listOf("s1", "m1", "shared"),
            DiscoveryRepository.mergeHero(movies, shows).map { it.id },
        )
    }
}
