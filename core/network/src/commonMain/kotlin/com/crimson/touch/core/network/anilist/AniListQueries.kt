package com.crimson.touch.core.network.anilist

object AniListQueries {
    const val MEDIA_FIELDS = """
        id
        idMal
        type
        title {
          userPreferred
          english
          romaji
          native
        }
        synonyms
        coverImage {
          extraLarge
          large
          medium
          color
        }
        bannerImage
        format
        status
        description(asHtml: false)
        averageScore
        meanScore
        popularity
        favourites
        trending
        episodes
        chapters
        volumes
        genres
        tags {
          id
          name
          rank
          isMediaSpoiler
          isGeneralSpoiler
          isAdult
        }
        studios(isMain: true) {
          nodes {
            name
          }
        }
        season
        seasonYear
        source
        nextAiringEpisode {
          airingAt
          timeUntilAiring
          episode
        }
        isFavourite
        isAdult
    """

    const val TRENDING_MEDIA_QUERY = """
        query (${'$'}type: MediaType, ${'$'}page: Int, ${'$'}perPage: Int) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            media(type: ${'$'}type, sort: TRENDING_DESC) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val POPULAR_MEDIA_QUERY = """
        query (${'$'}type: MediaType, ${'$'}page: Int, ${'$'}perPage: Int) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            media(type: ${'$'}type, sort: POPULARITY_DESC) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val TOP_RATED_MEDIA_QUERY = """
        query (${'$'}type: MediaType, ${'$'}page: Int, ${'$'}perPage: Int) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            media(type: ${'$'}type, sort: SCORE_DESC) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val MOST_FAVOURITE_MEDIA_QUERY = """
        query (${'$'}type: MediaType, ${'$'}page: Int, ${'$'}perPage: Int) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            media(type: ${'$'}type, sort: FAVOURITES_DESC) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val HOME_TRENDING_SEASON_QUERY = """
        query (${ '$' }season: MediaSeason!, ${ '$' }seasonYear: Int!, ${ '$' }page: Int, ${ '$' }perPage: Int) {
          Page(page: ${ '$' }page, perPage: ${ '$' }perPage) {
            media(type: ANIME, season: ${ '$' }season, seasonYear: ${ '$' }seasonYear, sort: TRENDING_DESC, isAdult: false) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val HOME_TRENDING_QUERY = """
        query (${ '$' }page: Int, ${ '$' }perPage: Int) {
          Page(page: ${ '$' }page, perPage: ${ '$' }perPage) {
            media(type: ANIME, sort: TRENDING_DESC, isAdult: false) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val HOME_POPULAR_MANGA_QUERY = """
        query (${ '$' }page: Int, ${ '$' }perPage: Int) {
          Page(page: ${ '$' }page, perPage: ${ '$' }perPage) {
            media(type: MANGA, sort: POPULARITY_DESC, isAdult: false) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val SEARCH_MEDIA_QUERY = """
        query (${'$'}search: String, ${'$'}type: MediaType, ${'$'}genre: String, ${'$'}status: MediaStatus, ${'$'}format: MediaFormat, ${'$'}sort: [MediaSort], ${'$'}page: Int, ${'$'}perPage: Int, ${'$'}isAdult: Boolean) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
          media(search: ${'$'}search, type: ${'$'}type, genre: ${'$'}genre, status: ${'$'}status, format: ${'$'}format, sort: ${'$'}sort, isAdult: ${'$'}isAdult) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val BROWSE_MEDIA_QUERY = """
        query (${'$'}type: MediaType!, ${'$'}page: Int!, ${'$'}perPage: Int!, ${'$'}search: String, ${'$'}genreIn: [String], ${'$'}tagIn: [String], ${'$'}year: Int, ${'$'}season: MediaSeason, ${'$'}format: MediaFormat, ${'$'}status: MediaStatus, ${'$'}sort: [MediaSort], ${'$'}isAdult: Boolean) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo { hasNextPage lastPage }
            media(type: ${'$'}type, search: ${'$'}search, genre_in: ${'$'}genreIn, tag_in: ${'$'}tagIn, minimumTagRank: 0, season: ${'$'}season, seasonYear: ${'$'}year, format: ${'$'}format, status: ${'$'}status, sort: ${'$'}sort, isAdult: ${'$'}isAdult) {
              $MEDIA_FIELDS
            }
          }
        }
    """

    const val AIRING_SCHEDULES_QUERY = """
        query (${'$'}page: Int, ${'$'}perPage: Int, ${'$'}startAt: Int, ${'$'}endAt: Int) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo { hasNextPage }
            airingSchedules(
              airingAt_greater: ${'$'}startAt
              airingAt_lesser: ${'$'}endAt
              notYetAired: true
              sort: TIME
            ) {
              airingAt
              episode
              media {
                id
                idMal
                type
                title { userPreferred english romaji native }
                coverImage { extraLarge large medium color }
                format
                isAdult
              }
            }
          }
        }
    """

    const val GENRE_COLLECTION_QUERY = "query { GenreCollection }"
    const val MEDIA_TAG_COLLECTION_QUERY = "query { MediaTagCollection { name category isAdult } }"

    const val MEDIA_DETAILS_QUERY = """
        query (${'$'}id: Int) {
          Media(id: ${'$'}id) {
            $MEDIA_FIELDS
            relations {
              edges {
                relationType
                node {
                  id
                  format
                  status
                }
              }
            }
          }
        }
    """

    const val VIEWER_ID_QUERY = """
        query {
          Viewer {
            id
          }
        }
    """

    const val AUTHENTICATED_VIEWER_QUERY = """
        query {
          Viewer {
            id
            name
            about(asHtml: true)
            avatar {
              large
              medium
            }
            bannerImage
            unreadNotificationCount
            options {
              displayAdultContent
            }
          }
        }
    """

    const val USER_SEARCH_QUERY = """
        query (${'$'}search: String!, ${'$'}page: Int!, ${'$'}perPage: Int!) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo { hasNextPage }
            users(search: ${'$'}search, sort: SEARCH_MATCH) {
              id
              name
              avatar { large }
              isFollowing
              isFollower
              isFollowRequested
            }
          }
        }
    """

    const val USER_FOLLOWING_QUERY = """
        query (${'$'}userId: Int!, ${'$'}page: Int!, ${'$'}perPage: Int!) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo { total hasNextPage }
            users: following(userId: ${'$'}userId) {
              id
              name
              avatar { large }
              isFollowing
              isFollower
              isFollowRequested
            }
          }
        }
    """

    const val USER_FOLLOWERS_QUERY = """
        query (${'$'}userId: Int!, ${'$'}page: Int!, ${'$'}perPage: Int!) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo { total hasNextPage }
            users: followers(userId: ${'$'}userId) {
              id
              name
              avatar { large }
              isFollowing
              isFollower
              isFollowRequested
            }
          }
        }
    """

    const val TOGGLE_FOLLOW_USER_MUTATION = """
        mutation (${'$'}userId: Int!) {
          ToggleFollow(userId: ${'$'}userId) {
            id
            name
            avatar { large }
            isFollowing
            isFollower
            isFollowRequested
          }
        }
    """

    const val CANCEL_FOLLOW_REQUEST_MUTATION = """
        mutation (${'$'}userId: Int!) {
          CancelFollowRequest(userId: ${'$'}userId) {
            id
            name
            avatar { large }
            isFollowing
            isFollower
            isFollowRequested
          }
        }
    """

    const val AUTHENTICATED_LIST_OPTIONS_QUERY = """
        query {
          Viewer {
            mediaListOptions {
              animeList { customLists advancedScoring advancedScoringEnabled }
              mangaList { customLists advancedScoring advancedScoringEnabled }
            }
          }
        }
    """

    const val UPDATE_DISPLAY_ADULT_CONTENT_MUTATION = """
        mutation (${'$'}displayAdultContent: Boolean!) {
          UpdateUser(displayAdultContent: ${'$'}displayAdultContent) {
            options { displayAdultContent }
          }
        }
    """

    const val AUTHENTICATED_ANIME_LIBRARY_QUERY = """
        query (${'$'}userId: Int!, ${'$'}chunk: Int!, ${'$'}perChunk: Int!) {
          MediaListCollection(
            userId: ${'$'}userId
            type: ANIME
            sort: UPDATED_TIME
            chunk: ${'$'}chunk
            perChunk: ${'$'}perChunk
          ) {
            hasNextChunk
            lists {
              entries {
                status
                progress
                score(format: POINT_100)
                customLists(asArray: true)
                updatedAt
                media {
                  $MEDIA_FIELDS
                  relations {
                    edges {
                      relationType
                      node {
                        id
                        format
                        status
                      }
                    }
                  }
                }
              }
            }
          }
        }
    """

    const val AUTHENTICATED_MANGA_LIBRARY_QUERY = """
        query (${'$'}userId: Int!, ${'$'}chunk: Int!, ${'$'}perChunk: Int!) {
          MediaListCollection(userId: ${'$'}userId, type: MANGA, sort: UPDATED_TIME, chunk: ${'$'}chunk, perChunk: ${'$'}perChunk) {
            hasNextChunk
            lists { entries { status progress score(format: POINT_100) customLists(asArray: true) updatedAt media { $MEDIA_FIELDS } } }
          }
        }
    """

    const val PUBLIC_USER_ANIME_LIBRARY_QUERY = """
        query (${'$'}userId: Int!, ${'$'}chunk: Int!, ${'$'}perChunk: Int!) {
          MediaListCollection(userId: ${'$'}userId, type: ANIME, sort: UPDATED_TIME, chunk: ${'$'}chunk, perChunk: ${'$'}perChunk) {
            hasNextChunk
            lists { entries {
              status progress score(format: POINT_100) updatedAt
              media {
                id idMal type
                title { userPreferred english romaji native }
                coverImage { extraLarge large medium color }
                format status averageScore meanScore popularity favourites trending
                episodes chapters volumes genres isFavourite isAdult
              }
            } }
          }
        }
    """

    const val PUBLIC_USER_MANGA_LIBRARY_QUERY = """
        query (${'$'}userId: Int!, ${'$'}chunk: Int!, ${'$'}perChunk: Int!) {
          MediaListCollection(userId: ${'$'}userId, type: MANGA, sort: UPDATED_TIME, chunk: ${'$'}chunk, perChunk: ${'$'}perChunk) {
            hasNextChunk
            lists { entries {
              status progress score(format: POINT_100) updatedAt
              media {
                id idMal type
                title { userPreferred english romaji native }
                coverImage { extraLarge large medium color }
                format status averageScore meanScore popularity favourites trending
                episodes chapters volumes genres isFavourite isAdult
              }
            } }
          }
        }
    """

    const val SAVE_MEDIA_PROGRESS_MUTATION = """
        mutation (${'$'}mediaId: Int!, ${'$'}progress: Int!) {
          SaveMediaListEntry(mediaId: ${'$'}mediaId, progress: ${'$'}progress) {
            id
            progress
            status
          }
        }
    """

    const val SAVE_MEDIA_LIST_ENTRY_MUTATION = """
        mutation (${'$'}mediaId: Int!, ${'$'}status: MediaListStatus, ${'$'}progress: Int) {
          SaveMediaListEntry(mediaId: ${'$'}mediaId, status: ${'$'}status, progress: ${'$'}progress) {
            id
            progress
            status
          }
        }
    """

    const val TOGGLE_ANIME_FAVOURITE_MUTATION = """
        mutation (${'$'}mediaId: Int!) {
          ToggleFavourite(animeId: ${'$'}mediaId) {
            __typename
          }
        }
    """

    const val TOGGLE_MANGA_FAVOURITE_MUTATION = """
        mutation (${'$'}mediaId: Int!) {
          ToggleFavourite(mangaId: ${'$'}mediaId) {
            __typename
          }
        }
    """

    const val GET_MEDIA_LIST_ENTRY_QUERY = """
        query (${'$'}mediaId: Int!, ${'$'}userId: Int!) {
          MediaList(mediaId: ${'$'}mediaId, userId: ${'$'}userId) {
            id
            mediaId
            status
            score(format: POINT_100)
            progress
            progressVolumes
            repeat
            private
            notes
            hiddenFromStatusLists
            priority
            customLists(asArray: true)
            advancedScores
            startedAt {
              year
              month
              day
            }
            completedAt {
              year
              month
              day
            }
          }
        }
    """

    const val SAVE_MEDIA_LIST_ENTRY_FULL_MUTATION = """
        mutation (
          ${'$'}id: Int
          ${'$'}mediaId: Int!
          ${'$'}status: MediaListStatus
          ${'$'}scoreRaw: Int
          ${'$'}progress: Int
          ${'$'}progressVolumes: Int
          ${'$'}repeat: Int
          ${'$'}private: Boolean
          ${'$'}notes: String
          ${'$'}hiddenFromStatusLists: Boolean
          ${'$'}priority: Int
          ${'$'}customLists: [String]
          ${'$'}advancedScores: [Float]
          ${'$'}startedAt: FuzzyDateInput
          ${'$'}completedAt: FuzzyDateInput
        ) {
          SaveMediaListEntry(
            id: ${'$'}id
            mediaId: ${'$'}mediaId
            status: ${'$'}status
            scoreRaw: ${'$'}scoreRaw
            progress: ${'$'}progress
            progressVolumes: ${'$'}progressVolumes
            repeat: ${'$'}repeat
            private: ${'$'}private
            notes: ${'$'}notes
            hiddenFromStatusLists: ${'$'}hiddenFromStatusLists
            priority: ${'$'}priority
            customLists: ${'$'}customLists
            advancedScores: ${'$'}advancedScores
            startedAt: ${'$'}startedAt
            completedAt: ${'$'}completedAt
          ) {
            id
            mediaId
            status
            score(format: POINT_100)
            progress
            progressVolumes
            repeat
            private
            notes
            hiddenFromStatusLists
            priority
            customLists(asArray: true)
            advancedScores
            startedAt {
              year
              month
              day
            }
            completedAt {
              year
              month
              day
            }
          }
        }
    """

    const val DELETE_MEDIA_LIST_ENTRY_MUTATION = """
        mutation (${'$'}id: Int!) {
          DeleteMediaListEntry(id: ${'$'}id) {
            deleted
          }
        }
    """

    const val USER_PROFILE_QUERY = """
        query (${'$'}name: String) {
          User(name: ${'$'}name) {
            id
            name
            about(asHtml: true)
            avatar {
              large
            }
            bannerImage
            unreadNotificationCount
          }
        }
    """

    const val USER_PROFILE_DETAILS_QUERY = """
        query (${'$'}userId: Int!, ${'$'}page: Int!, ${'$'}perPage: Int!) {
          User(id: ${'$'}userId) {
            id
            name
            about(asHtml: true)
            avatar { large }
            bannerImage
            unreadNotificationCount
            statistics {
              anime {
                count episodesWatched minutesWatched meanScore
                formats { format count }
                statuses { status count }
                scores { score count }
                genres(limit: 10) { genre count meanScore minutesWatched chaptersRead }
              }
              manga {
                count chaptersRead volumesRead meanScore
                formats { format count }
                statuses { status count }
                scores { score count }
                genres(limit: 10) { genre count meanScore minutesWatched chaptersRead }
              }
            }
            stats {
              activityHistory { date amount level }
            }
            favourites {
              anime(page: ${'$'}page, perPage: ${'$'}perPage) {
                nodes { $MEDIA_FIELDS }
                pageInfo { hasNextPage }
              }
              manga(page: ${'$'}page, perPage: ${'$'}perPage) {
                nodes { $MEDIA_FIELDS }
                pageInfo { hasNextPage }
              }
            }
          }
        }
    """

    const val AUTHENTICATED_FAVOURITES_QUERY = """
        query (${'$'}page: Int!, ${'$'}perPage: Int!) {
          Viewer {
            favourites {
              anime(page: ${'$'}page, perPage: ${'$'}perPage) {
                nodes { $MEDIA_FIELDS }
                pageInfo { hasNextPage }
              }
              manga(page: ${'$'}page, perPage: ${'$'}perPage) {
                nodes { $MEDIA_FIELDS }
                pageInfo { hasNextPage }
              }
            }
          }
        }
    """

    const val USER_ACTIVITY_QUERY = """
        query (${'$'}userId: Int, ${'$'}page: Int, ${'$'}perPage: Int) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo { hasNextPage }
            activities(userId: ${'$'}userId, sort: ID_DESC) {
              ... on ListActivity {
                id
                type
                status
                progress
                createdAt
                likeCount
                replyCount
                isLiked
                user {
                  id
                  name
                  avatar {
                    large
                  }
                }
                media {
                  id
                  type
                  isAdult
                  title {
                    userPreferred
                  }
                  coverImage {
                    large
                  }
                }
              }
              ... on TextActivity {
                id
                type
                text
                createdAt
                likeCount
                replyCount
                isLiked
                user {
                  id
                  name
                  avatar {
                    large
                  }
                }
              }
              ... on MessageActivity {
                id
                type
                message
                createdAt
                likeCount
                replyCount
                isLiked
                messenger {
                  id
                  name
                  avatar { large }
                }
              }
            }
          }
        }
    """

    const val NOTIFICATIONS_QUERY = """
        query (${'$'}page: Int!, ${'$'}perPage: Int!, ${'$'}typeIn: [NotificationType!], ${'$'}resetNotificationCount: Boolean!) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo { hasNextPage }
            notifications(type_in: ${'$'}typeIn, resetNotificationCount: ${'$'}resetNotificationCount) {
              __typename
              ... on FollowingNotification {
                id type context createdAt
                userId
                user { name avatar { large } }
              }
              ... on ActivityMessageNotification {
                id type context createdAt
                userId
                activityId
                user { name avatar { large } }
              }
              ... on ActivityMentionNotification {
                id type context createdAt
                userId
                activityId
                user { name avatar { large } }
              }
              ... on ActivityReplyNotification {
                id type context createdAt
                userId
                activityId
                user { name avatar { large } }
              }
              ... on ActivityReplySubscribedNotification {
                id type context createdAt
                userId
                activityId
                user { name avatar { large } }
              }
              ... on ActivityLikeNotification {
                id type context createdAt
                userId
                activityId
                user { name avatar { large } }
              }
              ... on ActivityReplyLikeNotification {
                id type context createdAt
                userId
                activityId
                user { name avatar { large } }
              }
              ... on AiringNotification {
                id type contexts createdAt
                animeId
                episode
                media {
                  id type isAdult
                  title { userPreferred }
                  coverImage { large }
                }
              }
              ... on RelatedMediaAdditionNotification {
                id type context createdAt
                media {
                  id type isAdult
                  title { userPreferred }
                  coverImage { large }
                }
              }
              ... on MediaDataChangeNotification {
                id type context createdAt
                mediaId
                reason
                media {
                  id type isAdult
                  title { userPreferred }
                  coverImage { large }
                }
              }
              ... on MediaMergeNotification {
                id type context createdAt
                mediaId
                reason
                media {
                  id type isAdult
                  title { userPreferred }
                  coverImage { large }
                }
              }
              ... on MediaDeletionNotification {
                id type context createdAt
                reason
                deletedMediaTitle
              }
            }
          }
        }
    """

    const val OFFICIAL_NEWS_QUERY = """
        query (${'$'}page: Int!, ${'$'}perPage: Int!) {
          Page(page: ${'$'}page, perPage: ${'$'}perPage) {
            pageInfo { hasNextPage }
            threads(categoryId: 13, sort: ID_DESC) {
              id
              title
              body(asHtml: false)
              createdAt
              updatedAt
              replyCount
              isSticky
              siteUrl
              user { name }
            }
          }
        }
    """

    const val ACTIVITY_ENGAGEMENT_QUERY = """
        query (${'$'}activityId: Int!) {
          Activity(id: ${'$'}activityId) {
            ... on ListActivity {
              likeCount
              replyCount
              isLiked
              likes { id name avatar { large } }
              replies { id text createdAt user { id name avatar { large } } }
            }
            ... on TextActivity {
              likeCount
              replyCount
              isLiked
              likes { id name avatar { large } }
              replies { id text createdAt user { id name avatar { large } } }
            }
            ... on MessageActivity {
              likeCount
              replyCount
              isLiked
              likes { id name avatar { large } }
              replies { id text createdAt user { id name avatar { large } } }
            }
          }
        }
    """

    const val TOGGLE_ACTIVITY_LIKE_MUTATION = """
        mutation (${'$'}id: Int!) {
          ToggleLike(id: ${'$'}id, type: ACTIVITY) { id }
        }
    """

    const val SAVE_ACTIVITY_REPLY_MUTATION = """
        mutation (${'$'}activityId: Int!, ${'$'}text: String!) {
          SaveActivityReply(activityId: ${'$'}activityId, text: ${'$'}text) {
            id
            text
            createdAt
            user { id name avatar { large } }
          }
        }
    """

    const val DELETE_ACTIVITY_MUTATION = """
        mutation (${'$'}id: Int!) {
          DeleteActivity(id: ${'$'}id) { deleted }
        }
    """
}
