package com.araafgamer17.yt.data.download

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.LameGlobalFlags
import de.sciss.jump3r.mp3.MPEGMode
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.OutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

object MediaContainerConverter {

    private val AAC_SAMPLE_RATES = intArrayOf(
        96000, 88200, 64000, 48000, 44100, 32000,
        24000, 22050, 16000, 12000, 11025, 8000, 7350
    )

    suspend fun muxStreams(
        videoFile: File?,
        audioFile: File?,
        outputFile: File,
        outputFormat: Int
    ) {
        val videoExtractor = if (videoFile != null) MediaExtractor() else null
        val audioExtractor = if (audioFile != null) MediaExtractor() else null
        var muxer: MediaMuxer? = null
        try {
            var videoTrackIdx: Int? = null
            var audioTrackIdx: Int? = null
            var maxSampleBytes = 512 * 1024

            if (videoExtractor != null && videoFile != null) {
                videoExtractor.setDataSource(videoFile.absolutePath)
                videoTrackIdx = findTrackIndex(videoExtractor, "video/")
                    ?: error("No video track found in stream")
                videoExtractor.selectTrack(videoTrackIdx)
            }
            if (audioExtractor != null && audioFile != null) {
                audioExtractor.setDataSource(audioFile.absolutePath)
                audioTrackIdx = findTrackIndex(audioExtractor, "audio/")
                    ?: if (videoExtractor == null) error("No audio track found in stream") else null
                if (audioTrackIdx != null) {
                    audioExtractor.selectTrack(audioTrackIdx)
                }
            }

            muxer = MediaMuxer(outputFile.absolutePath, outputFormat)

            var muxVideoTrack = -1
            if (videoExtractor != null && videoTrackIdx != null) {
                val videoFormat = videoExtractor.getTrackFormat(videoTrackIdx)
                muxVideoTrack = muxer.addTrack(videoFormat)
                if (videoFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    maxSampleBytes = maxOf(maxSampleBytes, videoFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                }
            }

            var muxAudioTrack = -1
            if (audioExtractor != null && audioTrackIdx != null) {
                val audioFormat = audioExtractor.getTrackFormat(audioTrackIdx)
                if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    maxSampleBytes = maxOf(maxSampleBytes, audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                }
                muxAudioTrack = muxer.addTrack(audioFormat)
            }

            if (muxVideoTrack < 0 && muxAudioTrack < 0) {
                error("No tracks could be added to muxer")
            }

            muxer.start()
            val buffer = ByteBuffer.allocate(maxOf(2 * 1024 * 1024, maxSampleBytes))
            val bufferInfo = MediaCodec.BufferInfo()

            if (videoExtractor != null && muxVideoTrack >= 0) {
                copySamples(videoExtractor, muxer, muxVideoTrack, buffer, bufferInfo)
            }
            if (audioExtractor != null && muxAudioTrack >= 0) {
                copySamples(audioExtractor, muxer, muxAudioTrack, buffer, bufferInfo)
            }

            muxer.stop()
        } finally {
            runCatching { muxer?.release() }
            runCatching { videoExtractor?.release() }
            runCatching { audioExtractor?.release() }
        }
    }

    /**
     * Rewrites the EBML DocType header of a WebM file from "webm" to "matroska"
     * and updates the top-level EBML Header element size VINT so the resulting
     * .mkv file is valid Matroska without re-encoding video or audio frames.
     */
    fun convertWebmToMkv(webmFile: File, mkvFile: File) {
        FileInputStream(webmFile).use { input ->
            val probe = ByteArray(512)
            val probeRead = input.read(probe)
            if (probeRead < 16) error("Invalid WebM header")

            // Verify EBML magic 1A 45 DF A3
            if (probe[0] != 0x1A.toByte() ||
                probe[1] != 0x45.toByte() ||
                probe[2] != 0xDF.toByte() ||
                probe[3] != 0xA3.toByte()
            ) {
                error("Missing EBML header signature")
            }

            val firstSizeByte = probe[4].toInt() and 0xFF
            val vintLen = Integer.numberOfLeadingZeros(firstSizeByte) - 24 + 1
            if (vintLen !in 1..8 || 4 + vintLen >= probeRead) {
                error("Unsupported EBML VINT header size")
            }

            var headerSize = (firstSizeByte and ((1 shl (8 - vintLen)) - 1)).toLong()
            for (i in 1 until vintLen) {
                headerSize = (headerSize shl 8) or (probe[4 + i].toLong() and 0xFFL)
            }
            val headerEndOffset = (4 + vintLen + headerSize).toInt().coerceAtMost(probeRead)

            // Locate DocType element: 42 82 84 "webm"
            var docTypeIdx = -1
            for (i in (4 + vintLen) until (headerEndOffset - 6)) {
                if (probe[i] == 0x42.toByte() &&
                    probe[i + 1] == 0x82.toByte() &&
                    probe[i + 2] == 0x84.toByte() &&
                    probe[i + 3] == 'w'.code.toByte() &&
                    probe[i + 4] == 'e'.code.toByte() &&
                    probe[i + 5] == 'b'.code.toByte() &&
                    probe[i + 6] == 'm'.code.toByte()
                ) {
                    docTypeIdx = i
                    break
                }
            }
            if (docTypeIdx < 0) error("DocType 'webm' element not found in EBML header")

            val matroskaBytes = "matroska".toByteArray(Charsets.US_ASCII)
            val sizeDelta = matroskaBytes.size - 4 // +4 bytes
            val newHeaderSize = headerSize + sizeDelta

            // Re-encode EBML header size into the same VINT length if possible (otherwise expand)
            val maxForSameVint = (1L shl (7 * vintLen)) - 2L
            val newSizeBytes = if (newHeaderSize <= maxForSameVint) {
                encodeEbmlVint(newHeaderSize, vintLen)
            } else {
                encodeEbmlVint(newHeaderSize, vintLen + 1)
            }

            FileOutputStream(mkvFile).use { output ->
                // 1. EBML magic (4 bytes)
                output.write(probe, 0, 4)
                // 2. Updated EBML header size VINT
                output.write(newSizeBytes)
                // 3. Bytes from after old size VINT up to DocType element
                val afterOldVint = 4 + vintLen
                output.write(probe, afterOldVint, docTypeIdx - afterOldVint)
                // 4. Updated DocType: 42 82 88 "matroska"
                output.write(byteArrayOf(0x42.toByte(), 0x82.toByte(), (0x80 or matroskaBytes.size).toByte()))
                output.write(matroskaBytes)
                // 5. Remainder of probed bytes after "webm"
                val afterWebm = docTypeIdx + 7
                if (afterWebm < probeRead) {
                    output.write(probe, afterWebm, probeRead - afterWebm)
                }
                // 6. Stream the rest of the Segment payload
                val copyBuf = ByteArray(64 * 1024)
                while (true) {
                    val r = input.read(copyBuf)
                    if (r == -1) break
                    output.write(copyBuf, 0, r)
                }
            }
        }
    }

    internal fun encodeEbmlVint(value: Long, byteLength: Int): ByteArray {
        val out = ByteArray(byteLength)
        var v = value
        for (i in byteLength - 1 downTo 0) {
            out[i] = (v and 0xFFL).toByte()
            v = v ushr 8
        }
        val marker = 1 shl (8 - byteLength)
        out[0] = (out[0].toInt() or marker).toByte()
        return out
    }

    /**
     * Extracts AAC frames from an MP4/M4A container and wraps each frame with a 7-byte ADTS header.
     */
    suspend fun extractM4aToAdtsAac(m4aFile: File, aacFile: File) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(m4aFile.absolutePath)
            val audioTrack = findTrackIndex(extractor, "audio/")
                ?: error("No audio track found in MP4/M4A source")
            extractor.selectTrack(audioTrack)
            val format = extractor.getTrackFormat(audioTrack)

            var profile = 1 // AAC LC (object type 2 -> profile 1)
            var freqIndex = 4 // 44100 Hz default
            var channelConfig = 2

            val csd0 = if (format.containsKey("csd-0")) format.getByteBuffer("csd-0") else null
            if (csd0 != null && csd0.remaining() >= 2) {
                val b0 = csd0.get(csd0.position()).toInt() and 0xFF
                val b1 = csd0.get(csd0.position() + 1).toInt() and 0xFF
                val audioObjectType = (b0 ushr 3) and 0x1F
                if (audioObjectType in 1..4) profile = audioObjectType - 1
                freqIndex = ((b0 and 0x07) shl 1) or ((b1 ushr 7) and 0x01)
                channelConfig = (b1 ushr 3) and 0x0F
            } else {
                val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                } else 44100
                freqIndex = AAC_SAMPLE_RATES.indexOf(sampleRate).takeIf { it >= 0 } ?: 4
                channelConfig = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                } else 2
            }

            val maxInput = if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
            } else 256 * 1024
            val buffer = ByteBuffer.allocate(maxOf(256 * 1024, maxInput))
            val rawArray = ByteArray(buffer.capacity())
            val ctx = currentCoroutineContext()

            FileOutputStream(aacFile).use { out ->
                while (true) {
                    ctx.ensureActive()
                    buffer.clear()
                    val sampleSize = extractor.readSampleData(buffer, 0)
                    if (sampleSize < 0) break
                    val adts = buildAdtsHeader(sampleSize + 7, profile, freqIndex, channelConfig)
                    out.write(adts)
                    buffer.limit(sampleSize)
                    buffer.position(0)
                    buffer.get(rawArray, 0, sampleSize)
                    out.write(rawArray, 0, sampleSize)
                    extractor.advance()
                }
            }
        } finally {
            runCatching { extractor.release() }
        }
    }

    internal fun buildAdtsHeader(
        packetLength: Int,
        profileMinus1: Int,
        freqIndex: Int,
        channelConfig: Int
    ): ByteArray {
        val header = ByteArray(7)
        header[0] = 0xFF.toByte()
        header[1] = 0xF9.toByte() // MPEG-2/4 ADTS without CRC
        header[2] = (((profileMinus1 and 0x03) shl 6) or
            ((freqIndex and 0x0F) shl 2) or
            ((channelConfig and 0x04) ushr 2)).toByte()
        header[3] = (((channelConfig and 0x03) shl 6) or
            ((packetLength ushr 11) and 0x03)).toByte()
        header[4] = ((packetLength ushr 3) and 0xFF).toByte()
        header[5] = (((packetLength and 0x07) shl 5) or 0x1F).toByte()
        header[6] = 0xFC.toByte()
        return header
    }

    /**
     * Decodes any Android-supported audio stream (AAC, Opus, Vorbis, etc.) to 16-bit PCM WAV.
     */
    suspend fun decodeAudioToWav(sourceFile: File, wavFile: File) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(sourceFile.absolutePath)
            val audioTrack = findTrackIndex(extractor, "audio/")
                ?: error("No audio track found to decode")
            extractor.selectTrack(audioTrack)
            val format = extractor.getTrackFormat(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: error("Missing audio MIME type")

            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            var totalPcmBytes = 0L
            FileOutputStream(wavFile).use { out ->
                out.write(buildWavHeader(sampleRate, channelCount, 0L))

                val info = MediaCodec.BufferInfo()
                var sawInputEos = false
                var sawOutputEos = false
                val ctx = currentCoroutineContext()

                while (!sawOutputEos) {
                    ctx.ensureActive()
                    if (!sawInputEos) {
                        val inIdx = codec.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx) ?: continue
                            inBuf.clear()
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    sampleSize,
                                    extractor.sampleTime.coerceAtLeast(0L),
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = codec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                val pcm = ByteArray(info.size)
                                outBuf.get(pcm)
                                out.write(pcm)
                                totalPcmBytes += pcm.size
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                sawOutputEos = true
                            }
                        }
                    }
                }
            }

            RandomAccessFile(wavFile, "rw").use { raf ->
                raf.seek(0L)
                raf.write(buildWavHeader(sampleRate, channelCount, totalPcmBytes))
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Decodes any Android-supported audio stream directly via MediaCodec and encodes it to
     * genuine 320 kbps highest-quality MPEG-1/2 Layer III (.mp3) without intermediate disk files.
     */
    suspend fun decodeAudioToMp3(
        sourceFile: File,
        mp3File: File,
        bitrateKbps: Int = 320
    ) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        var lame: Lame? = null
        var gfp: LameGlobalFlags? = null
        try {
            extractor.setDataSource(sourceFile.absolutePath)
            val audioTrack = findTrackIndex(extractor, "audio/")
                ?: error("No audio track found to encode to MP3")
            extractor.selectTrack(audioTrack)
            val format = extractor.getTrackFormat(audioTrack)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: error("Missing audio MIME type")

            var sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            } else 44100
            var channelCount = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
            } else 2

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(format, null, null, 0)
            codec.start()

            FileOutputStream(mp3File).use { out ->
                val info = MediaCodec.BufferInfo()
                var sawInputEos = false
                var sawOutputEos = false
                val ctx = currentCoroutineContext()
                var pcmScratch = ByteArray(0)
                var leftBuf = IntArray(0)
                var rightBuf = IntArray(0)
                var mp3OutBuf = ByteArray(16384)

                fun ensureLameInitialized(): Pair<Lame, LameGlobalFlags> {
                    val existingLame = lame
                    val existingGfp = gfp
                    if (existingLame != null && existingGfp != null) return existingLame to existingGfp
                    val (newLame, id3) = createInitializedLame()
                    val flags = createHighQualityMp3Flags(newLame, id3, sampleRate, channelCount, bitrateKbps)
                    lame = newLame
                    gfp = flags
                    return newLame to flags
                }

                while (!sawOutputEos) {
                    ctx.ensureActive()
                    if (!sawInputEos) {
                        val inIdx = codec.dequeueInputBuffer(10_000L)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx) ?: continue
                            inBuf.clear()
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                sawInputEos = true
                            } else {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    sampleSize,
                                    extractor.sampleTime.coerceAtLeast(0L),
                                    0
                                )
                                extractor.advance()
                            }
                        }
                    }

                    val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = codec.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                            }
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && info.size > 0) {
                                outBuf.position(info.offset)
                                outBuf.limit(info.offset + info.size)
                                if (pcmScratch.size < info.size) pcmScratch = ByteArray(info.size)
                                outBuf.get(pcmScratch, 0, info.size)

                                val (enc, flags) = ensureLameInitialized()
                                val ch = channelCount.coerceAtLeast(1)
                                val bytesPerFrame = ch * 2
                                val nSamples = info.size / bytesPerFrame
                                if (nSamples > 0) {
                                    if (leftBuf.size < nSamples) leftBuf = IntArray(nSamples)
                                    if (rightBuf.size < nSamples) rightBuf = IntArray(nSamples)
                                    deinterleavePcm16ToInt32(pcmScratch, nSamples, ch, leftBuf, rightBuf)
                                    val neededMp3Buf = maxOf(16384, nSamples * 2 + 7200)
                                    if (mp3OutBuf.size < neededMp3Buf) mp3OutBuf = ByteArray(neededMp3Buf)

                                    val encoded = enc.lame_encode_buffer_int(
                                        flags,
                                        leftBuf,
                                        rightBuf,
                                        nSamples,
                                        mp3OutBuf,
                                        0,
                                        mp3OutBuf.size
                                    )
                                    if (encoded > 0) {
                                        out.write(mp3OutBuf, 0, encoded)
                                    }
                                }
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                sawOutputEos = true
                            }
                        }
                    }
                }

                val enc = lame
                val flags = gfp
                if (enc != null && flags != null) {
                    val flushed = enc.lame_encode_flush(flags, mp3OutBuf, 0, mp3OutBuf.size)
                    if (flushed > 0) {
                        out.write(mp3OutBuf, 0, flushed)
                    }
                }
            }
        } finally {
            val enc = lame
            val flags = gfp
            if (enc != null && flags != null) {
                runCatching { enc.lame_close(flags) }
            }
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    /**
     * Encodes raw 16-bit signed little-endian PCM frames into 320 kbps highest-quality MP3.
     */
    fun encodePcm16ToMp3(
        pcmBytes: ByteArray,
        sampleRate: Int,
        channels: Int,
        output: OutputStream,
        bitrateKbps: Int = 320
    ) {
        val (lame, id3) = createInitializedLame()
        val gfp = createHighQualityMp3Flags(lame, id3, sampleRate, channels, bitrateKbps)
        try {
            val ch = channels.coerceAtLeast(1)
            val totalSamples = pcmBytes.size / (ch * 2)
            val left = IntArray(totalSamples)
            val right = IntArray(totalSamples)
            deinterleavePcm16ToInt32(pcmBytes, totalSamples, ch, left, right)

            val chunkSize = 1152 * 4
            val mp3Buf = ByteArray(chunkSize * 2 + 7200)
            var offset = 0
            while (offset < totalSamples) {
                val count = minOf(chunkSize, totalSamples - offset)
                val lSlice = left.copyOfRange(offset, offset + count)
                val rSlice = right.copyOfRange(offset, offset + count)
                val written = lame.lame_encode_buffer_int(gfp, lSlice, rSlice, count, mp3Buf, 0, mp3Buf.size)
                if (written > 0) output.write(mp3Buf, 0, written)
                offset += count
            }
            val flushed = lame.lame_encode_flush(gfp, mp3Buf, 0, mp3Buf.size)
            if (flushed > 0) output.write(mp3Buf, 0, flushed)
        } finally {
            runCatching { lame.lame_close(gfp) }
        }
    }

    private fun createInitializedLame(): Pair<Lame, ID3Tag> {
        val lame = Lame()
        val ga = GainAnalysis()
        val bs = BitStream()
        val p = Presets()
        val qupvt = QuantizePVT()
        val qu = Quantize()
        val vbr = VBRTag()
        val ver = Version()
        val id3 = ID3Tag()
        val rv = Reservoir()
        val tak = Takehiro()
        val mpg = MPGLib()
        val intf = Interface()
        val common = Common()

        lame.setModules(ga, bs, p, qupvt, qu, vbr, ver, id3, mpg)
        bs.setModules(ga, mpg, ver, vbr)
        id3.setModules(bs, ver)
        p.setModules(lame)
        qu.setModules(bs, rv, qupvt, tak)
        qupvt.setModules(tak, rv, lame.enc.psy)
        rv.setModules(bs)
        tak.setModules(qupvt)
        vbr.setModules(lame, bs, ver)
        intf.setModules(vbr, common)
        mpg.setModules(intf, common)
        return lame to id3
    }

    private fun createHighQualityMp3Flags(
        lame: Lame,
        id3: ID3Tag,
        sampleRate: Int,
        channels: Int,
        bitrateKbps: Int
    ): LameGlobalFlags {
        val safeChannels = if (channels <= 1) 1 else 2
        val safeRate = sampleRate.coerceIn(8000, 48000)
        val gfp = lame.lame_init()
        id3.id3tag_init(gfp)
        gfp.num_channels = safeChannels
        gfp.in_samplerate = safeRate
        gfp.out_samplerate = safeRate
        gfp.brate = bitrateKbps.coerceIn(32, 320)
        gfp.quality = 0 // 0 = highest LAME quality algorithm
        gfp.mode = if (safeChannels == 1) MPEGMode.MONO else MPEGMode.STEREO
        gfp.bWriteVbrTag = false
        val status = lame.lame_init_params(gfp)
        if (status < 0) error("Failed to initialize MP3 encoder (code=$status)")
        return gfp
    }

    private fun deinterleavePcm16ToInt32(
        pcm: ByteArray,
        sampleFrames: Int,
        channels: Int,
        leftOut: IntArray,
        rightOut: IntArray
    ) {
        val step = channels * 2
        var idx = 0
        for (i in 0 until sampleFrames) {
            val l16 = ((pcm[idx].toInt() and 0xFF) or (pcm[idx + 1].toInt() shl 8)).toShort()
            val l32 = l16.toInt() shl 16
            leftOut[i] = l32
            rightOut[i] = if (channels >= 2) {
                val r16 = ((pcm[idx + 2].toInt() and 0xFF) or (pcm[idx + 3].toInt() shl 8)).toShort()
                r16.toInt() shl 16
            } else {
                l32
            }
            idx += step
        }
    }

    internal fun buildWavHeader(sampleRate: Int, channels: Int, pcmDataBytes: Long): ByteArray {
        val safeChannels = channels.coerceAtLeast(1)
        val safeRate = sampleRate.coerceAtLeast(8000)
        val byteRate = safeRate * safeChannels * 2L
        val blockAlign = (safeChannels * 2).toShort()
        val riffChunkSize = (36L + pcmDataBytes).coerceAtMost(0xFFFFFFFFL).toInt()
        val subChunk2Size = pcmDataBytes.coerceAtMost(0xFFFFFFFFL).toInt()

        return ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(riffChunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM fmt chunk size
            putShort(1) // AudioFormat = 1 (PCM)
            putShort(safeChannels.toShort())
            putInt(safeRate)
            putInt(byteRate.toInt())
            putShort(blockAlign)
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(subChunk2Size)
        }.array()
    }

    private fun findTrackIndex(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private suspend fun copySamples(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        muxTrackIndex: Int,
        buffer: ByteBuffer,
        bufferInfo: MediaCodec.BufferInfo
    ) {
        val ctx = currentCoroutineContext()
        while (true) {
            ctx.ensureActive()
            buffer.clear()
            val sampleSize = extractor.readSampleData(buffer, 0)
            if (sampleSize < 0) break
            val extractorFlags = extractor.sampleFlags
            var codecFlags = 0
            if ((extractorFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_KEY_FRAME
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                (extractorFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0
            ) {
                codecFlags = codecFlags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
            }
            bufferInfo.offset = 0
            bufferInfo.size = sampleSize
            bufferInfo.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
            bufferInfo.flags = codecFlags
            muxer.writeSampleData(muxTrackIndex, buffer, bufferInfo)
            extractor.advance()
        }
    }
}
