package kurumi.unshackle.domain.model

data class DiscoverTitle(
    val id: String,
    val objectType: String,
    val title: String,
    val year: Int?,
    val posterUrl: String?,
    val backdropUrl: String?,
    val genres: List<String>,
    val synopsis: String?,
    val productionCountries: List<String>,
    val runtime: Int?,
) {
    val isSeries: Boolean get() = objectType.equals("SHOW", ignoreCase = true)
}

data class DiscoverOffer(
    val url: String,
    val packageId: Int,
    val packageName: String,
    val iconUrl: String?,
    val monetization: List<String>,
)

data class DiscoverTitleDetail(
    val title: DiscoverTitle,
    val offers: List<DiscoverOffer>,
)
