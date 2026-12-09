package kurumi.unshackle.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.POST

interface JustWatchApi {
    @POST("graphql")
    suspend fun popularTitles(@Body body: JsonObject): TitlesEnvelope

    @POST("graphql")
    suspend fun trendingTitles(@Body body: JsonObject): TitlesEnvelope

    @POST("graphql")
    suspend fun titleDetail(@Body body: JsonObject): DetailEnvelope
}

private const val D = "\u0024"

object JustWatchQueries {
    val POPULAR: String = """
query Titles(${D}country: Country!, ${D}language: Language!, ${D}filter: TitleFilter!, ${D}first: Int!, ${D}profile: PosterProfile) {
  popularTitles(country: ${D}country, filter: ${D}filter, first: ${D}first, sortBy: POPULAR, sortRandomSeed: 0) {
    edges { node {
      id
      objectType
      content(country: ${D}country, language: ${D}language) {
        title
        originalReleaseYear
        shortDescription
        productionCountries
        runtime
        genres { translation(language: ${D}language) }
        posterUrl(profile: ${D}profile, format: JPG)
        backdrops(profile: S1920, format: JPG) { backdropUrl }
      }
    } }
  }
}
""".trimIndent()

    val TRENDING: String = """
query Titles(${D}country: Country!, ${D}language: Language!, ${D}filter: TitleFilter!, ${D}first: Int!, ${D}profile: PosterProfile) {
  popularTitles(country: ${D}country, filter: ${D}filter, first: ${D}first, sortBy: TRENDING, sortRandomSeed: 0) {
    edges { node {
      id
      objectType
      content(country: ${D}country, language: ${D}language) {
        title
        originalReleaseYear
        shortDescription
        productionCountries
        runtime
        genres { translation(language: ${D}language) }
        posterUrl(profile: ${D}profile, format: JPG)
        backdrops(profile: S1920, format: JPG) { backdropUrl }
      }
    } }
  }
}
""".trimIndent()

    val DETAIL: String = """
query TitleDetail(${D}nodeId: ID!, ${D}country: Country!, ${D}language: Language!) {
  node(id: ${D}nodeId) {
    ... on MovieOrShow {
      id
      objectType
      content(country: ${D}country, language: ${D}language) {
        title
        originalReleaseYear
        shortDescription
        productionCountries
        runtime
        fullPath
        genres { translation(language: ${D}language) }
        posterUrl(profile: S718, format: JPG)
        backdrops(profile: S1920, format: JPG) { backdropUrl }
      }
      offers(country: ${D}country, platform: WEB, filter: {}) {
        monetizationType
        presentationType
        retailPrice(language: ${D}language)
        currency
        videoTechnology
        audioLanguages
        subtitleLanguages
        standardWebURL
        package { packageId clearName technicalName icon(profile: S100) }
      }
    }
  }
}
""".trimIndent()
}

@Serializable
data class GqlError(val message: String? = null)

@Serializable
data class TitlesEnvelope(
    val data: TitlesData? = null,
    val errors: List<GqlError>? = null,
)

@Serializable
data class TitlesData(val popularTitles: PopularTitles? = null)

@Serializable
data class PopularTitles(val edges: List<TitleEdge> = emptyList())

@Serializable
data class TitleEdge(val node: TitleNode)

@Serializable
data class TitleNode(
    val id: String = "",
    val objectType: String = "",
    val content: ContentNode? = null,
)

@Serializable
data class ContentNode(
    val title: String? = null,
    val originalReleaseYear: Int? = null,
    val shortDescription: String? = null,
    val productionCountries: List<String>? = null,
    val runtime: Int? = null,
    val fullPath: String? = null,
    val genres: List<GenreNode>? = null,
    val posterUrl: String? = null,
    val backdrops: List<BackdropNode>? = null,
)

@Serializable
data class GenreNode(val translation: String? = null)

@Serializable
data class BackdropNode(val backdropUrl: String? = null)

@Serializable
data class DetailEnvelope(
    val data: DetailData? = null,
    val errors: List<GqlError>? = null,
)

@Serializable
data class DetailData(val node: DetailNode? = null)

@Serializable
data class DetailNode(
    val id: String? = null,
    val objectType: String? = null,
    val content: ContentNode? = null,
    val offers: List<OfferNode>? = null,
)

@Serializable
data class OfferNode(
    val monetizationType: String? = null,
    val presentationType: String? = null,
    val retailPrice: String? = null,
    val currency: String? = null,
    val videoTechnology: List<String>? = null,
    val audioLanguages: List<String>? = null,
    val subtitleLanguages: List<String>? = null,
    val standardWebURL: String? = null,
    @SerialName("package")
    val packageInfo: PackageNode? = null,
)

@Serializable
data class PackageNode(
    val packageId: Int? = null,
    val clearName: String? = null,
    val technicalName: String? = null,
    val icon: String? = null,
)
