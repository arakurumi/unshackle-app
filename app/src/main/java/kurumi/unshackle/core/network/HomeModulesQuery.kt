package kurumi.unshackle.core.network

internal object HomeModulesQuery {
    const val OPERATION = "GetHomeModules"

    val QUERY: String = """
query GetHomeModules(${'$'}fullPath: String!, ${'$'}site: String, ${'$'}country: Country!, ${'$'}language: Language!, ${'$'}platform: Platform! = WEB, ${'$'}locale: String!, ${'$'}watchNowFilter: WatchNowOfferFilter!, ${'$'}packages: [String!], ${'$'}includeUnreleasedEpisodes: Boolean = false, ${'$'}excludeTextRecommendationTitle: Boolean = false, ${'$'}includeStandaloneModules: Boolean = false, ${'$'}withPastEvents: Boolean = true, ${'$'}withOffers: Boolean = true, ${'$'}cursor: Int) {
     ...homeModulesURLV2Query 
}  fragment homeModulesURLV2Query on Query {
     urlV2(fullPath: ${'$'}fullPath, site: ${'$'}site) {
         __typename     fullPath     locale     objectType     heading1     heading2     hrefLangTags(locale: ${'$'}locale) {
             href       hrefLang       locale       __typename 
    }     htmlContent     htmlContentJson     id     urlID     metaDescription     metaKeywords     metaRobots     metaTitle     node {
             ...HomeModules       __typename 
    } 
  }   __typename 
}  fragment HomeModules on HomePage {
     id   __typename   modules(cursor: ${'$'}cursor) {
         ...SpotlightModuleContainer     ...TitleListModuleFields     ...PackageTitlesModuleFields     ...RelatedTitlesModule     ...SportsModuleFields     ...EditorialModuleFields     ...W2WModuleFields     ...FeatureRotatorContainer     ...FeatureRotatorModuleContainer     ...TVODModuleContainer     ...AVODModuleContainer     ...Distributor     ...ExclusivelyFreeOnJWTV     ...NewOnJWTV     ...JWTVWithHighIMDBRating     ...Top5GenreJWTV     ...HiddenGemJWTV     ...JWTVHighestRatingIMDB     ...SpotLightContinueWatching     ...SpotLightContinueWatchingJWTV     ...StandaloneHMSpotlightGoingViral @include(if: ${'$'}includeStandaloneModules)     ...StandaloneHMSpotlightTrendingToday @include(if: ${'$'}includeStandaloneModules)     __typename 
  }   nextCursor(cursor: ${'$'}cursor) 
}  fragment SpotlightModuleContainer on HMSpotlight {
     ...ModuleInfo   modules {
         ...SpotlightModuleFields     __typename 
  }   __typename 
}  fragment ModuleInfo on HomeModule {
     __typename   moduleID   type   category   layout   monetizationType   translatables {
         title     badge     cta     __typename 
  } 
}  fragment SpotlightModuleFields on HomeModule {
     ... on HMSpotlightNewOnYourWatchlist {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       ... on MovieOrShowOrSeason {
                 content(country: ${'$'}country, language: ${'$'}language) {
                     isReleasedV2(country: ${'$'}country)           upcomingReleases(releaseTypes: [DIGITAL]) {
                         releaseDate             __typename 
          }           __typename 
        }         __typename 
      }       __typename 
    }     __typename 
  }   ... on HMSpotlightNewSimilarToLikedTitle {
         ...ModuleInfo     likedTitle {
             id       content(country: ${'$'}country, language: ${'$'}language) {
                 backdrops {
                     backdropUrl           __typename 
        }         __typename 
      }       __typename 
    }     titles {
             ...ModuleTitleFields       ... on MovieOrShowOrSeason {
                 content(country: ${'$'}country, language: ${'$'}language) {
                     isReleasedV2(country: ${'$'}country)           upcomingReleases(releaseTypes: [DIGITAL]) {
                         releaseDate             __typename 
          }           __typename 
        }         __typename 
      }       __typename 
    }     __typename 
  }   ... on HMSpotlightNewWithHighRatings {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       ... on MovieOrShowOrSeason {
                 content(country: ${'$'}country, language: ${'$'}language) {
                     isReleasedV2(country: ${'$'}country)           upcomingReleases(releaseTypes: [DIGITAL]) {
                         releaseDate             __typename 
          }           __typename 
        }         __typename 
      }       __typename 
    }     __typename 
  }   ... on HMSpotlightContinueWatching {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ...StandaloneHMSpotlightGoingViral   ...StandaloneHMSpotlightTrendingToday   __typename 
}  fragment ModuleTitleFields on MovieOrShowOrSeason {
     ...ModuleTitleFieldsBase   watchNowOffer(country: ${'$'}country, platform: ${'$'}platform, filter: ${'$'}watchNowFilter) {
         ...WatchNowOffer     __typename 
  }   __typename 
}  fragment ModuleTitleFieldsBase on MovieOrShowOrSeason {
     __typename   id   objectId   objectType   offerCount(country: ${'$'}country, platform: ${'$'}platform)   freeOffersCount: offerCount(     country: ${'$'}country     platform: WEB     filter: {
    monetizationTypes: [FREE, ADS]
  }   )   content(country: ${'$'}country, language: ${'$'}language) {
         title     shortDescription     originalReleaseYear     runtime     fullPath     backdrops {
             backdropUrl       __typename 
    }     posterUrl(profile: S332, format: WEBP)     genres {
             id       translation(language: ${'$'}language)       __typename 
    }     scoring {
             ...Scoring       __typename 
    }     __typename 
  }   ... on MovieOrShow {
         watchlistEntryV2 {
             createdAt       __typename 
    }     likelistEntry {
             createdAt       __typename 
    }     dislikelistEntry {
             createdAt       __typename 
    }     customlistEntries {
             createdAt       __typename 
    }     __typename 
  }   ... on Movie {
         seenlistEntry {
             createdAt       __typename 
    }     __typename 
  }   ... on Show {
         seenState(country: ${'$'}country) {
             seenEpisodeCount       releasedEpisodeCount       progress       caughtUp       lastSeenEpisodeNumber       lastSeenSeasonNumber       __typename 
    }     watchNextEpisode(       country: ${'$'}country       includeUnreleasedEpisodes: ${'$'}includeUnreleasedEpisodes     ) {
             id       objectId       objectType       offerCount(country: ${'$'}country, platform: ${'$'}platform)       season {
                 id         content(country: ${'$'}country, language: ${'$'}language) {
                     fullPath           posterUrl(profile: S332, format: WEBP)           __typename 
        }         seenState(country: ${'$'}country) {
                     releasedEpisodeCount           seenEpisodeCount           progress           __typename 
        }         __typename 
      }       content(country: ${'$'}country, language: ${'$'}language) {
                 title         episodeNumber         seasonNumber         upcomingReleases(releaseTypes: [DIGITAL]) @include(if: ${'$'}includeUnreleasedEpisodes) {
                     releaseDate           label           __typename 
        }         __typename 
      }       watchNowOffer(country: ${'$'}country, platform: ${'$'}platform, filter: ${'$'}watchNowFilter) {
                 ...WatchNowOffer         __typename 
      }       show {
                 id         __typename 
      }       __typename 
    }     __typename 
  }   ... on Season {
         seenState(country: ${'$'}country) {
             seenEpisodeCount       releasedEpisodeCount       progress       caughtUp       lastSeenEpisodeNumber       lastSeenSeasonNumber       __typename 
    }     content(country: ${'$'}country, language: ${'$'}language) {
             seasonNumber       __typename 
    }     show {
             __typename       id       objectType       objectId       content(country: ${'$'}country, language: ${'$'}language) {
                 title         __typename 
      }       watchlistEntryV2 {
                 createdAt         __typename 
      }       likelistEntry {
                 createdAt         __typename 
      }       dislikelistEntry {
                 createdAt         __typename 
      } 
    }     __typename 
  } 
}  fragment Scoring on Scoring {
     __typename   imdbScore   imdbVotes   tmdbPopularity   tmdbScore   jwRating   tomatoMeter   certifiedFresh   hideJWRating 
}  fragment WatchNowOffer on Offer {
     __typename   id   standardWebURL   preAffiliatedStandardWebURL   streamUrl   streamUrlExternalPlayer   country   package {
         id     icon     packageId     clearName     shortName     technicalName     iconWide(profile: S160)     hasRectangularIcon(country: ${'$'}country, platform: WEB)     __typename 
  }   retailPrice(language: ${'$'}language)   retailPriceValue   lastChangeRetailPriceValue   currency   presentationType   monetizationType   availableTo   dateCreated   newElementCount   mediaDealId 
}  fragment StandaloneHMSpotlightGoingViral on HomeModule {
     ... on HMSpotlightGoingViral {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   __typename 
}  fragment StandaloneHMSpotlightTrendingToday on HomeModule {
     ... on HMSpotlightTrendingToday {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   __typename 
}  fragment TitleListModuleFields on HomeModule {
     ... on HMLeavingSoonJWTV {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ... on HMSQTV {
         ...ModuleInfo     technicalTags     seenTitle {
             ...ModuleTitleFields       __typename 
    }     suggestedTitle {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ... on HMTop10InYourCountry {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ... on HMWatchedBySimilarUsers {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ... on HMPermanentAudience {
         ...ModuleInfo     category     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ... on HMTopGenre {
         ...ModuleInfo     category     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ... on HMCustomTitle1 {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ... on HMCinemaMostAnticipated {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   __typename 
}  fragment PackageTitlesModuleFields on HomeModule {
     ... on HMTop3PerPackageToday {
         ...ModuleInfo     packagesWithTitles {
             package {
                 id         clearName         shortName         packageId         icon(profile: S100)         technicalName         __typename 
      }       titlesWithTrend {
                 title {
                     ...ModuleTitleFields           __typename 
        }         trend         __typename 
      }       __typename 
    }     __typename 
  }   ... on HMNewPerPackageToday {
         ...ModuleInfo     packagesWithTitles {
             package {
                 id         clearName         shortName         packageId         __typename 
      }       titlesWithTrend {
                 title {
                     ...ModuleTitleFields           __typename 
        }         trend         __typename 
      }       __typename 
    }     __typename 
  }   __typename 
}  fragment RelatedTitlesModule on HomeModule {
     ... on HMBecauseYouLikedTitle {
         ...ModuleInfo     likedTitle {
             ...ModuleTitleFields       __typename 
    }     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   ... on HMSpotlightNewSimilarToLikedTitle {
         ...ModuleInfo     likedTitle {
             id       content(country: ${'$'}country, language: ${'$'}language) {
                 backdrops {
                     backdropUrl           __typename 
        }         __typename 
      }       __typename 
    }     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   __typename 
}  fragment SportsModuleFields on HomeModule {
     ... on HMSportsLiveFootball {
         ...ModuleInfo     events {
             ... on SingleStepSportEvent {
                 ...SportEventFields         __typename 
      }       __typename 
    }     __typename 
  }   ... on HMSportsUpcomingFootball {
         ...ModuleInfo     events {
             ... on SingleStepSportEvent {
                 ...SportEventFields         __typename 
      }       __typename 
    }     __typename 
  }   __typename 
}  fragment SportEventFields on SportEventV2 {
     id   sport   mysportlistEntry {
         createdAt     __typename 
  }   watchNowOffer(country: ${'$'}country, platform: ${'$'}platform) {
         standardWebURL     presentationType     monetizationType     package {
             clearName       icon       iconBlurHash       id       packageId       technicalName       shortName       iconWide       __typename 
    }     __typename 
  }   competition {
         id     objectId     objectType     sport     content(country: ${'$'}country, language: ${'$'}language) {
             fullPath       iconBlurHash       iconUrl       name       __typename 
    }     activeSeason(country: ${'$'}country, language: ${'$'}language) {
             name       seasonID       __typename 
    }     __typename 
  }   content(country: ${'$'}country, language: ${'$'}language) {
         competitionStage {
             name       number       __typename 
    }     endAt     fullPath     name     season {
             name       seasonID       __typename 
    }     startAt     status     __typename 
  }   ... on SingleStepSportEvent {
         ...SingleStepSportEvent     __typename 
  }   ... on MultiStepSportEvent {
         ...MultiStepSportEvent     __typename 
  }   __typename 
}  fragment SingleStepSportEvent on SingleStepSportEvent {
     __typename   id   objectType   objectId   sport   content(country: ${'$'}country, language: ${'$'}language) {
         name     status     startAt     endAt     fullPath     venue {
             venueID       name       __typename 
    }     competitionStage {
             name       number       __typename 
    }     pastEvents @include(if: ${'$'}withPastEvents) {
             id       objectId       objectType       sport       competition {
                 id         objectId         objectType         sport         content(country: ${'$'}country, language: ${'$'}language) {
                     fullPath           name           __typename 
        }         __typename 
      }       competitors {
                 homeTeam {
                     score           competitors {
                         id             objectId             objectType             sport             content(country: ${'$'}country, language: ${'$'}language) {
                             firstName               fullPath               lastName               name               iconUrl               __typename 
            }             __typename 
          }           __typename 
        }         awayTeam {
                     score           competitors {
                         id             objectId             objectType             sport             content(country: ${'$'}country, language: ${'$'}language) {
                             firstName               fullPath               lastName               name               iconUrl               __typename 
            }             __typename 
          }           __typename 
        }         __typename 
      }       content(country: ${'$'}country, language: ${'$'}language) {
                 name         startAt         season {
                     name           seasonID           __typename 
        }         status         __typename 
      }       __typename 
    }     __typename 
  }   mysportlistEntry {
         createdAt     __typename 
  }   competition {
         id     objectId     sport     activeSeason(country: ${'$'}country, language: ${'$'}language) {
             name       seasonID       __typename 
    }     content(country: ${'$'}country, language: ${'$'}language) {
             name       fullPath       iconUrl       __typename 
    }     __typename 
  }   ...SingleStepSportEventParticipants   ...SportEventOffersV2 
}  fragment SingleStepSportEventParticipants on SingleStepSportEvent {
     id   competitors {
         homeTeam {
             score       winner       competitors {
                 id         objectId         content(country: ${'$'}country, language: ${'$'}language) {
                     name           iconUrl(format: PNG)           fullPath           __typename 
        }         __typename 
      }       __typename 
    }     awayTeam {
             score       winner       competitors {
                 id         objectId         content(country: ${'$'}country, language: ${'$'}language) {
                     name           iconUrl(format: PNG)           fullPath           __typename 
        }         __typename 
      }       __typename 
    }     __typename 
  }   __typename 
}  fragment SportEventOffersV2 on SportEventV2 {
     id   offerCount(country: ${'$'}country, platform: ${'$'}platform, filter: {
    bestOnly: false
  })   watchNowOffer(country: ${'$'}country, platform: ${'$'}platform) {
         package {
             id       packageId       technicalName       clearName       shortName       monetizationTypes       iconWide       __typename 
    }     monetizationType     presentationType     audioLanguage     standardWebURL     sportObjectType     __typename 
  }   offers(country: ${'$'}country, platform: ${'$'}platform, filter: {
    bestOnly: false
  }) @include(if: ${'$'}withOffers) {
         ...SportEventOffer     __typename 
  }   __typename 
}  fragment SportEventOffer on SportOffer {
     package {
         id     packageId     technicalName     clearName     shortName     monetizationTypes     __typename 
  }   monetizationType   presentationType   audioLanguage   standardWebURL   sportObjectType   __typename 
}  fragment MultiStepSportEvent on MultiStepSportEvent {
     __typename   id   objectType   objectId   sport   content(country: ${'$'}country, language: ${'$'}language) {
         season {
             name       __typename 
    }     status     __typename 
  }   competition {
         id     objectType     objectId     sport     activeSeason(country: ${'$'}country, language: ${'$'}language) {
             name       seasonID       __typename 
    }     content(country: ${'$'}country, language: ${'$'}language) {
             name       fullPath       __typename 
    }     __typename 
  }   mysportlistEntry {
         createdAt     __typename 
  }   children {
         id     objectId     objectType     content(country: ${'$'}country, language: ${'$'}language) {
             name       startAt       endAt       status       venue {
                 venueID         name         __typename 
      }       competitionStage {
                 name         number         __typename 
      }       __typename 
    }     ...SportEventOffersV2     __typename 
  }   ...MultiStepSportEventParticipants 
}  fragment MultiStepSportEventParticipants on MultiStepSportEvent {
     id   parent {
         id     content(country: ${'$'}country, language: ${'$'}language) {
             name       fullPath       startAt       status       __typename 
    }     __typename 
  }   content(country: ${'$'}country, language: ${'$'}language) {
         competitionStage {
             name       number       __typename 
    }     startAt     __typename 
  }   __typename 
}  fragment EditorialModuleFields on HomeModule {
     ... on HMHighlightArticle {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       appleTVPlusOffers: offers(         country: ${'$'}country         platform: ${'$'}platform         filter: {
        packages: ["atp"]
      }       ) {
                 ...WatchNowOffer         __typename 
      }       __typename 
    }     article {
             ...ModuleArticleFields       __typename 
    }     __typename 
  }   ... on HMTopHighlightArticle {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       appleTVPlusOffers: offers(         country: ${'$'}country         platform: ${'$'}platform         filter: {
        packages: ["atp"]
      }       ) {
                 ...WatchNowOffer         __typename 
      }       __typename 
    }     article {
             ...ModuleArticleFields       __typename 
    }     __typename 
  }   __typename 
}  fragment ModuleArticleFields on Article {
     id   author {
         id     content(country: ${'$'}country, language: ${'$'}language) {
             ...AuthorData       __typename 
    }     __typename 
  }   content {
         id     __typename     title     fullPath     highlightLabel     highlightTitle 
  }   linkedObjects {
         node {
             ... on GenericTitleList {
                 id         followedlistEntry {
                     createdAt           name           __typename 
        }         __typename 
      }       __typename 
    }     __typename 
  }   __typename 
}  fragment AuthorData on AuthorContent {
     bio   clearName   imageUrl   fullPath   publications {
         name     url     __typename 
  }   socialHandles {
         name     url     __typename 
  }   alumniOf   brand   languagesSpoken   occupation   __typename 
}  fragment W2WModuleFields on HomeModule {
     ... on HMTextRecommendation {
         ...ModuleInfo     textRecommendation {
             ...TextRecommendation       __typename 
    }     title {
             ...ModuleTitleFields       __typename 
    }     authorProfile {
             ...ProfileInfoV2       __typename 
    }     __typename 
  }   __typename 
}  fragment TextRecommendation on TextRecommendation {
     __typename   id   headline   body   bodyHTML   originalHeadline   originalBody   originalBodyHTML   watchIf   skipIf   customProfileType   tags {
         technicalName     translatedName     __typename 
  }   watchedAt   watchedOn {
         ...Package     __typename 
  }   likeCount   likedByUser   ownedByUser   profile {
         ...ProfileInfo     __typename 
  }   updatedAt   title @skip(if: ${'$'}excludeTextRecommendationTitle) {
         ...PosterTitle     __typename 
  }   video {
         externalId     name     provider     publishedAt     sourceUrl     streamUrl     __typename 
  } 
}  fragment Package on Package {
     clearName   id   shortName   technicalName   packageId   selected   monetizationTypes   icon   isVisibleFilterBar(country: ${'$'}country, platform: WEB)   addonParent(country: ${'$'}country, platform: WEB) {
         id     __typename 
  }   __typename 
}  fragment ProfileInfo on Profile {
     __typename   id: uuid   displayName   firstName   lastName   location   country   bio   avatarUrl   isComplete   externalUrls {
         type     name     url     __typename 
  }   ownedByUser   profileUrl   profileType   contentPersonId   textRecommendationsCount 
}  fragment PosterTitle on MovieOrShowOrSeason {
     __typename   id   objectId   objectType   content(country: ${'$'}country, language: ${'$'}language) {
         title     posterUrl     fullPath     upcomingReleases {
             releaseDate       releaseCountDown(country: ${'$'}country)       __typename 
    }     scoring {
             ...Scoring       __typename 
    }     __typename 
  }   watchNowOffer(country: ${'$'}country, platform: ${'$'}platform) {
         ...WatchNowOffer     __typename 
  }   availableTo(country: ${'$'}country, platform: ${'$'}platform) {
         availableToDate     availableCountDown(country: ${'$'}country)     __typename 
  }   ... on Season {
         content(country: ${'$'}country, language: ${'$'}language) {
             seasonNumber       __typename 
    }     show {
             __typename       id       objectId       objectType       content(country: ${'$'}country, language: ${'$'}language) {
                 title         fullPath         __typename 
      }       watchNowOffer(country: ${'$'}country, platform: ${'$'}platform) {
                 ...WatchNowOffer         __typename 
      } 
    }     __typename 
  }   ...TitleListData 
}  fragment TitleListData on MovieOrShowOrSeason {
     __typename   id   objectId   objectType   dislikelistEntry {
         createdAt     __typename 
  }   likelistEntry {
         createdAt     __typename 
  }   ... on MovieOrShow {
         watchlistEntryV2 {
             createdAt       __typename 
    }     customlistEntries {
             createdAt       __typename 
    }     __typename 
  }   ... on Show {
         seenState(country: ${'$'}country) {
             progress       __typename 
    }     tvShowTrackingEntry {
             createdAt       __typename 
    }     __typename 
  }   ... on Season {
         seenState(country: ${'$'}country) {
             progress       __typename 
    }     show {
             __typename       id       objectId       objectType       watchlistEntryV2 {
                 createdAt         __typename 
      }       seenState(country: ${'$'}country) {
                 progress         __typename 
      }       tvShowTrackingEntry {
                 createdAt         __typename 
      }       customlistEntries {
                 createdAt         __typename 
      } 
    }     __typename 
  } 
}  fragment ProfileInfoV2 on ProfileV2 {
     __typename   id   content(country: ${'$'}country, language: ${'$'}language) {
         displayName     location     bio     avatarUrl     externalUrls {
             type       name       url       __typename 
    }     ownedByUser     profileUrl     profileType     __typename 
  } 
}  fragment FeatureRotatorContainer on HomeModule {
     ...ModuleInfo   __typename 
}  fragment FeatureRotatorModuleContainer on HMFeatureRotator {
     ...ModuleInfo   featureRotatorModules: modules {
         ...ModuleInfo     ... on HMBecauseYouLikedTitle {
             likedTitle {
                 id         content(country: ${'$'}country, language: ${'$'}language) {
                     backdrops {
                         backdropUrl             __typename 
          }           __typename 
        }         __typename 
      }       titles {
                 ...ModuleTitleFields         __typename 
      }       __typename 
    }     ... on HMTop10InYourCountry {
             titles {
                 ...ModuleTitleFields         __typename 
      }       __typename 
    }     ... on HMTopGenre {
             category       titles {
                 ...ModuleTitleFields         __typename 
      }       __typename 
    }     ... on HMCustomTitle1 {
             titles {
                 ...ModuleTitleFields         __typename 
      }       __typename 
    }     ... on HMSQTV {
             technicalTags       seenTitle {
                 ...ModuleTitleFields         __typename 
      }       suggestedTitle {
                 ...ModuleTitleFields         __typename 
      }       __typename 
    }     ... on HMTVOD {
             titles {
                 ...ModuleTitleFields         __typename 
      }       __typename 
    }     ... on HMPrimeSports {
             events {
                 ... on SingleStepSportEvent {
                     ...SportEventFields           content(country: ${'$'}country, language: ${'$'}language) {
                         backdrops {
                             backdropUrl               __typename 
            }             __typename 
          }           __typename 
        }         ... on MultiStepSportEvent {
                     ...SportEventFields           content(country: ${'$'}country, language: ${'$'}language) {
                         backdrops {
                             backdropUrl               __typename 
            }             __typename 
          }           __typename 
        }         __typename 
      }       __typename 
    }     ... on HMMostPopularTodayJWTV {
             titles {
                 ...ModuleTitleFieldsBase         watchNowOffer(           country: ${'$'}country           platform: ${'$'}platform           filter: {
          packages: ${'$'}packages, withFallback: true, monetizationTypes: [FREE, ADS, RENT, FLATRATE]
        }         ) {
                     ...WatchNowOffer           __typename 
        }         __typename 
      }       __typename 
    }     __typename 
  }   __typename 
}  fragment TVODModuleContainer on HMTVOD {
     ...ModuleInfo   titles {
         ...ModuleTitleFields     __typename 
  }   __typename 
}  fragment AVODModuleContainer on HMAVOD {
     ...ModuleInfo   titles {
         ...ModuleTitleFieldsBase     watchNowOffer(       country: ${'$'}country       platform: ${'$'}platform       filter: {
      packages: ${'$'}packages, withFallback: true, monetizationTypes: [FREE, ADS]
    }     ) {
             ...WatchNowOffer       __typename 
    }     __typename 
  }   __typename 
}  fragment Distributor on HomeModule {
     ... on HMDistributor {
         ...ModuleInfo     titles {
             ...ModuleTitleFields       __typename 
    }     __typename 
  }   __typename 
}  fragment ExclusivelyFreeOnJWTV on HMExclusivelyFreeOnJWTV {
     ...ModuleInfo   titles {
         ...ModuleTitleFields     __typename 
  }   __typename 
}  fragment NewOnJWTV on HMNewOnJWTV {
     ...ModuleInfo   titles {
         ...ModuleTitleFields     __typename 
  }   __typename 
}  fragment JWTVWithHighIMDBRating on HMJWTVWithHighIMDBRating {
     ...ModuleInfo   titles {
         ...ModuleTitleFields     __typename 
  }   __typename 
}  fragment Top5GenreJWTV on HMTop5GenreJWTV {
     ...ModuleInfo   titles {
         ...ModuleTitleFields     __typename 
  }   __typename 
}  fragment HiddenGemJWTV on HMHiddenGemJWTV {
     ...ModuleInfo   titles {
         ...ModuleTitleFields     __typename 
  }   __typename 
}  fragment JWTVHighestRatingIMDB on HMJWTVHighestRatingIMDB {
     ...ModuleInfo   titles {
         ...ModuleTitleFields     __typename 
  }   __typename 
}  fragment SpotLightContinueWatching on HMContinueWatching {
     ...ModuleInfo   ...ContinueWatchingModule   __typename 
}  fragment ContinueWatchingModule on HMContinueWatching {
     titles {
         availableFrom     availableTo     expiry     playbackProgress {
             position       runtime       __typename 
    }     node {
             __typename       ...ContinueWatchingTitle 
    }     __typename 
  }   __typename 
}  fragment ContinueWatchingTitle on MovieOrShowOrSeasonOrEpisode {
     __typename   id   objectId   objectType   offerCount(country: ${'$'}country, platform: ${'$'}platform)   watchNowOffer(country: ${'$'}country, platform: ${'$'}platform, filter: ${'$'}watchNowFilter) {
         ...WatchNowOffer     __typename 
  }   ... on MovieOrShowOrSeason {
         content(country: ${'$'}country, language: ${'$'}language) {
             title       shortDescription       originalReleaseYear       runtime       fullPath       backdrops {
                 backdropUrl         __typename 
      }       posterUrl       __typename 
    }     __typename 
  }   ... on Season {
         content(country: ${'$'}country, language: ${'$'}language) {
             seasonNumber       __typename 
    }     show {
             __typename       id       objectType       objectId       content(country: ${'$'}country, language: ${'$'}language) {
                 title         __typename 
      }       watchlistEntryV2 {
                 createdAt         __typename 
      }       likelistEntry {
                 createdAt         __typename 
      }       dislikelistEntry {
                 createdAt         __typename 
      } 
    }     __typename 
  }   ... on Episode {
         content(country: ${'$'}country, language: ${'$'}language) {
             title       episodeNumber       seasonNumber       __typename 
    }     season {
             __typename       id       objectId       objectType       content(country: ${'$'}country, language: ${'$'}language) {
                 title         fullPath         backdrops {
                     backdropUrl           __typename 
        }         seasonNumber         __typename 
      } 
    }     show {
             __typename       id       objectType       objectId       content(country: ${'$'}country, language: ${'$'}language) {
                 title         __typename 
      } 
    }     __typename 
  } 
}  fragment SpotLightContinueWatchingJWTV on HMContinueWatchingJWTV {
     ...ModuleInfo   titles {
         ...UserLibraryItemFields     __typename 
  }   __typename 
}  fragment UserLibraryItemFields on UserLibraryItem {
     title   slug   type   ownership   availableFrom   availableTo   expiry   playbackProgress {
         __typename     lastPlayedAt     position     runtime     completed 
  }   node {
         __typename     ...ModuleTitleFields 
  }   __typename 
}
""".trimIndent()
}
