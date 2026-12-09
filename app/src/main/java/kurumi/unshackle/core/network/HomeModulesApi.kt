package kurumi.unshackle.core.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.POST

interface HomeModulesApi {
    @POST(GRAPHQL_PATH)
    suspend fun homeModules(@Body body: JsonObject): HomeModulesEnvelope
}

@Serializable
data class HomeModulesEnvelope(
    val data: HomeModulesData? = null,
    val errors: List<GqlError>? = null,
)

@Serializable
data class HomeModulesData(val urlV2: HomeUrl? = null)

@Serializable
data class HomeUrl(val node: HomePageNode? = null)

@Serializable
data class HomePageNode(val modules: List<HomeModuleNode> = emptyList())

@Serializable
data class HomeModuleNode(
    val type: String? = null,
    val packagesWithTitles: List<PackageTitlesNode>? = null,
)

@Serializable
data class PackageTitlesNode(
    @SerialName("package")
    val packageInfo: ChartPackageNode? = null,
    val titlesWithTrend: List<TitleWithTrendNode>? = null,
)

@Serializable
data class ChartPackageNode(
    val packageId: Int? = null,
    val clearName: String? = null,
    val shortName: String? = null,
    val technicalName: String? = null,
    val icon: String? = null,
)

@Serializable
data class TitleWithTrendNode(
    val trend: String? = null,
    val title: ChartTitleNode? = null,
)

@Serializable
data class ChartTitleNode(
    val id: String = "",
    val objectType: String = "",
    val content: ContentNode? = null,
)
