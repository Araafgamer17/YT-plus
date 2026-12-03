package com.araafgamer17.yt

import com.araafgamer17.yt.data.download.MediaContainerConverter
import com.araafgamer17.yt.data.newpipe.Formatters
import com.araafgamer17.yt.data.newpipe.NewPipeRepository
import com.araafgamer17.yt.data.newpipe.NewPipeSubscriptionExport
import com.araafgamer17.yt.data.newpipe.NewPipeSubscriptionItem
import com.araafgamer17.yt.data.newpipe.PlaylistExportItem
import com.araafgamer17.yt.data.newpipe.PlaylistVideoExportItem
import com.araafgamer17.yt.data.newpipe.VideoSummary
import com.araafgamer17.yt.data.newpipe.YtPlusPlaylistExport
import kotlinx.serialization.json.Json
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

class ExampleUnitTest {

    @Test
    fun formatDuration_formatsHoursMinutesSeconds() {
        assertEquals("0:45", Formatters.formatDuration(45))
        assertEquals("3:05", Formatters.formatDuration(185))
        assertEquals("1:02:09", Formatters.formatDuration(3729))
    }

    @Test
    fun formatCount_formatsViewsAndSubscribers() {
        assertEquals("1.5M views", Formatters.formatCount(1_500_000L, "views"))
        assertEquals("42K subscribers", Formatters.formatCount(42_000L, "subscribers"))
    }

    @Test
    fun formatFileSize_formatsBytesMegabytesGigabytes() {
        assertEquals("15.0 MB", Formatters.formatFileSize(15L * 1024L * 1024L))
        assertEquals("512 KB", Formatters.formatFileSize(512L * 1024L))
    }

    @Test
    fun subscriptionJsonExportImport_roundTripsCleanly() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val export = NewPipeSubscriptionExport(
            subscriptions = listOf(
                NewPipeSubscriptionItem(
                    url = "https://www.youtube.com/@mkbhd",
                    name = "MKBHD",
                    groupTag = "Tech",
                    subscriberCount = 19_000_000L
                )
            )
        )
        val encoded = json.encodeToString(NewPipeSubscriptionExport.serializer(), export)
        val decoded = json.decodeFromString(NewPipeSubscriptionExport.serializer(), encoded)
        assertEquals(1, decoded.subscriptions.size)
        assertEquals("Tech", decoded.subscriptions.first().groupTag)
        assertEquals("MKBHD", decoded.subscriptions.first().name)
    }

    @Test
    fun playlistJsonExportImport_roundTripsCleanly() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val export = YtPlusPlaylistExport(
            playlists = listOf(
                PlaylistExportItem(
                    name = "Favorites",
                    videos = listOf(
                        PlaylistVideoExportItem(
                            url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
                            title = "Sample Video",
                            channelName = "Sample Channel",
                            durationSeconds = 212L
                        )
                    )
                )
            )
        )
        val encoded = json.encodeToString(YtPlusPlaylistExport.serializer(), export)
        val decoded = json.decodeFromString(YtPlusPlaylistExport.serializer(), encoded)
        assertEquals(1, decoded.playlists.size)
        assertEquals("Favorites", decoded.playlists.first().name)
        assertEquals(1, decoded.playlists.first().videos.size)
        assertEquals("Sample Video", decoded.playlists.first().videos.first().title)
    }

    @Test
    fun cleanDescription_stripsHtmlTagsAndDecodesEntities() {
        val rawHtml = "<a href=\"https://www.youtube.com/watch?v=abc\">0:00</a> Intro<br>" +
            "<a href=\"https://example.com\">https://example.com</a><br /><br />" +
            "Watch &amp; enjoy &#39;YT+&#39; &quot;today&quot;! &#x1F525;"
        val expected = "0:00 Intro\nhttps://example.com\n\nWatch & enjoy 'YT+' \"today\"! \uD83D\uDD25"
        assertEquals(expected, Formatters.cleanDescription(rawHtml))
    }

    @Test
    fun parseTimestampToMs_parsesMinutesSecondsHoursAndInvalid() {
        assertEquals(0L, Formatters.parseTimestampToMs("0:00"))
        assertEquals(83_000L, Formatters.parseTimestampToMs("1:23"))
        assertEquals(3_725_000L, Formatters.parseTimestampToMs("1:02:05"))
        assertEquals(null, Formatters.parseTimestampToMs("intro"))
        assertEquals(null, Formatters.parseTimestampToMs("1:2:3:4"))
    }

    @Test
    fun convertWebmToMkv_rewritesDocTypeAndEbmlSize() {
        val tempDir = kotlin.io.path.createTempDirectory("ytplus_mkv_test").toFile()
        try {
            val webm = File(tempDir, "sample.webm")
            val mkv = File(tempDir, "sample.mkv")
            // Minimal EBML header with 1-byte VINT size 10 + DocType "webm" + 4 trailing Segment bytes
            val headerPayload = byteArrayOf(
                0x42, 0x86.toByte(), 0x81.toByte(), 0x01, // EBMLVersion = 1 (4 bytes)
                0x42, 0x82.toByte(), 0x84.toByte(), 'w'.code.toByte(), 'e'.code.toByte(), 'b'.code.toByte(), 'm'.code.toByte() // DocType (7 bytes)
            )
            val ebmlSizeVint = MediaContainerConverter.encodeEbmlVint(headerPayload.size.toLong(), 1)
            val segmentTail = byteArrayOf(0x18, 0x53, 0x80.toByte(), 0x67)
            webm.writeBytes(
                byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()) +
                    ebmlSizeVint +
                    headerPayload +
                    segmentTail
            )

            MediaContainerConverter.convertWebmToMkv(webm, mkv)

            val out = mkv.readBytes()
            assertEquals(0x1A.toByte(), out[0])
            assertEquals(0x45.toByte(), out[1])
            assertEquals(0xDF.toByte(), out[2])
            assertEquals(0xA3.toByte(), out[3])
            // Header size grew by 4 ("matroska" - "webm"): 11 + 4 = 15 -> 0x80 | 15 = 0x8F
            assertEquals(0x8F.toByte(), out[4])
            val outAscii = String(out, Charsets.US_ASCII)
            assertTrue(outAscii.contains("matroska"))
            assertArrayEquals(segmentTail, out.copyOfRange(out.size - 4, out.size))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun buildAdtsAndWavHeaders_encodeExpectedFields() {
        val adts = MediaContainerConverter.buildAdtsHeader(
            packetLength = 100,
            profileMinus1 = 1,
            freqIndex = 4,
            channelConfig = 2
        )
        assertEquals(7, adts.size)
        assertEquals(0xFF.toByte(), adts[0])
        assertEquals(0xF9.toByte(), adts[1])

        val wav = MediaContainerConverter.buildWavHeader(48000, 2, 192000L)
        assertEquals(44, wav.size)
        assertEquals("RIFF", String(wav.copyOfRange(0, 4), Charsets.US_ASCII))
        assertEquals("WAVE", String(wav.copyOfRange(8, 12), Charsets.US_ASCII))
        val bb = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(192036, bb.getInt(4))
        assertEquals(48000, bb.getInt(24))
        assertEquals(192000, bb.getInt(40))
    }

    @Test
    fun encodePcm16ToMp3_producesValid320kbpsMpegFrames() {
        val sampleRate = 44100
        val channels = 2
        val totalFrames = sampleRate / 2 // 0.5 seconds of 440 Hz stereo audio
        val pcmBuffer = ByteBuffer.allocate(totalFrames * channels * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until totalFrames) {
            val sample = (sin(2.0 * PI * 440.0 * i / sampleRate) * 16000.0).toInt().toShort()
            pcmBuffer.putShort(sample)
            pcmBuffer.putShort(sample)
        }

        val out = ByteArrayOutputStream()
        MediaContainerConverter.encodePcm16ToMp3(
            pcmBytes = pcmBuffer.array(),
            sampleRate = sampleRate,
            channels = channels,
            output = out,
            bitrateKbps = 320
        )

        val mp3Bytes = out.toByteArray()
        assertTrue("Expected non-empty MP3 stream", mp3Bytes.size > 1000)

        // Locate an MPEG-1 Layer III frame header: 11-bit sync (0xFF, 0xE0), Layer III (bits 2..1 == 01), bitrate index 0xE (320 kbps)
        var found320kbpsFrame = false
        for (i in 0 until mp3Bytes.size - 3) {
            val b0 = mp3Bytes[i].toInt() and 0xFF
            val b1 = mp3Bytes[i + 1].toInt() and 0xFF
            val b2 = mp3Bytes[i + 2].toInt() and 0xFF
            val isMpeg1Layer3 = b0 == 0xFF && (b1 and 0xFE) == 0xFA
            val bitrateIndex = (b2 ushr 4) and 0x0F
            if (isMpeg1Layer3 && bitrateIndex == 0x0E) {
                found320kbpsFrame = true
                break
            }
        }
        assertTrue("Expected MPEG-1 Layer III 320 kbps frame header", found320kbpsFrame)
    }

    @Test
    fun scoreTitleAndTags_ranksExactTitleAndTagMatchesHigher() {
        val repo = NewPipeRepository()
        val (exactScore, exactTags) = repo.scoreTitleAndTags(
            query = "kotlin compose tutorial",
            title = "Kotlin Compose Tutorial for Beginners",
            channelName = "Android Dev",
            tags = listOf("kotlin", "compose tutorial", "jetpack")
        )
        val (tagOnlyScore, matchedOnlyTags) = repo.scoreTitleAndTags(
            query = "kotlin compose tutorial",
            title = "Building Modern Mobile UIs",
            channelName = "Tech Talk",
            tags = listOf("kotlin compose tutorial", "ui")
        )
        val (unrelatedScore, unrelatedTags) = repo.scoreTitleAndTags(
            query = "kotlin compose tutorial",
            title = "Cooking Pasta in 10 Minutes",
            channelName = "Kitchen Daily",
            tags = listOf("pasta", "cooking")
        )

        assertTrue(exactScore > tagOnlyScore)
        assertTrue(tagOnlyScore > unrelatedScore)
        assertEquals(0, unrelatedScore)
        assertTrue(exactTags.isNotEmpty())
        assertTrue(matchedOnlyTags.contains("kotlin compose tutorial"))
        assertTrue(unrelatedTags.isEmpty())
    }

    @Test
    fun isNonLivePlayable_excludesLiveStreamsAndZeroDuration() {
        val repo = NewPipeRepository()
        val normalSong = VideoSummary(
            url = "https://www.youtube.com/watch?v=song1",
            title = "Chill Beats Song",
            channelName = "Music Lab",
            channelUrl = "https://www.youtube.com/@musiclab",
            thumbnailUrl = "",
            durationSeconds = 210L,
            isLive = false
        )
        val liveRadio = VideoSummary(
            url = "https://www.youtube.com/watch?v=live1",
            title = "24/7 Live Radio",
            channelName = "Music Lab",
            channelUrl = "https://www.youtube.com/@musiclab",
            thumbnailUrl = "",
            durationSeconds = -1L,
            isLive = true
        )
        val upcomingPremiere = VideoSummary(
            url = "https://www.youtube.com/watch?v=up1",
            title = "Upcoming Premiere",
            channelName = "Artist",
            channelUrl = "https://www.youtube.com/@artist",
            thumbnailUrl = "",
            durationSeconds = 0L,
            isLive = false
        )

        assertTrue(repo.isNonLivePlayable(normalSong))
        assertTrue(!repo.isNonLivePlayable(liveRadio))
        assertTrue(!repo.isNonLivePlayable(upcomingPremiere))
    }

    @Test
    fun rankVideosByQueryTitleAndTags_prioritizesUserSearchedSongsAndTagMatches() {
        val repo = NewPipeRepository()
        val genericViral = VideoSummary(
            url = "https://www.youtube.com/watch?v=viral",
            title = "Random Viral Clip",
            channelName = "Clips",
            channelUrl = "https://www.youtube.com/@clips",
            thumbnailUrl = "",
            durationSeconds = 120L,
            matchedTags = listOf("trending")
        )
        val tagMatchedSong = VideoSummary(
            url = "https://www.youtube.com/watch?v=tag_song",
            title = "Midnight Drive Audio",
            channelName = "Synth Channel",
            channelUrl = "https://www.youtube.com/@synth",
            thumbnailUrl = "",
            durationSeconds = 195L,
            matchedTags = listOf("lofi beats", "chillhop")
        )
        val exactTitleSong = VideoSummary(
            url = "https://www.youtube.com/watch?v=title_song",
            title = "Lofi Beats Study Mix",
            channelName = "Lofi Studio",
            channelUrl = "https://www.youtube.com/@lofistudio",
            thumbnailUrl = "",
            durationSeconds = 240L
        )

        val ranked = repo.rankVideosByQueryTitleAndTags(
            videos = listOf(genericViral, tagMatchedSong, exactTitleSong),
            queries = listOf("lofi beats")
        )

        assertEquals(listOf("title_song", "tag_song", "viral"), ranked.map { it.url.substringAfter("v=") })
    }

    @Test
    fun isPlayableShort_acceptsShortsAndShortClipsAndRejectsLive() {
        val repo = NewPipeRepository()
        val shortUrlClip = VideoSummary(
            url = "https://www.youtube.com/shorts/abc123",
            title = "Quick Coding Tip",
            channelName = "Dev",
            channelUrl = "https://www.youtube.com/@dev",
            durationSeconds = 35L,
            isShort = false
        )
        val flaggedShort = VideoSummary(
            url = "https://www.youtube.com/watch?v=xyz",
            title = "Highlight",
            channelName = "Clips",
            channelUrl = "https://www.youtube.com/@clips",
            durationSeconds = 55L,
            isShort = true
        )
        val liveShort = VideoSummary(
            url = "https://www.youtube.com/shorts/live99",
            title = "Live Stream",
            channelName = "Live",
            channelUrl = "https://www.youtube.com/@live",
            durationSeconds = 0L,
            isLive = true,
            isShort = true
        )
        val longTutorial = VideoSummary(
            url = "https://www.youtube.com/watch?v=long1",
            title = "Full Course",
            channelName = "Academy",
            channelUrl = "https://www.youtube.com/@academy",
            durationSeconds = 1800L,
            isShort = false
        )

        assertTrue(repo.isPlayableShort(shortUrlClip))
        assertTrue(repo.isPlayableShort(flaggedShort))
        assertTrue(!repo.isPlayableShort(liveShort))
        assertTrue(!repo.isPlayableShort(longTutorial))
    }

    @Test
    fun mergeYoutubeRecommendations_boostsMultiSeedConvergenceAndLikedSeeds() {
        val repo = NewPipeRepository()
        val seed1 = "https://www.youtube.com/watch?v=seed1"
        val seed2 = "https://www.youtube.com/watch?v=seed2"

        val sharedRec = VideoSummary(
            url = "https://www.youtube.com/watch?v=shared",
            title = "Shared YouTube Recommendation",
            channelName = "Channel A",
            channelUrl = "https://www.youtube.com/@a",
            durationSeconds = 180L
        )
        val singleRec = VideoSummary(
            url = "https://www.youtube.com/watch?v=single",
            title = "Single Top Recommendation",
            channelName = "Channel B",
            channelUrl = "https://www.youtube.com/@b",
            durationSeconds = 200L
        )
        val liveRec = VideoSummary(
            url = "https://www.youtube.com/watch?v=liveRec",
            title = "Live Stream Rec",
            channelName = "Channel C",
            channelUrl = "https://www.youtube.com/@c",
            durationSeconds = 0L,
            isLive = true
        )

        val merged = repo.mergeYoutubeRecommendations(
            seedBuckets = listOf(
                Triple(seed1, listOf(singleRec, sharedRec, liveRec), true),
                Triple(seed2, listOf(sharedRec), false)
            ),
            excludeSeedUrls = setOf(seed1, seed2),
            shortsOnly = false
        )

        assertEquals(listOf("shared", "single"), merged.map { it.url.substringAfter("v=") })
    }

    @Test
    fun scoreLikedTagsOverlap_boostsVideosMatchingLikedTags() {
        val repo = NewPipeRepository()
        val matchingVideo = VideoSummary(
            url = "https://www.youtube.com/watch?v=match",
            title = "Best Synthwave Night Mix",
            channelName = "Audio",
            channelUrl = "https://www.youtube.com/@audio",
            durationSeconds = 220L,
            matchedTags = listOf("synthwave", "retrowave")
        )
        val unrelatedVideo = VideoSummary(
            url = "https://www.youtube.com/watch?v=other",
            title = "Morning News Update",
            channelName = "News",
            channelUrl = "https://www.youtube.com/@news",
            durationSeconds = 300L
        )

        val likedTags = setOf("synthwave", "cyberpunk")
        assertTrue(repo.scoreLikedTagsOverlap(matchingVideo, likedTags) > 0)
        assertEquals(0, repo.scoreLikedTagsOverlap(unrelatedVideo, likedTags))
    }

    @Test
    fun nextShortSpeed_cyclesSupportedPlaybackSpeeds() {
        assertEquals(0.75f, com.araafgamer17.yt.ui.screens.nextShortSpeed(0.5f), 0.001f)
        assertEquals(1.0f, com.araafgamer17.yt.ui.screens.nextShortSpeed(0.75f), 0.001f)
        assertEquals(1.25f, com.araafgamer17.yt.ui.screens.nextShortSpeed(1.0f), 0.001f)
        assertEquals(1.5f, com.araafgamer17.yt.ui.screens.nextShortSpeed(1.25f), 0.001f)
        assertEquals(2.0f, com.araafgamer17.yt.ui.screens.nextShortSpeed(1.5f), 0.001f)
        assertEquals(0.5f, com.araafgamer17.yt.ui.screens.nextShortSpeed(2.0f), 0.001f)
    }

    @Test
    fun userPreferences_shortsDefaultsAreSensible() {
        val prefs = com.araafgamer17.yt.data.local.UserPreferences()
        assertTrue(prefs.showShortsSection)
        assertTrue(!prefs.defaultOpenShorts)
        assertTrue(!prefs.shortsAutoScrollDefault)
    }

    @Test
    fun videoSummary_idExtractsCanonicalIdAcrossUrlVariants() {
        val shortsForm = VideoSummary(
            url = "https://www.youtube.com/shorts/abcDEF12345",
            title = "Short Form",
            channelName = "Creator",
            channelUrl = "https://www.youtube.com/@creator"
        )
        val watchForm = VideoSummary(
            url = "https://www.youtube.com/watch?v=abcDEF12345&feature=share",
            title = "Watch Form",
            channelName = "Creator",
            channelUrl = "https://www.youtube.com/@creator"
        )
        val shareForm = VideoSummary(
            url = "https://youtu.be/abcDEF12345?si=test123",
            title = "Share Link Form",
            channelName = "Creator",
            channelUrl = "https://www.youtube.com/@creator"
        )

        assertEquals("abcDEF12345", shortsForm.id)
        assertEquals("abcDEF12345", watchForm.id)
        assertEquals("abcDEF12345", shareForm.id)
    }

    @Test
    fun rotateAndShuffleShorts_prioritizesUnseenExcludesIdsDeduplicatesAndVariesOrder() {
        val repo = NewPipeRepository()
        val candidates = (1..8).map { i ->
            VideoSummary(
                url = "https://www.youtube.com/shorts/short_$i",
                title = "Short Clip $i",
                channelName = "Creator $i",
                channelUrl = "https://www.youtube.com/@c$i",
                durationSeconds = 30L
            )
        } + VideoSummary(
            // Duplicate of short_1 via watch?v= URL variant
            url = "https://www.youtube.com/watch?v=short_1",
            title = "Short Clip 1 Duplicate",
            channelName = "Creator 1",
            channelUrl = "https://www.youtube.com/@c1",
            durationSeconds = 30L
        )

        val firstBatch = repo.rotateAndShuffleShorts(
            candidates = candidates,
            seenShortIds = setOf("short_1", "short_2"),
            excludeShortIds = setOf("short_8"),
            shuffleSeed = 101L
        )
        val secondBatch = repo.rotateAndShuffleShorts(
            candidates = candidates,
            seenShortIds = setOf("short_1", "short_2"),
            excludeShortIds = setOf("short_8"),
            shuffleSeed = 20202L
        )

        assertEquals(7, firstBatch.size)
        assertTrue(firstBatch.none { it.id == "short_8" })
        assertTrue(firstBatch.all { it.isShort })
        assertEquals(7, firstBatch.map { it.id }.distinct().size)
        // Seen IDs must appear only after all unseen IDs
        val seenIndices = firstBatch.mapIndexedNotNull { idx, item ->
            if (item.id == "short_1" || item.id == "short_2") idx else null
        }
        assertTrue(seenIndices.all { it >= 5 })
        // Different seeds produce rotated ordering
        assertTrue(firstBatch.map { it.id } != secondBatch.map { it.id })
    }

    @Test
    fun selectOrderedShortFormats_prioritizes720pOver360pAndAvoids4kWaste() {
        val detail = com.araafgamer17.yt.data.newpipe.StreamDetail(
            url = "https://www.youtube.com/shorts/shortQuality1",
            title = "Vertical Short",
            channelName = "Creator",
            channelUrl = "https://www.youtube.com/@creator",
            channelAvatarUrl = "",
            subscriberCount = -1L,
            thumbnailUrl = "",
            description = "",
            durationSeconds = 30L,
            viewCount = 1000L,
            likeCount = 50L,
            uploadDateText = "",
            videoStreams = listOf(
                com.araafgamer17.yt.data.newpipe.StreamFormatOption(
                    id = "4k",
                    label = "2160p",
                    mimeType = "video/mp4",
                    url = "https://cdn.example/2160.mp4",
                    kind = com.araafgamer17.yt.data.newpipe.StreamKind.ADAPTIVE_MERGED,
                    resolution = "2160p"
                ),
                com.araafgamer17.yt.data.newpipe.StreamFormatOption(
                    id = "360_prog",
                    label = "360p",
                    mimeType = "video/mp4",
                    url = "https://cdn.example/360.mp4",
                    kind = com.araafgamer17.yt.data.newpipe.StreamKind.PROGRESSIVE,
                    resolution = "360p"
                ),
                com.araafgamer17.yt.data.newpipe.StreamFormatOption(
                    id = "1080_adap",
                    label = "1080p",
                    mimeType = "video/mp4",
                    url = "https://cdn.example/1080.mp4",
                    pairedAudioUrl = "https://cdn.example/audio.m4a",
                    kind = com.araafgamer17.yt.data.newpipe.StreamKind.ADAPTIVE_MERGED,
                    resolution = "1080p60"
                ),
                com.araafgamer17.yt.data.newpipe.StreamFormatOption(
                    id = "720_adap",
                    label = "720p",
                    mimeType = "video/mp4",
                    url = "https://cdn.example/720.mp4",
                    pairedAudioUrl = "https://cdn.example/audio.m4a",
                    kind = com.araafgamer17.yt.data.newpipe.StreamKind.ADAPTIVE_MERGED,
                    resolution = "720p60"
                ),
                com.araafgamer17.yt.data.newpipe.StreamFormatOption(
                    id = "blank_url",
                    label = "720p",
                    mimeType = "video/mp4",
                    url = "",
                    kind = com.araafgamer17.yt.data.newpipe.StreamKind.PROGRESSIVE,
                    resolution = "720p"
                )
            ),
            audioStreams = emptyList(),
            subtitles = emptyList(),
            relatedVideos = emptyList()
        )

        val hd720Order = com.araafgamer17.yt.ui.screens.selectOrderedShortFormats(
            detail,
            com.araafgamer17.yt.ui.screens.ShortQualityTier.HD_720
        )
        // Blank URL filtered out; 720p adaptive picked first ahead of 360p progressive and 2160p 4K
        assertTrue(hd720Order.none { it.url.isBlank() })
        assertEquals(listOf("720_adap", "1080_adap", "360_prog", "4k"), hd720Order.map { it.id })

        val fhd1080Order = com.araafgamer17.yt.ui.screens.selectOrderedShortFormats(
            detail,
            com.araafgamer17.yt.ui.screens.ShortQualityTier.FHD_1080
        )
        assertEquals("1080_adap", fhd1080Order.first().id)

        assertEquals(
            com.araafgamer17.yt.ui.screens.ShortQualityTier.FHD_1080,
            com.araafgamer17.yt.ui.screens.nextShortQuality(com.araafgamer17.yt.ui.screens.ShortQualityTier.HD_720)
        )
        assertEquals(
            com.araafgamer17.yt.ui.screens.ShortQualityTier.SAVER_480,
            com.araafgamer17.yt.ui.screens.nextShortQuality(com.araafgamer17.yt.ui.screens.ShortQualityTier.FHD_1080)
        )
        assertEquals(
            com.araafgamer17.yt.ui.screens.ShortQualityTier.HD_720,
            com.araafgamer17.yt.ui.screens.nextShortQuality(com.araafgamer17.yt.ui.screens.ShortQualityTier.SAVER_480)
        )
    }
}
