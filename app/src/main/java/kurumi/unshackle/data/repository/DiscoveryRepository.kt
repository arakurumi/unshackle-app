package kurumi.unshackle.data.repository

import kurumi.unshackle.core.common.AppError
import kurumi.unshackle.core.common.AppResult
import kurumi.unshackle.core.common.safeApiCall
import kurumi.unshackle.core.network.ContentNode
import kurumi.unshackle.core.network.DetailNode
import kurumi.unshackle.core.network.JustWatchApi
import kurumi.unshackle.core.network.JustWatchQueries
import kurumi.unshackle.core.network.OfferNode
import kurumi.unshackle.core.network.TitleNode
import kurumi.unshackle.core.network.TitlesEnvelope
import kurumi.unshackle.domain.model.DiscoverOffer
import kurumi.unshackle.domain.model.DiscoverTitle
import kurumi.unshackle.domain.model.DiscoverTitleDetail
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiscoveryRepository @Inject constructor(
    private val api: JustWatchApi,
) {
    private data class ListEntry(val at: Long, val value: List<DiscoverTitle>)
    private data class DetailEntry(val at: Long, val value: DiscoverTitleDetail)

    private val listCache = HashMap<String, ListEntry>()
    private val detailCache = HashMap<String, DetailEntry>()

    fun country(): String = Locale.getDefault().country
        .takeIf { it.length == 2 }
        ?.uppercase(Locale.ROOT)
        ?: DEFAULT_REGION

    suspend fun popularMovies(): AppResult<List<DiscoverTitle>> =
        list(country(), objectType = "MOVIE", trending = false)

    suspend fun popularSeries(): AppResult<List<DiscoverTitle>> =
        list(country(), objectType = "SHOW", trending = false)

    suspend fun trendingMovies(): AppResult<List<DiscoverTitle>> =
        list(country(), objectType = "MOVIE", trending = true)

    suspend fun trendingSeries(): AppResult<List<DiscoverTitle>> =
        list(country(), objectType = "SHOW", trending = true)

    suspend fun search(query: String): AppResult<List<DiscoverTitle>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return AppResult.Success(emptyList())
        val country = country()
        val key = "search:$country:${trimmed.lowercase(Locale.ROOT)}"
        listCache[key]?.takeIf { fresh(it.at, SEARCH_TTL) }?.let { return AppResult.Success(it.value) }
        return safeApiCall {
            val envelope = api.popularTitles(
                titlesBody(
                    country = country,
                    query = JustWatchQueries.POPULAR,
                    filter = buildJsonObject {
                        put("searchQuery", trimmed)
                        put("includeTitlesWithoutUrl", true)
                    },
                    first = 20,
                ),
            )
            val titles = envelope.titles()
            listCache[key] = ListEntry(System.currentTimeMillis(), titles)
            titles
        }
    }

    suspend fun detail(id: String, region: String = country()): AppResult<DiscoverTitleDetail> {
        val country = region.takeIf { it.isNotBlank() }?.uppercase(Locale.ROOT) ?: country()
        val key = "$country:$id"
        detailCache[key]?.takeIf { fresh(it.at, DETAIL_TTL) }?.let { return AppResult.Success(it.value) }
        return safeApiCall {
            val envelope = api.titleDetail(
                buildJsonObject {
                    put("query", JustWatchQueries.DETAIL)
                    putJsonObject("variables") {
                        put("nodeId", id)
                        put("country", country)
                        put("language", "en")
                    }
                },
            )
            envelope.errors?.firstOrNull()?.message?.let {
                throw AppError.InvalidResponse(serverMessage = it)
            }
            val node = envelope.data?.node ?: throw AppError.NotFound()
            val title = node.toTitle() ?: throw AppError.NotFound()
            val detail = DiscoverTitleDetail(title = title, offers = node.offers.orEmpty().toOffers())
            detailCache[key] = DetailEntry(System.currentTimeMillis(), detail)
            detail
        }
    }

    private suspend fun list(
        country: String,
        objectType: String,
        trending: Boolean,
    ): AppResult<List<DiscoverTitle>> {
        val key = "$country:$objectType:$trending"
        listCache[key]?.takeIf { fresh(it.at, LIST_TTL) }?.let { return AppResult.Success(it.value) }

        val body = titlesBody(
            country = country,
            query = if (trending) JustWatchQueries.TRENDING else JustWatchQueries.POPULAR,
            filter = buildJsonObject {
                putJsonArray("objectTypes") { add(objectType) }
            },
            first = 24,
        )
        val result = safeApiCall {
            val titles = api.popularTitles(body).titles()
            listCache[key] = ListEntry(System.currentTimeMillis(), titles)
            titles
        }
        if (trending && result is AppResult.Failure) {
            return list(country, objectType, trending = false)
        }
        return result
    }

    private fun TitlesEnvelope.titles(): List<DiscoverTitle> {
        errors?.firstOrNull()?.message?.let {
            throw AppError.InvalidResponse(serverMessage = it)
        }
        return data?.popularTitles?.edges.orEmpty().mapNotNull { it.node.toTitle() }
    }

    private fun TitleNode.toTitle(): DiscoverTitle? {
        val content = content ?: return null
        if (id.isBlank()) return null
        return DiscoverTitle(
            id = id,
            objectType = objectType,
            title = content.title?.takeIf { it.isNotBlank() } ?: return null,
            year = content.originalReleaseYear,
            posterUrl = image(content.posterUrl),
            backdropUrl = image(content.backdrops?.firstOrNull()?.backdropUrl),
            genres = content.genres.orEmpty().mapNotNull { it.translation?.takeIf(String::isNotBlank) },
            synopsis = content.shortDescription?.takeIf { it.isNotBlank() },
            runtime = content.runtime,
            adult = isAdult(content.ageCertification),
        )
    }

    private fun DetailNode.toTitle(): DiscoverTitle? {
        val content: ContentNode = content ?: return null
        val nodeId = id ?: return null
        return DiscoverTitle(
            id = nodeId,
            objectType = objectType.orEmpty(),
            title = content.title?.takeIf { it.isNotBlank() } ?: return null,
            year = content.originalReleaseYear,
            posterUrl = image(content.posterUrl),
            backdropUrl = image(content.backdrops?.firstOrNull()?.backdropUrl),
            genres = content.genres.orEmpty().mapNotNull { it.translation?.takeIf(String::isNotBlank) },
            synopsis = content.shortDescription?.takeIf { it.isNotBlank() },
            runtime = content.runtime,
            adult = isAdult(content.ageCertification),
        )
    }

    private fun List<OfferNode>.toOffers(): List<DiscoverOffer> {
        val rank = listOf("FLATRATE", "FREE", "ADS", "RENT", "BUY")
        val byPackage = LinkedHashMap<Int, DiscoverOffer>()
        val sorted = filter { it.standardWebURL != null && it.packageInfo?.packageId != null }
            .sortedBy { offer ->
                val index = rank.indexOf(offer.monetizationType.orEmpty())
                if (index == -1) rank.size else index
            }
        for (offer in sorted) {
            val pkg = offer.packageInfo ?: continue
            val packageId = pkg.packageId ?: continue
            val url = offer.standardWebURL ?: continue
            val monetization = offer.monetizationType ?: "FLATRATE"
            val existing = byPackage[packageId]
            if (existing != null) {
                if (monetization !in existing.monetization) {
                    byPackage[packageId] = existing.copy(
                        monetization = existing.monetization + monetization,
                    )
                }
                continue
            }
            byPackage[packageId] = DiscoverOffer(
                url = url,
                packageId = packageId,
                packageName = pkg.clearName ?: pkg.technicalName ?: "Unknown",
                iconUrl = image(pkg.icon),
                monetization = listOf(monetization),
            )
        }
        return byPackage.values.toList()
    }

    private fun titlesBody(
        country: String,
        query: String,
        filter: JsonObject,
        first: Int,
    ) = buildJsonObject {
        put("query", query)
        putJsonObject("variables") {
            put("country", country)
            put("language", "en")
            put("filter", filter)
            put("first", first)
            put("profile", "S332")
        }
    }

    private fun image(path: String?): String? = when {
        path.isNullOrBlank() -> null
        path.startsWith("http") -> path
        else -> "https://images.justwatch.com$path"
    }

    private fun isAdult(certification: String?): Boolean {
        val cert = certification?.trim()?.lowercase(Locale.ROOT).orEmpty()
        if (cert.isEmpty()) return false
        if (cert in ADULT_CERTIFICATIONS) return true
        val age = cert.filter(Char::isDigit).toIntOrNull() ?: return false
        return age >= ADULT_AGE
    }

    private fun fresh(at: Long, ttl: Long) = System.currentTimeMillis() - at < ttl

    private companion object {
        const val DEFAULT_REGION = "US"
        val ADULT_CERTIFICATIONS = setOf("nc-17", "x", "xxx")
        const val ADULT_AGE = 18
        const val LIST_TTL = 6 * 60 * 60_000L
        const val SEARCH_TTL = 10 * 60_000L
        const val DETAIL_TTL = 60 * 60_000L
    }
}
