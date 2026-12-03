package com.araafgamer17.yt.data.newpipe

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

class NewPipeRepository {

    private val initialized = AtomicBoolean(false)

    fun ensureInitialized(countryCode: String = "US") {
        if (initialized.compareAndSet(false, true)) {
            NewPipe.init(
                OkHttpDownloader(),
                Localization.DEFAULT,
                ContentCountry(countryCode)
            )
        } else {
            NewPipe.setPreferredContentCountry(ContentCountry(countryCode))
        }
    }

    suspend fun fetchSubscriptionLatestChannels(
        channelUrls: List<String>,
        maxChannels: Int = 6
    ): List<ChannelDetail> = withContext(Dispatchers.IO) {
        val targets = channelUrls.filter { it.isNotBlank() }.distinct().take(maxChannels)
        if (targets.isEmpty()) return@withContext emptyList()
        ensureInitialized()
        coroutineScope {
            targets.map { url ->
                async {
                    withTimeoutOrNull(4500L) {
                        runCatching { fetchChannelDetail(url) }.getOrNull()
                    }
                }
            }.awaitAll().filterNotNull()
        }
    }

    fun interleaveLatestChannelVideos(
        channels: List<ChannelDetail>,
        perChannelLimit: Int = 3
    ): List<VideoSummary> {
        if (channels.isEmpty()) return emptyList()
        val buckets = channels.map { ch ->
            ch.videos.filter { isNonLivePlayable(it) }.take(perChannelLimit)
        }.filter { it.isNotEmpty() }
        if (buckets.isEmpty()) return emptyList()
        val result = mutableListOf<VideoSummary>()
        val maxLen = buckets.maxOf { it.size }
        for (i in 0 until maxLen) {
            for (bucket in buckets) {
                if (i < bucket.size) {
                    result.add(bucket[i])
                }
            }
        }
        return result.distinctBy { it.url }
    }

    suspend fun fetchTrendingFeed(
        countryCode: String = "US",
        subscriptionLatest: List<VideoSummary> = emptyList(),
        searchedQueries: List<String> = emptyList(),
        likedTitlesAndTags: List<String> = emptyList(),
        likedTags: Set<String> = emptySet(),
        likedChannelUrls: Set<String> = emptySet(),
        likedChannelNames: Set<String> = emptySet(),
        seedVideoUrls: List<String> = emptyList(),
        likedVideoUrls: Set<String> = emptySet()
    ): List<VideoSummary> =
        withContext(Dispatchers.IO) {
            ensureInitialized(countryCode)
            val service = ServiceList.YouTube
            val kioskExtractor = service.kioskList.getDefaultKioskExtractor(null)
            kioskExtractor.fetchPage()
            val kioskInfo = KioskInfo.getInfo(kioskExtractor)
            val nonLiveTrending = kioskInfo.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .map { it.toVideoSummary() }
                .filter { isNonLivePlayable(it) }

            val cleanSubs = subscriptionLatest.filter { isNonLivePlayable(it) }
            val cleanSearches = (likedTitlesAndTags + searchedQueries)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()

            val ytAlgoDeferred = if (seedVideoUrls.isNotEmpty()) {
                async {
                    fetchYoutubeAlgorithmRecommendations(
                        seedVideoUrls = seedVideoUrls,
                        likedSeedUrls = likedVideoUrls,
                        countryCode = countryCode,
                        shortsOnly = false
                    )
                }
            } else {
                null
            }

            val searchMatched = if (cleanSearches.isNotEmpty()) {
                fetchSearchMatchedSongsAndVideos(
                    searchedQueries = searchedQueries,
                    interestQueries = likedTitlesAndTags.take(3),
                    countryCode = countryCode,
                    likedTags = likedTags
                )
            } else {
                emptyList()
            }
            val ytAlgoVideos = ytAlgoDeferred?.await().orEmpty()

            if (cleanSubs.isEmpty() && searchMatched.isEmpty() && ytAlgoVideos.isEmpty()) {
                return@withContext nonLiveTrending
            }

            val scoredTrending = if (cleanSearches.isNotEmpty()) {
                rankVideosByQueryTitleAndTags(nonLiveTrending, cleanSearches, likedTags)
            } else {
                nonLiveTrending
            }

            val lowerLikedChannels = likedChannelNames.map { it.lowercase() }.toSet()
            val combined = (ytAlgoVideos.take(18) + searchMatched.take(12) + cleanSubs.take(10) + scoredTrending)
                .filter { isNonLivePlayable(it) }
                .distinctBy { it.url }

            val ytAlgoRanks = ytAlgoVideos.mapIndexed { idx, v -> v.url to (110 - idx * 3).coerceAtLeast(25) }.toMap()

            if (likedTitlesAndTags.isEmpty() && likedTags.isEmpty() && likedChannelUrls.isEmpty() && ytAlgoRanks.isEmpty()) {
                combined
            } else {
                rankVideosWithPreferenceSignals(
                    videos = combined,
                    preferredQueries = cleanSearches,
                    likedTags = likedTags,
                    likedChannelUrls = likedChannelUrls,
                    likedChannelNames = lowerLikedChannels,
                    youtubeRecommendationScores = ytAlgoRanks
                )
            }
        }

    suspend fun fetchPersonalizedFeed(
        countryCode: String = "US",
        preferredChannelUrls: Set<String>,
        preferredChannelNames: Set<String>,
        searchedQueries: List<String> = emptyList(),
        likedTitlesAndTags: List<String> = emptyList(),
        likedTags: Set<String> = emptySet(),
        likedChannelUrls: Set<String> = emptySet(),
        likedChannelNames: Set<String> = emptySet(),
        interestQueries: List<String>,
        interestKeywords: Set<String>,
        alreadyWatchedUrls: Set<String>,
        subscriptionLatest: List<VideoSummary> = emptyList(),
        seedVideoUrls: List<String> = emptyList(),
        likedVideoUrls: Set<String> = emptySet()
    ): List<VideoSummary> = withContext(Dispatchers.IO) {
        ensureInitialized(countryCode)
        val trendingDeferred = async {
            runCatching { fetchTrendingFeed(countryCode) }
                .getOrDefault(emptyList())
                .filter { isNonLivePlayable(it) }
        }
        val ytAlgoDeferred = if (seedVideoUrls.isNotEmpty()) {
            async {
                fetchYoutubeAlgorithmRecommendations(
                    seedVideoUrls = seedVideoUrls,
                    likedSeedUrls = likedVideoUrls,
                    countryCode = countryCode,
                    shortsOnly = false
                )
            }
        } else {
            null
        }

        val cleanSearches = searchedQueries.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val cleanLikedQueries = likedTitlesAndTags.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val searchAndInterestPool = fetchSearchMatchedSongsAndVideos(
            searchedQueries = (cleanLikedQueries.take(2) + cleanSearches).distinct(),
            interestQueries = interestQueries,
            countryCode = countryCode,
            likedTags = likedTags
        )

        val ytAlgoVideos = ytAlgoDeferred?.await().orEmpty()
        val nonLiveTrending = trendingDeferred.await()
        val cleanSubs = subscriptionLatest.filter { isNonLivePlayable(it) }
        val lowerChannelNames = preferredChannelNames.map { it.lowercase() }.toSet()
        val lowerLikedChannelNames = likedChannelNames.map { it.lowercase() }.toSet()

        // Combine YouTube's own related/Mix recommendations, subscription uploads, and search matches
        val basePool = if (ytAlgoVideos.size + searchAndInterestPool.size + cleanSubs.size >= 12) {
            ytAlgoVideos + cleanSubs + searchAndInterestPool + nonLiveTrending.take(8)
        } else {
            ytAlgoVideos + cleanSubs + searchAndInterestPool + nonLiveTrending
        }
        val combined = basePool
            .filter { isNonLivePlayable(it) }
            .distinctBy { it.url }

        if (cleanSubs.isEmpty() && searchAndInterestPool.isEmpty() && ytAlgoVideos.isEmpty()) {
            return@withContext nonLiveTrending
        }

        val subUrlSet = cleanSubs.map { it.url }.toSet()
        val ytAlgoScores = ytAlgoVideos.mapIndexed { idx, v -> v.url to (120 - idx * 3).coerceAtLeast(30) }.toMap()
        val searchPoolScores = searchAndInterestPool.mapIndexed { idx, v -> v.url to (80 - idx).coerceAtLeast(15) }.toMap()
        val allAffinityQueries = (cleanLikedQueries + cleanSearches).distinct().take(6)

        combined.sortedByDescending { video ->
            var score = 0
            score += ytAlgoScores[video.url] ?: 0
            if (subUrlSet.contains(video.url)) {
                score += 80
            }
            score += searchPoolScores[video.url] ?: 0
            if (allAffinityQueries.isNotEmpty()) {
                val (tagMatchScore, _) = scoreAcrossQueries(
                    queries = allAffinityQueries,
                    title = video.title,
                    channelName = video.channelName,
                    tags = video.matchedTags
                )
                score += tagMatchScore
            }
            if (likedTags.isNotEmpty()) {
                score += scoreLikedTagsOverlap(video, likedTags)
            }
            if (likedChannelUrls.contains(video.channelUrl) ||
                lowerLikedChannelNames.contains(video.channelName.lowercase())
            ) {
                score += 75
            }
            if (preferredChannelUrls.contains(video.channelUrl) ||
                lowerChannelNames.contains(video.channelName.lowercase())
            ) {
                score += 50
            }
            val titleLower = video.title.lowercase()
            interestKeywords.forEach { kw ->
                if (kw.length >= 3 && titleLower.contains(kw)) {
                    score += 18
                }
            }
            if (!alreadyWatchedUrls.contains(video.url)) {
                score += 14
            }
            score
        }
    }

    private val discoveryShortTopics = listOf(
        "viral #shorts",
        "trending #shorts",
        "music #shorts",
        "funny #shorts",
        "gaming #shorts",
        "tech #shorts",
        "satisfying #shorts",
        "sports #shorts",
        "cinema #shorts",
        "science #shorts",
        "cars #shorts",
        "cooking #shorts",
        "nature #shorts",
        "art #shorts"
    )

    suspend fun fetchShortsFeed(
        countryCode: String = "US",
        likedTitlesAndTags: List<String> = emptyList(),
        likedTags: Set<String> = emptySet(),
        likedChannelUrls: Set<String> = emptySet(),
        likedChannelNames: Set<String> = emptySet(),
        searchedQueries: List<String> = emptyList(),
        subscribedChannelUrls: List<String> = emptyList(),
        alreadyWatchedUrls: Set<String> = emptySet(),
        seedShortUrls: List<String> = emptyList(),
        likedVideoUrls: Set<String> = emptySet(),
        seenShortIds: Set<String> = emptySet(),
        excludeShortIds: Set<String> = emptySet(),
        shuffleSeed: Long = System.currentTimeMillis(),
        pageBatchIndex: Int = 0,
        focusTagOrQuery: String? = null
    ): List<VideoSummary> = withContext(Dispatchers.IO) {
        ensureInitialized(countryCode)

        val rng = Random(shuffleSeed + pageBatchIndex * 7919L)
        val focus = focusTagOrQuery?.trim()?.removePrefix("#").orEmpty()
        val rawQueries = if (focus.isNotBlank()) {
            val tagVariations = listOf(
                "$focus #shorts",
                "$focus shorts",
                "best $focus #shorts",
                "new $focus #shorts",
                "$focus viral shorts",
                "$focus clips #shorts"
            )
            val rotated = tagVariations.drop(pageBatchIndex % tagVariations.size) +
                tagVariations.take(pageBatchIndex % tagVariations.size)
            rotated.take(3)
        } else {
            val likeQueries = likedTitlesAndTags
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .shuffled(rng)
                .take(2)
                .map { "$it #shorts" }
            val searchShorts = searchedQueries
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .shuffled(rng)
                .take(2)
                .map { "$it #shorts" }
            val rotatedTopics = discoveryShortTopics.shuffled(rng)
            (likeQueries + searchShorts + rotatedTopics)
                .distinct()
                .take(5)
        }

        val rotatedSubs = if (focus.isBlank() && subscribedChannelUrls.isNotEmpty()) {
            subscribedChannelUrls.shuffled(rng).take(4)
        } else {
            emptyList()
        }
        val subShortsDeferred = if (rotatedSubs.isNotEmpty()) {
            async { fetchSubscriptionChannelShorts(rotatedSubs) }
        } else {
            null
        }

        val rotatedSeeds = if (seedShortUrls.isNotEmpty()) {
            seedShortUrls.distinct().shuffled(rng).take(4)
        } else {
            emptyList()
        }
        val ytAlgoShortsDeferred = if (focus.isBlank() && rotatedSeeds.isNotEmpty()) {
            async {
                fetchYoutubeAlgorithmRecommendations(
                    seedVideoUrls = rotatedSeeds,
                    likedSeedUrls = likedVideoUrls,
                    countryCode = countryCode,
                    shortsOnly = true
                )
            }
        } else {
            null
        }

        val queryShorts = coroutineScope {
            rawQueries.map { q ->
                async {
                    withTimeoutOrNull(4500L) {
                        runCatching {
                            searchContent(q, listOf("videos"), countryCode).videos
                                .filter { isPlayableShort(it) }
                                .shuffled(rng)
                                .take(14)
                        }.getOrDefault(emptyList())
                    } ?: emptyList()
                }
            }.awaitAll().flatten()
        }

        val ytAlgoShorts = ytAlgoShortsDeferred?.await().orEmpty()
        val subShorts = subShortsDeferred?.await().orEmpty()
        val combinedShorts = (ytAlgoShorts + subShorts + queryShorts)
            .filter { isPlayableShort(it) }
            .distinctBy { it.id }
            .map { it.copy(isShort = true) }

        if (combinedShorts.isEmpty()) return@withContext emptyList()

        val ytAlgoScores = ytAlgoShorts.mapIndexed { idx, v -> v.id to (125 - idx * 3).coerceAtLeast(35) }.toMap()
        val scoringQueries = if (focus.isNotBlank()) {
            listOf(focus)
        } else {
            (likedTitlesAndTags + searchedQueries).map { it.trim() }.filter { it.isNotBlank() }.distinct().take(6)
        }
        val lowerLikedChannels = likedChannelNames.map { it.lowercase() }.toSet()
        val subSet = subscribedChannelUrls.toSet()

        val scoreMap = combinedShorts.associate { video ->
            var score = ytAlgoScores[video.id] ?: 0
            if (scoringQueries.isNotEmpty()) {
                val (qScore, _) = scoreAcrossQueries(
                    queries = scoringQueries,
                    title = video.title,
                    channelName = video.channelName,
                    tags = video.matchedTags
                )
                score += qScore
            }
            if (likedTags.isNotEmpty()) {
                score += scoreLikedTagsOverlap(video, likedTags)
            }
            if (likedChannelUrls.contains(video.channelUrl) ||
                lowerLikedChannels.contains(video.channelName.lowercase())
            ) {
                score += 80
            }
            if (subSet.contains(video.channelUrl)) {
                score += 45
            }
            if (!alreadyWatchedUrls.contains(video.url)) {
                score += 18
            }
            video.id to score
        }

        val rotated = rotateAndShuffleShorts(
            candidates = combinedShorts,
            scoreById = scoreMap,
            seenShortIds = seenShortIds,
            excludeShortIds = excludeShortIds,
            shuffleSeed = shuffleSeed + pageBatchIndex * 7919L
        )

        val primaryQuery = scoringQueries.firstOrNull().orEmpty()
        if (primaryQuery.isNotBlank() && rotated.size >= 4 && pageBatchIndex == 0) {
            runCatching {
                val refined = refineSearchResultsWithVideoTags(primaryQuery, rotated, candidateLimit = 4)
                    .map { it.copy(isShort = true) }
                rotateAndShuffleShorts(
                    candidates = refined,
                    scoreById = scoreMap,
                    seenShortIds = seenShortIds,
                    excludeShortIds = excludeShortIds,
                    shuffleSeed = shuffleSeed + 131L
                )
            }.getOrDefault(rotated)
        } else {
            rotated
        }
    }

    internal fun rotateAndShuffleShorts(
        candidates: List<VideoSummary>,
        scoreById: Map<String, Int> = emptyMap(),
        seenShortIds: Set<String> = emptySet(),
        excludeShortIds: Set<String> = emptySet(),
        shuffleSeed: Long = System.currentTimeMillis()
    ): List<VideoSummary> {
        val uniqueEligible = candidates
            .distinctBy { it.id }
            .filterNot { excludeShortIds.contains(it.id) }
        if (uniqueEligible.isEmpty()) return emptyList()

        val rng = Random(shuffleSeed)
        val (seen, unseen) = uniqueEligible.partition { seenShortIds.contains(it.id) }

        val rankedUnseen = unseen
            .shuffled(rng)
            .sortedByDescending { item ->
                val baseScore = scoreById[item.id] ?: 0
                // Add generous seeded jitter so refresh/shuffle rotates sequence every time while favoring relevant Shorts
                baseScore + rng.nextInt(0, 140)
            }

        val rankedSeen = seen
            .shuffled(rng)
            .sortedByDescending { item ->
                val baseScore = scoreById[item.id] ?: 0
                baseScore + rng.nextInt(0, 140)
            }

        return (rankedUnseen + rankedSeen).map { it.copy(isShort = true) }
    }

    suspend fun fetchSimilarShortsForLiked(
        videoUrl: String,
        title: String,
        tags: List<String>,
        channelName: String,
        excludeUrls: Set<String>,
        countryCode: String = "US"
    ): List<VideoSummary> = withContext(Dispatchers.IO) {
        ensureInitialized(countryCode)
        val topTag = tags.firstOrNull { it.length >= 2 }?.removePrefix("#").orEmpty()
        val titleWords = normalizeForMatch(title)
            .split(" ")
            .filter { it.length >= 3 }
            .take(4)
            .joinToString(" ")
        val queries = listOfNotNull(
            topTag.takeIf { it.isNotBlank() }?.let { "$it #shorts" },
            titleWords.takeIf { it.isNotBlank() }?.let { "$it #shorts" },
            channelName.takeIf { it.isNotBlank() && topTag.isBlank() && titleWords.isBlank() }?.let { "$it #shorts" }
        ).distinct().take(2)

        // Reuse YouTube's own relatedItems recommendation graph from the liked video/Short first
        val ytRelatedDeferred = if (videoUrl.isNotBlank()) {
            async {
                fetchYoutubeAlgorithmRecommendations(
                    seedVideoUrls = listOf(videoUrl),
                    likedSeedUrls = setOf(videoUrl),
                    countryCode = countryCode,
                    shortsOnly = true,
                    maxSeeds = 1
                ).filter { !excludeUrls.contains(it.url) }
            }
        } else {
            null
        }

        val queryFetched = if (queries.isNotEmpty()) {
            coroutineScope {
                queries.map { q ->
                    async {
                        withTimeoutOrNull(4000L) {
                            runCatching {
                                searchContent(q, listOf("videos"), countryCode).videos
                                    .filter { isPlayableShort(it) && !excludeUrls.contains(it.url) }
                                    .take(8)
                            }.getOrDefault(emptyList())
                        } ?: emptyList()
                    }
                }.awaitAll().flatten()
            }
        } else {
            emptyList()
        }

        val ytRelated = ytRelatedDeferred?.await().orEmpty()
        val merged = (ytRelated + queryFetched).distinctBy { it.url }
        if (merged.isEmpty()) return@withContext emptyList()

        val ytScores = ytRelated.mapIndexed { idx, v -> v.url to (120 - idx * 4).coerceAtLeast(30) }.toMap()
        val matchTargets = (tags + listOfNotNull(titleWords.takeIf { it.isNotBlank() })).distinct()
        rankVideosWithPreferenceSignals(
            videos = merged,
            preferredQueries = matchTargets,
            likedTags = tags.map { it.lowercase() }.toSet(),
            likedChannelUrls = emptySet(),
            likedChannelNames = setOf(channelName.lowercase()).filter { it.isNotBlank() }.toSet(),
            youtubeRecommendationScores = ytScores
        ).map { it.copy(isShort = true) }
    }

    /**
     * Reuses YouTube's own recommendation engine by extracting StreamInfo.relatedItems
     * (Watch Next graph) and YouTube auto-generated Mix playlists (list=RD...) from the
     * user's liked & watched seed videos.
     */
    suspend fun fetchYoutubeAlgorithmRecommendations(
        seedVideoUrls: List<String>,
        likedSeedUrls: Set<String> = emptySet(),
        countryCode: String = "US",
        shortsOnly: Boolean = false,
        maxSeeds: Int = 4
    ): List<VideoSummary> = withContext(Dispatchers.IO) {
        val seeds = seedVideoUrls.filter { it.isNotBlank() }.distinct().take(maxSeeds)
        if (seeds.isEmpty()) return@withContext emptyList()
        ensureInitialized(countryCode)

        val buckets = coroutineScope {
            seeds.map { seedUrl ->
                async {
                    withTimeoutOrNull(4500L) {
                        runCatching {
                            val info = StreamInfo.getInfo(ServiceList.YouTube, seedUrl)
                            val directStreams = info.relatedItems
                                .filterIsInstance<StreamInfoItem>()
                                .map { it.toVideoSummary() }
                                .filter { if (shortsOnly) isPlayableShort(it) else isNonLivePlayable(it) }
                                .take(14)

                            val mixItems = if (!shortsOnly) {
                                val mixPlaylist = info.relatedItems
                                    .filterIsInstance<PlaylistInfoItem>()
                                    .firstOrNull { !it.url.isNullOrBlank() && it.url.contains("list=RD") }
                                if (mixPlaylist != null) {
                                    runCatching {
                                        PlaylistInfo.getInfo(ServiceList.YouTube, mixPlaylist.url)
                                            .relatedItems
                                            .filterIsInstance<StreamInfoItem>()
                                            .map { it.toVideoSummary() }
                                            .filter { isNonLivePlayable(it) }
                                            .take(10)
                                    }.getOrDefault(emptyList())
                                } else {
                                    emptyList()
                                }
                            } else {
                                emptyList()
                            }

                            Triple(
                                seedUrl,
                                (directStreams + mixItems).distinctBy { it.url },
                                likedSeedUrls.contains(seedUrl)
                            )
                        }.getOrNull()
                    }
                }
            }.awaitAll().filterNotNull()
        }

        mergeYoutubeRecommendations(
            seedBuckets = buckets,
            excludeSeedUrls = seeds.toSet(),
            shortsOnly = shortsOnly
        )
    }

    internal fun mergeYoutubeRecommendations(
        seedBuckets: List<Triple<String, List<VideoSummary>, Boolean>>,
        excludeSeedUrls: Set<String> = emptySet(),
        shortsOnly: Boolean = false
    ): List<VideoSummary> {
        if (seedBuckets.isEmpty()) return emptyList()
        val scoreMap = LinkedHashMap<String, Pair<VideoSummary, Int>>()
        seedBuckets.forEachIndexed { seedIdx, (_, items, isLikedSeed) ->
            val seedWeight = (if (isLikedSeed) 45 else 25) - (seedIdx * 4)
            items.forEachIndexed { itemRank, item ->
                if (excludeSeedUrls.contains(item.url)) return@forEachIndexed
                if (shortsOnly && !isPlayableShort(item)) return@forEachIndexed
                if (!shortsOnly && !isNonLivePlayable(item)) return@forEachIndexed
                val positionBonus = (30 - itemRank * 2).coerceAtLeast(4)
                val existing = scoreMap[item.url]
                if (existing == null) {
                    scoreMap[item.url] = item to (seedWeight + positionBonus)
                } else {
                    // Multi-seed convergence: recommended by YouTube for multiple liked/watched items
                    scoreMap[item.url] = existing.first to (existing.second + seedWeight + positionBonus + 35)
                }
            }
        }
        return scoreMap.values
            .sortedByDescending { it.second }
            .map { if (shortsOnly) it.first.copy(isShort = true) else it.first }
    }

    private suspend fun fetchSubscriptionChannelShorts(channelUrls: List<String>): List<VideoSummary> =
        coroutineScope {
            val service = ServiceList.YouTube
            channelUrls.map { url ->
                async {
                    withTimeoutOrNull(4000L) {
                        runCatching {
                            val channelInfo = ChannelInfo.getInfo(service, url)
                            val shortsTab = channelInfo.tabs.firstOrNull { tab ->
                                tab.contentFilters.any { it.equals("shorts", ignoreCase = true) }
                            }
                            if (shortsTab != null) {
                                ChannelTabInfo.getInfo(service, shortsTab)
                                    .relatedItems
                                    .filterIsInstance<StreamInfoItem>()
                                    .map { it.toVideoSummary().copy(isShort = true) }
                                    .filter { isNonLivePlayable(it) }
                                    .take(6)
                            } else {
                                emptyList()
                            }
                        }.getOrDefault(emptyList())
                    } ?: emptyList()
                }
            }.awaitAll().flatten()
        }

    suspend fun fetchVideoTags(videoUrl: String): List<String> = withContext(Dispatchers.IO) {
        if (videoUrl.isBlank()) return@withContext emptyList()
        ensureInitialized()
        withTimeoutOrNull(4000L) {
            runCatching {
                val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)
                (info.tags.orEmpty() + extractHashtags(info.description?.content.orEmpty()))
                    .distinct()
                    .take(15)
            }.getOrDefault(emptyList())
        } ?: emptyList()
    }

    private suspend fun fetchSearchMatchedSongsAndVideos(
        searchedQueries: List<String>,
        interestQueries: List<String>,
        countryCode: String,
        likedTags: Set<String> = emptySet()
    ): List<VideoSummary> = coroutineScope {
        val queries = (searchedQueries.take(3) + interestQueries.take(2))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(4)
        if (queries.isEmpty()) return@coroutineScope emptyList()

        val fetchedLists = queries.map { q ->
            async {
                withTimeoutOrNull(4500L) {
                    runCatching {
                        searchContent(q, listOf("videos"), countryCode).videos
                            .filter { isNonLivePlayable(it) }
                            .take(10)
                    }.getOrDefault(emptyList())
                } ?: emptyList()
            }
        }.awaitAll()

        val merged = fetchedLists.flatten()
            .filter { isNonLivePlayable(it) }
            .distinctBy { it.url }

        if (merged.isEmpty()) return@coroutineScope emptyList()

        val scoringQueries = searchedQueries.ifEmpty { queries }
        val primaryQuery = scoringQueries.first()
        val initialRanked = rankVideosByQueryTitleAndTags(merged, scoringQueries, likedTags)
        runCatching {
            refineSearchResultsWithVideoTags(
                query = primaryQuery,
                videos = initialRanked,
                candidateLimit = 5
            )
        }.getOrDefault(initialRanked)
    }

    internal fun rankVideosByQueryTitleAndTags(
        videos: List<VideoSummary>,
        queries: List<String>,
        likedTags: Set<String> = emptySet()
    ): List<VideoSummary> {
        val cleanQueries = queries.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(6)
        if ((cleanQueries.isEmpty() && likedTags.isEmpty()) || videos.isEmpty()) return videos
        return videos.mapIndexed { idx, video ->
            val (queryScore, matchedTags) = if (cleanQueries.isNotEmpty()) {
                scoreAcrossQueries(
                    queries = cleanQueries,
                    title = video.title,
                    channelName = video.channelName,
                    tags = video.matchedTags
                )
            } else {
                0 to emptyList()
            }
            val tagOverlap = if (likedTags.isNotEmpty()) scoreLikedTagsOverlap(video, likedTags) else 0
            Triple(
                if (matchedTags.isNotEmpty()) video.copy(matchedTags = matchedTags) else video,
                queryScore + tagOverlap,
                idx
            )
        }.sortedWith(
            compareByDescending<Triple<VideoSummary, Int, Int>> { it.second }
                .thenBy { it.third }
        ).map { it.first }
    }

    private fun rankVideosWithPreferenceSignals(
        videos: List<VideoSummary>,
        preferredQueries: List<String>,
        likedTags: Set<String>,
        likedChannelUrls: Set<String>,
        likedChannelNames: Set<String>,
        youtubeRecommendationScores: Map<String, Int> = emptyMap()
    ): List<VideoSummary> {
        return videos.mapIndexed { idx, video ->
            var score = youtubeRecommendationScores[video.url] ?: 0
            if (preferredQueries.isNotEmpty()) {
                val (qScore, matched) = scoreAcrossQueries(
                    queries = preferredQueries,
                    title = video.title,
                    channelName = video.channelName,
                    tags = video.matchedTags
                )
                score += qScore
                if (likedChannelUrls.contains(video.channelUrl) ||
                    likedChannelNames.contains(video.channelName.lowercase())
                ) {
                    score += 75
                }
                score += scoreLikedTagsOverlap(video, likedTags)
                val updated = if (matched.isNotEmpty()) video.copy(matchedTags = matched) else video
                Triple(updated, score, idx)
            } else {
                if (likedChannelUrls.contains(video.channelUrl) ||
                    likedChannelNames.contains(video.channelName.lowercase())
                ) {
                    score += 75
                }
                score += scoreLikedTagsOverlap(video, likedTags)
                Triple(video, score, idx)
            }
        }.sortedWith(
            compareByDescending<Triple<VideoSummary, Int, Int>> { it.second }
                .thenBy { it.third }
        ).map { it.first }
    }

    internal fun scoreLikedTagsOverlap(video: VideoSummary, likedTags: Set<String>): Int {
        if (likedTags.isEmpty()) return 0
        val titleNorm = normalizeForMatch(video.title)
        val tagNorms = video.matchedTags.map { normalizeForMatch(it) }.filter { it.isNotBlank() }
        var bonus = 0
        likedTags.take(15).forEach { raw ->
            val tagNorm = normalizeForMatch(raw.removePrefix("#"))
            if (tagNorm.length < 2) return@forEach
            if (tagNorms.any { it == tagNorm || it.contains(tagNorm) }) {
                bonus += 45
            } else if (titleNorm.contains(tagNorm)) {
                bonus += 30
            }
        }
        return bonus
    }

    internal fun isPlayableShort(video: VideoSummary): Boolean {
        if (!isNonLivePlayable(video)) return false
        return video.isShort ||
            video.url.contains("/shorts/", ignoreCase = true) ||
            video.durationSeconds in 1L..75L
    }

    internal fun scoreAcrossQueries(
        queries: List<String>,
        title: String,
        channelName: String,
        tags: List<String>
    ): Pair<Int, List<String>> {
        var bestScore = 0
        var bestTags = emptyList<String>()
        queries.forEachIndexed { rankIdx, q ->
            val (rawScore, matched) = scoreTitleAndTags(
                query = q,
                title = title,
                channelName = channelName,
                tags = tags
            )
            // Recent queries weigh slightly more so the newest search dominates
            val recencyBonus = ((queries.size - rankIdx) * 8).coerceAtLeast(0)
            val total = if (rawScore > 0) rawScore + recencyBonus else 0
            if (total > bestScore) {
                bestScore = total
                bestTags = matched
            }
        }
        return bestScore to bestTags
    }

    internal fun isNonLivePlayable(video: VideoSummary): Boolean {
        return !video.isLive && video.durationSeconds > 0L && video.url.isNotBlank()
    }

    suspend fun searchContent(
        query: String,
        contentFilter: List<String> = emptyList(),
        countryCode: String = "US"
    ): SearchResultBundle = withContext(Dispatchers.IO) {
        ensureInitialized(countryCode)
        val service = ServiceList.YouTube
        val extractor = service.getSearchExtractor(query, contentFilter, "")
        extractor.fetchPage()
        val searchInfo = SearchInfo.getInfo(extractor)
        val rawStreamItems = searchInfo.relatedItems.filterIsInstance<StreamInfoItem>()
        val rankedVideos = rawStreamItems
            .mapIndexed { originalIndex, item ->
                val summary = item.toVideoSummary()
                val snippet = item.shortDescription.orEmpty()
                val snippetTags = extractHashtags(snippet)
                val (score, matchedTags) = scoreTitleAndTags(
                    query = query,
                    title = summary.title,
                    channelName = summary.channelName,
                    tags = snippetTags,
                    snippet = snippet
                )
                Triple(summary.copy(matchedTags = matchedTags), score, originalIndex)
            }
            .sortedWith(
                compareByDescending<Triple<VideoSummary, Int, Int>> { it.second }
                    .thenBy { it.third }
            )
            .map { it.first }

        val channels = searchInfo.relatedItems
            .filterIsInstance<ChannelInfoItem>()
            .map { item ->
                ChannelSummary(
                    url = item.url.orEmpty(),
                    name = item.name.orEmpty(),
                    avatarUrl = pickBestImage(item.thumbnails),
                    subscriberCount = item.subscriberCount,
                    description = Formatters.cleanDescription(item.description.orEmpty())
                )
            }
        SearchResultBundle(videos = rankedVideos, channels = channels)
    }

    /**
     * Checks actual YouTube video tags (StreamInfo.tags + description hashtags) for top candidates
     * and re-ranks search results so title + tag matches rise to the top.
     */
    suspend fun refineSearchResultsWithVideoTags(
        query: String,
        videos: List<VideoSummary>,
        candidateLimit: Int = 6
    ): List<VideoSummary> = withContext(Dispatchers.IO) {
        if (query.isBlank() || videos.isEmpty()) return@withContext videos
        ensureInitialized()

        val candidates = videos.filter { !it.isLive && it.url.isNotBlank() }.take(candidateLimit)
        val tagMap = coroutineScope {
            candidates.map { video ->
                async {
                    val fetchedTags = withTimeoutOrNull(3500L) {
                        runCatching {
                            val info = StreamInfo.getInfo(ServiceList.YouTube, video.url)
                            val descHashtags = extractHashtags(info.description?.content.orEmpty())
                            (info.tags.orEmpty() + descHashtags).distinct()
                        }.getOrNull()
                    }
                    video.url to fetchedTags
                }
            }.awaitAll().toMap()
        }

        videos.mapIndexed { idx, video ->
            val tags = tagMap[video.url] ?: video.matchedTags
            val (score, matchedTags) = scoreTitleAndTags(
                query = query,
                title = video.title,
                channelName = video.channelName,
                tags = tags
            )
            Triple(video.copy(matchedTags = matchedTags), score, idx)
        }.sortedWith(
            compareByDescending<Triple<VideoSummary, Int, Int>> { it.second }
                .thenBy { it.third }
        ).map { it.first }
    }

    internal fun scoreTitleAndTags(
        query: String,
        title: String,
        channelName: String,
        tags: List<String>,
        snippet: String = ""
    ): Pair<Int, List<String>> {
        val qNorm = normalizeForMatch(query)
        if (qNorm.isBlank()) return 0 to emptyList()
        val qTokens = qNorm.split(" ").filter { it.length >= 2 }.distinct()
        val titleNorm = normalizeForMatch(title)
        val channelNorm = normalizeForMatch(channelName)
        val snippetNorm = normalizeForMatch(snippet)

        var score = 0
        when {
            titleNorm == qNorm -> score += 160
            titleNorm.startsWith(qNorm) -> score += 110
            titleNorm.contains(qNorm) -> score += 90
        }

        if (qTokens.isNotEmpty()) {
            val titleWordMatches = qTokens.count { token -> titleNorm.contains(token) }
            score += (titleWordMatches * 70) / qTokens.size
            if (titleWordMatches == qTokens.size) {
                score += 35
            }
            val snippetWordMatches = qTokens.count { token -> snippetNorm.contains(token) }
            score += (snippetWordMatches * 20) / qTokens.size
        }

        if (channelNorm == qNorm || channelNorm.contains(qNorm)) {
            score += 20
        }

        val matchedTagList = mutableListOf<String>()
        tags.forEach { rawTag ->
            val tagClean = rawTag.trim().removePrefix("#")
            val tagNorm = normalizeForMatch(tagClean)
            if (tagNorm.isBlank()) return@forEach
            val exactOrPhrase = tagNorm == qNorm || tagNorm.contains(qNorm) || qNorm.contains(tagNorm)
            val tokenOverlap = qTokens.count { token -> tagNorm.contains(token) }
            if (exactOrPhrase) {
                score += if (tagNorm == qNorm) 95 else 50
                matchedTagList.add(tagClean)
            } else if (tokenOverlap > 0) {
                score += tokenOverlap * 18
                matchedTagList.add(tagClean)
            }
        }

        return score to matchedTagList.distinct().take(3)
    }

    private fun extractHashtags(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return Regex("#([A-Za-z0-9_]{2,40})")
            .findAll(text)
            .map { it.groupValues[1] }
            .distinct()
            .take(10)
            .toList()
    }

    private fun normalizeForMatch(text: String): String {
        return text.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
    }

    suspend fun fetchSearchSuggestions(query: String): List<String> =
        withContext(Dispatchers.IO) {
            if (query.isBlank()) return@withContext emptyList()
            ensureInitialized()
            runCatching {
                ServiceList.YouTube.suggestionExtractor.suggestionList(query).take(6)
            }.getOrDefault(emptyList())
        }

    suspend fun fetchStreamDetail(videoUrl: String): StreamDetail =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val info = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)

            val audioStreams = info.audioStreams
                .filter { !it.content.isNullOrBlank() }
                .sortedByDescending { it.averageBitrate }
                .distinctBy { "${it.averageBitrate}_${it.format?.suffix}" }
                .mapIndexed { index, stream ->
                    val ext = stream.format?.suffix ?: "m4a"
                    val kbps = stream.averageBitrate
                    StreamFormatOption(
                        id = "aud_${index}_$kbps",
                        label = if (kbps > 0) "${kbps} kbps (${ext.uppercase()})" else "Audio (${ext.uppercase()})",
                        mimeType = stream.format?.mimeType ?: "audio/mp4",
                        url = stream.content,
                        kind = StreamKind.AUDIO_ONLY,
                        bitrateKbps = kbps
                    )
                }

            val bestMp4Audio = audioStreams
                .firstOrNull { it.mimeType.contains("mp4", ignoreCase = true) || it.mimeType.contains("m4a", ignoreCase = true) }
            val bestWebmAudio = audioStreams
                .firstOrNull { it.mimeType.contains("webm", ignoreCase = true) }
            val fallbackAudio = bestMp4Audio ?: audioStreams.firstOrNull()

            val progressiveVideos = info.videoStreams
                .filter { !it.isVideoOnly && !it.content.isNullOrBlank() }
                .sortedWith(
                    compareByDescending<org.schabi.newpipe.extractor.stream.VideoStream> { parseResolutionNumber(it.resolution) }
                        .thenByDescending { it.format?.suffix.equals("mp4", ignoreCase = true) }
                )
                .distinctBy { "${it.resolution}_${it.format?.suffix.orEmpty().lowercase()}" }
                .mapIndexed { index, stream ->
                    val ext = stream.format?.suffix ?: "mp4"
                    StreamFormatOption(
                        id = "prog_${index}_${stream.resolution}_$ext",
                        label = "${stream.resolution} (${ext.uppercase()})",
                        mimeType = stream.format?.mimeType ?: "video/mp4",
                        url = stream.content,
                        kind = StreamKind.PROGRESSIVE,
                        resolution = stream.resolution
                    )
                }

            // Adaptive HD streams (1080p, 720p, 480p, 360p) paired with matching audio for ExoPlayer & offline download
            val adaptiveVideos = if (fallbackAudio != null) {
                info.videoOnlyStreams
                    .filter { !it.content.isNullOrBlank() }
                    .sortedWith(
                        compareByDescending<org.schabi.newpipe.extractor.stream.VideoStream> { parseResolutionNumber(it.resolution) }
                            .thenByDescending { it.format?.suffix.equals("mp4", ignoreCase = true) }
                            .thenByDescending { it.codec.orEmpty().contains("avc", ignoreCase = true) }
                    )
                    .distinctBy { "${it.resolution}_${it.format?.suffix.orEmpty().lowercase()}" }
                    .mapIndexed { index, stream ->
                        val ext = stream.format?.suffix ?: "mp4"
                        val isWebm = ext.equals("webm", ignoreCase = true)
                        val pairedAudio = if (isWebm) (bestWebmAudio ?: fallbackAudio) else (bestMp4Audio ?: fallbackAudio)
                        StreamFormatOption(
                            id = "adap_${index}_${stream.resolution}_$ext",
                            label = "${stream.resolution} HD (${ext.uppercase()})",
                            mimeType = stream.format?.mimeType ?: "video/mp4",
                            url = stream.content,
                            pairedAudioUrl = pairedAudio.url,
                            pairedAudioMimeType = pairedAudio.mimeType,
                            kind = StreamKind.ADAPTIVE_MERGED,
                            resolution = stream.resolution
                        )
                    }
            } else {
                emptyList()
            }

            // Combine progressive and adaptive HD streams, keeping all distinct (resolution, container) types
            val mergedVideoOptions = (progressiveVideos + adaptiveVideos)
                .distinctBy { "${it.resolution}_${it.mimeType.lowercase()}" }
                .sortedWith(
                    compareByDescending<StreamFormatOption> { parseResolutionNumber(it.resolution) }
                        .thenByDescending { it.kind == StreamKind.PROGRESSIVE }
                        .thenByDescending { it.mimeType.contains("mp4", ignoreCase = true) }
                )

            val hls = info.hlsUrl.orEmpty()
            val dash = info.dashMpdUrl.orEmpty()

            val finalVideoList = if (mergedVideoOptions.isEmpty() && hls.isNotBlank()) {
                listOf(
                    StreamFormatOption(
                        id = "hls_auto",
                        label = "Auto (HLS)",
                        mimeType = "application/x-mpegURL",
                        url = hls,
                        kind = StreamKind.HLS,
                        resolution = "Auto"
                    )
                )
            } else {
                mergedVideoOptions
            }

            val subtitles = extractSubtitles(info)
            val tags = (info.tags.orEmpty() + extractHashtags(info.description?.content.orEmpty()))
                .distinct()
                .take(15)
            val isShortVideo = info.isShortFormContent || info.url.contains("/shorts/", ignoreCase = true)

            val related = info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .take(15)
                .map { it.toVideoSummary() }

            StreamDetail(
                url = info.url.ifBlank { videoUrl },
                title = info.name.orEmpty(),
                channelName = info.uploaderName.orEmpty(),
                channelUrl = info.uploaderUrl.orEmpty(),
                channelAvatarUrl = pickBestImage(info.uploaderAvatars),
                subscriberCount = info.uploaderSubscriberCount,
                thumbnailUrl = pickBestImage(info.thumbnails),
                description = Formatters.cleanDescription(info.description?.content.orEmpty()),
                durationSeconds = info.duration,
                viewCount = info.viewCount,
                likeCount = info.likeCount,
                uploadDateText = info.textualUploadDate.orEmpty(),
                videoStreams = finalVideoList,
                audioStreams = audioStreams,
                subtitles = subtitles,
                tags = tags,
                isShort = isShortVideo,
                hlsUrl = hls,
                dashMpdUrl = dash,
                relatedVideos = related
            )
        }

    suspend fun fetchChannelDetail(channelUrl: String): ChannelDetail =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val service = ServiceList.YouTube
            val channelInfo = ChannelInfo.getInfo(service, channelUrl)
            val videosTab = channelInfo.tabs.firstOrNull { tab ->
                tab.contentFilters.any { it.equals("videos", ignoreCase = true) }
            } ?: channelInfo.tabs.firstOrNull()

            val videos = if (videosTab != null) {
                runCatching {
                    val tabInfo = ChannelTabInfo.getInfo(service, videosTab)
                    tabInfo.relatedItems
                        .filterIsInstance<StreamInfoItem>()
                        .map { it.toVideoSummary() }
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            ChannelDetail(
                url = channelInfo.url.ifBlank { channelUrl },
                name = channelInfo.name.orEmpty(),
                avatarUrl = pickBestImage(channelInfo.avatars),
                bannerUrl = pickBestImage(channelInfo.banners),
                subscriberCount = channelInfo.subscriberCount,
                description = Formatters.cleanDescription(channelInfo.description.orEmpty()),
                videos = videos
            )
        }

    suspend fun fetchPlaylistFromUrl(playlistUrl: String): ExtractedPlaylist =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val info = PlaylistInfo.getInfo(ServiceList.YouTube, playlistUrl)
            val videos = info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .map { it.toVideoSummary() }
            ExtractedPlaylist(
                name = info.name.orEmpty().ifBlank { "Imported Playlist" },
                thumbnailUrl = pickBestImage(info.thumbnails).ifBlank { videos.firstOrNull()?.thumbnailUrl.orEmpty() },
                videos = videos
            )
        }

    suspend fun fetchVideoComments(videoUrl: String): VideoCommentsBundle =
        withContext(Dispatchers.IO) {
            ensureInitialized()
            val info = CommentsInfo.getInfo(ServiceList.YouTube, videoUrl)
            val comments = info.relatedItems
                .filterIsInstance<CommentsInfoItem>()
                .take(40)
                .mapIndexed { idx, item ->
                    val rawText = item.commentText?.content.orEmpty()
                    VideoCommentItem(
                        id = item.commentId.orEmpty().ifBlank { "c_${idx}_${item.uploaderName}" },
                        authorName = item.uploaderName.orEmpty().ifBlank { "User" },
                        authorAvatarUrl = pickBestImage(item.uploaderAvatars),
                        authorUrl = item.uploaderUrl.orEmpty(),
                        text = Formatters.cleanDescription(rawText).ifBlank { rawText },
                        likeCount = item.likeCount,
                        replyCount = item.replyCount,
                        publishedText = item.textualUploadDate.orEmpty(),
                        isPinned = item.isPinned,
                        isHeartedByCreator = item.isHeartedByUploader
                    )
                }
            VideoCommentsBundle(
                totalCount = info.commentsCount,
                isDisabled = info.isCommentsDisabled,
                comments = comments
            )
        }

    private fun StreamInfoItem.toVideoSummary(): VideoSummary {
        val isLiveOrUpcoming = streamType == StreamType.LIVE_STREAM ||
            streamType == StreamType.AUDIO_LIVE_STREAM ||
            duration <= 0L
        val itemUrl = url.orEmpty()
        val itemTitle = name.orEmpty()
        val isShortItem = isShortFormContent ||
            itemUrl.contains("/shorts/", ignoreCase = true) ||
            (duration in 1L..60L && itemTitle.contains("#short", ignoreCase = true))
        val snippetTags = extractHashtags("$itemTitle ${shortDescription.orEmpty()}").take(3)
        return VideoSummary(
            url = itemUrl,
            title = itemTitle,
            channelName = uploaderName.orEmpty(),
            channelUrl = uploaderUrl.orEmpty(),
            channelAvatarUrl = pickBestImage(uploaderAvatars),
            thumbnailUrl = pickBestImage(thumbnails),
            durationSeconds = duration,
            viewCount = viewCount,
            uploadDateText = textualUploadDate.orEmpty(),
            isLive = isLiveOrUpcoming,
            matchedTags = snippetTags,
            isShort = isShortItem
        )
    }

    private fun pickBestImage(images: List<Image>?): String {
        if (images.isNullOrEmpty()) return ""
        return images.maxByOrNull { it.width * it.height }?.url ?: images.first().url
    }

    private fun extractSubtitles(info: StreamInfo): List<SubtitleTrackOption> {
        return info.subtitles
            .filter { !it.content.isNullOrBlank() }
            .sortedWith(
                compareBy<org.schabi.newpipe.extractor.stream.SubtitlesStream> { it.isAutoGenerated }
                    .thenBy {
                        when (it.format) {
                            MediaFormat.VTT -> 0
                            MediaFormat.TTML -> 1
                            MediaFormat.SRT -> 2
                            else -> 3
                        }
                    }
                    .thenBy { it.displayLanguageName }
            )
            .filter { sub ->
                sub.format == MediaFormat.VTT ||
                    sub.format == MediaFormat.TTML ||
                    sub.format == MediaFormat.SRT
            }
            .distinctBy { "${it.languageTag}_${it.isAutoGenerated}" }
            .mapIndexed { idx, sub ->
                val mime = when (sub.format) {
                    MediaFormat.VTT -> "text/vtt"
                    MediaFormat.TTML -> "application/ttml+xml"
                    MediaFormat.SRT -> "application/x-subrip"
                    else -> sub.format?.mimeType ?: "text/vtt"
                }
                val langName = sub.displayLanguageName.orEmpty().ifBlank { sub.languageTag.orEmpty().ifBlank { "Track ${idx + 1}" } }
                val label = if (sub.isAutoGenerated && !langName.contains("auto", ignoreCase = true)) {
                    "$langName (Auto)"
                } else {
                    langName
                }
                SubtitleTrackOption(
                    id = "sub_${idx}_${sub.languageTag}_${if (sub.isAutoGenerated) "auto" else "manual"}",
                    languageTag = sub.languageTag.orEmpty().ifBlank { "und" },
                    label = label,
                    isAutoGenerated = sub.isAutoGenerated,
                    mimeType = mime,
                    url = sub.content
                )
            }
    }

    private fun parseResolutionNumber(resolution: String): Int {
        return Regex("^(\\d+)").find(resolution.trim())?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }
}
