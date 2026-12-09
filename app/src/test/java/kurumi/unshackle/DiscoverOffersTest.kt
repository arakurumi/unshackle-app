package kurumi.unshackle

import kurumi.unshackle.core.network.OfferNode
import kurumi.unshackle.core.network.PackageNode
import kurumi.unshackle.data.repository.DiscoveryRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DiscoverOffersTest {
    private fun offer(
        monetization: String,
        price: String? = null,
        currency: String? = null,
        presentation: String? = null,
        tech: List<String> = emptyList(),
        audio: List<String> = emptyList(),
        subs: List<String> = emptyList(),
        packageId: Int = 1,
    ) = OfferNode(
        monetizationType = monetization,
        presentationType = presentation,
        retailPrice = price,
        currency = currency,
        videoTechnology = tech,
        audioLanguages = audio,
        subtitleLanguages = subs,
        standardWebURL = "https://example.com/$packageId",
        packageInfo = PackageNode(packageId = packageId, clearName = "Store $packageId"),
    )

    @Test
    fun `offers merge price quality and languages per package`() {
        val offers = listOf(
            offer("RENT", price = "$19.99", currency = "USD", presentation = "HD", tech = listOf("DOLBY_VISION"), audio = listOf("en"), subs = listOf("en", "es")),
            offer("RENT", price = "$19.99", currency = "USD", presentation = "_4K", tech = listOf("DOLBY_VISION"), audio = listOf("en"), subs = listOf("es")),
            offer("BUY", price = "$24.99", currency = "USD", presentation = "SD"),
        )

        val merged = DiscoveryRepository.mergeOffers(offers).single()

        assertEquals(listOf("RENT", "BUY"), merged.monetization)
        assertEquals("$19.99", merged.price)
        assertEquals(listOf("HD", "Dolby Vision", "4K", "SD"), merged.videoQualities)
        assertEquals(emptyList<String>(), merged.audioQualities)
        assertEquals(listOf("en"), merged.audioLanguages)
        assertEquals(listOf("en", "es"), merged.subtitleLanguages)
    }

    @Test
    fun `video qualities sort by resolution before extra technologies`() {
        val sorted = DiscoveryRepository.sortVideoQualities(
            listOf("SD", "Dolby Vision", "4K", "HDR10", "HD"),
        )

        assertEquals(listOf("4K", "HD", "SD", "Dolby Vision", "HDR10"), sorted)
    }

    @Test
    fun `blank presentation type does not create an empty quality`() {
        val merged = DiscoveryRepository.mergeOffers(
            listOf(offer("FREE", presentation = ""), offer("FREE", presentation = "HD", packageId = 2)),
        )

        val qualities = merged.flatMap { it.videoQualities }
        assertEquals(listOf("HD"), qualities)
    }

    @Test
    fun `sort drops blank entries`() {
        val sorted = DiscoveryRepository.sortVideoQualities(listOf("", "HD", "   ", "Dolby Vision"))

        assertEquals(listOf("HD", "Dolby Vision"), sorted)
    }

    @Test
    fun `free offers have no price`() {
        val merged = DiscoveryRepository.mergeOffers(listOf(offer("FREE", presentation = "HD"))).single()

        assertNull(merged.price)
        assertEquals(listOf("HD"), merged.videoQualities)
    }

    @Test
    fun `currency prefix is added only when price lacks letters`() {
        val prefixed = DiscoveryRepository.mergeOffers(
            listOf(offer("RENT", price = "29.000", currency = "IDR")),
        ).single()
        val asIs = DiscoveryRepository.mergeOffers(
            listOf(offer("RENT", price = "$12.99", currency = "USD")),
        ).single()

        assertEquals("IDR 29.000", prefixed.price)
        assertEquals("$12.99", asIs.price)
    }
}
