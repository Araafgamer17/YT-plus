package com.araafgamer17.yt.data.download

import android.content.ContentValues
import android.content.Context
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.net.toUri
import com.araafgamer17.yt.data.local.DownloadDao
import com.araafgamer17.yt.data.local.DownloadedVideoEntity
import com.araafgamer17.yt.data.local.PreferencesRepository
import com.araafgamer17.yt.data.newpipe.ActiveDownload
import com.araafgamer17.yt.data.newpipe.OkHttpDownloader
import com.araafgamer17.yt.data.newpipe.StreamDetail
import com.araafgamer17.yt.data.newpipe.StreamFormatOption
import com.araafgamer17.yt.data.newpipe.StreamKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class VideoDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val preferencesRepository: PreferencesRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpDownloader.sharedClient

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val _activeDownloads = MutableStateFlow<Map<String, ActiveDownload>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, ActiveDownload>> = _activeDownloads.asStateFlow()

    /**
     * External app temp folder:
     * 0/Android/data/com.araafgamer17.yt/files/temp
     */
    val tempDir: File by lazy {
        (context.getExternalFilesDir("temp") ?: File(context.filesDir, "temp")).apply {
            mkdirs()
            val nomedia = File(this, ".nomedia")
            if (!nomedia.exists()) runCatching { nomedia.createNewFile() }
        }
    }

    private val thumbsDir: File by lazy {
        (context.getExternalFilesDir("thumbs") ?: File(context.filesDir, "thumbs")).apply {
            mkdirs()
            val nomedia = File(this, ".nomedia")
            if (!nomedia.exists()) runCatching { nomedia.createNewFile() }
        }
    }

    init {
        tempDir
    }

    companion object {
        fun isMediaAccessible(context: Context, pathOrUri: String): Boolean {
            if (pathOrUri.isBlank()) return false
            return if (pathOrUri.startsWith("content://")) {
                runCatching {
                    context.contentResolver.openAssetFileDescriptor(pathOrUri.toUri(), "r")?.use { true } ?: false
                }.getOrDefault(false)
            } else {
                File(pathOrUri).exists()
            }
        }

        fun isDirectRootYtPlusWritable(): Boolean {
            return runCatching {
                @Suppress("DEPRECATION")
                val root = File(Environment.getExternalStorageDirectory(), "YT+")
                (root.exists() || root.mkdirs()) && root.canWrite()
            }.getOrDefault(false)
        }

        fun resolveSavePathLabel(downloadFolderLabel: String): String {
            return when {
                downloadFolderLabel.isNotBlank() -> "/storage/emulated/0/$downloadFolderLabel/video & audio"
                isDirectRootYtPlusWritable() -> "/storage/emulated/0/YT+/video & audio"
                else -> "Download/YT+/video & audio"
            }
        }
    }

    fun startDownload(
        detail: StreamDetail,
        format: StreamFormatOption,
        targetExtension: String? = null,
        onComplete: (Result<DownloadedVideoEntity>) -> Unit = {}
    ) {
        if (activeJobs.containsKey(detail.url)) return

        val requestedExt = targetExtension?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotBlank() && it != "auto" }
        val resolvedFormat = resolveCompatibleSourceFormat(detail, format, requestedExt)
        val ext = resolveTargetExtension(resolvedFormat, requestedExt)
        val finalMimeType = mimeTypeForExtension(ext, resolvedFormat.isAudioOnly)
        val displayQuality = buildDisplayQualityLabel(resolvedFormat, ext)

        val initial = ActiveDownload(
            videoUrl = detail.url,
            title = detail.title,
            channelName = detail.channelName,
            qualityLabel = displayQuality,
            isAudioOnly = resolvedFormat.isAudioOnly,
            statusText = "Connecting..."
        )
        _activeDownloads.update { it + (detail.url to initial) }

        val job = scope.launch {
            try {
                val safeKey = sha256Short(detail.url)
                val stagedTempFile = File(tempDir, "staged_$safeKey.$ext")

                if (resolvedFormat.isAudioOnly) {
                    prepareAudioFileInTemp(
                        detailUrl = detail.url,
                        safeKey = safeKey,
                        format = resolvedFormat,
                        targetExt = ext,
                        stagedTempFile = stagedTempFile
                    )
                } else {
                    prepareVideoFileInTemp(
                        detailUrl = detail.url,
                        safeKey = safeKey,
                        format = resolvedFormat,
                        targetExt = ext,
                        stagedTempFile = stagedTempFile
                    )
                }

                updateDownloadProgress(detail.url, 0.98f, "Saving to YT+...")

                val displayBase = sanitizeFileName(detail.title, displayQuality)
                val finalFileName = "$displayBase.$ext"
                val fileSize = stagedTempFile.length()
                val subFolder = if (resolvedFormat.isAudioOnly) "audio" else "video"

                val savedLocation = exportTempFileToYtPlusFolder(
                    sourceFile = stagedTempFile,
                    fileName = finalFileName,
                    mimeType = finalMimeType,
                    subFolder = subFolder,
                    fallbackKey = safeKey,
                    ext = ext
                )
                stagedTempFile.delete()

                val thumbFile = downloadThumbnail(detail.thumbnailUrl, safeKey)

                val entity = DownloadedVideoEntity(
                    videoUrl = detail.url,
                    title = detail.title,
                    channelName = detail.channelName,
                    channelUrl = detail.channelUrl,
                    localMediaPath = savedLocation,
                    localThumbPath = thumbFile?.absolutePath,
                    durationSeconds = detail.durationSeconds,
                    fileSizeBytes = fileSize,
                    qualityLabel = displayQuality,
                    isAudioOnly = resolvedFormat.isAudioOnly
                )
                downloadDao.upsert(entity)
                _activeDownloads.update { it - detail.url }
                onComplete(Result.success(entity))
            } catch (e: CancellationException) {
                _activeDownloads.update { it - detail.url }
                cleanupPartFiles(detail.url)
                onComplete(Result.failure(e))
            } catch (e: Exception) {
                _activeDownloads.update { it - detail.url }
                cleanupPartFiles(detail.url)
                onComplete(Result.failure(e))
            } finally {
                activeJobs.remove(detail.url)
            }
        }
        activeJobs[detail.url] = job
    }

    private suspend fun prepareAudioFileInTemp(
        detailUrl: String,
        safeKey: String,
        format: StreamFormatOption,
        targetExt: String,
        stagedTempFile: File
    ) {
        val rawPart = File(tempDir, "media_${safeKey}_raw.part")
        downloadUrlToFile(
            url = format.url,
            outFile = rawPart,
            videoKey = detailUrl,
            progressStart = 0f,
            progressSpan = 0.85f,
            labelPrefix = "Audio"
        )

        if (stagedTempFile.exists()) stagedTempFile.delete()

        when (targetExt) {
            "mp3" -> {
                updateDownloadProgress(detailUrl, 0.88f, "Encoding MP3 (320 kbps)...")
                MediaContainerConverter.decodeAudioToMp3(rawPart, stagedTempFile, bitrateKbps = 320)
                rawPart.delete()
            }
            "wav" -> {
                updateDownloadProgress(detailUrl, 0.90f, "Converting to WAV...")
                MediaContainerConverter.decodeAudioToWav(rawPart, stagedTempFile)
                rawPart.delete()
            }
            "aac" -> {
                updateDownloadProgress(detailUrl, 0.90f, "Extracting AAC...")
                MediaContainerConverter.extractM4aToAdtsAac(rawPart, stagedTempFile)
                rawPart.delete()
            }
            "ogg" -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    updateDownloadProgress(detailUrl, 0.90f, "Packaging OGG...")
                    MediaContainerConverter.muxStreams(
                        videoFile = null,
                        audioFile = rawPart,
                        outputFile = stagedTempFile,
                        outputFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG
                    )
                    rawPart.delete()
                } else {
                    moveOrCopy(rawPart, stagedTempFile)
                }
            }
            "webm", "opus" -> {
                if (format.mimeType.contains("webm", ignoreCase = true)) {
                    moveOrCopy(rawPart, stagedTempFile)
                } else {
                    updateDownloadProgress(detailUrl, 0.90f, "Muxing WebM...")
                    MediaContainerConverter.muxStreams(
                        videoFile = null,
                        audioFile = rawPart,
                        outputFile = stagedTempFile,
                        outputFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
                    )
                    rawPart.delete()
                }
            }
            else -> { // m4a
                if (format.mimeType.contains("mp4", ignoreCase = true) || format.mimeType.contains("m4a", ignoreCase = true)) {
                    moveOrCopy(rawPart, stagedTempFile)
                } else {
                    updateDownloadProgress(detailUrl, 0.90f, "Muxing M4A...")
                    MediaContainerConverter.muxStreams(
                        videoFile = null,
                        audioFile = rawPart,
                        outputFile = stagedTempFile,
                        outputFormat = MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                    )
                    rawPart.delete()
                }
            }
        }
    }

    private suspend fun prepareVideoFileInTemp(
        detailUrl: String,
        safeKey: String,
        format: StreamFormatOption,
        targetExt: String,
        stagedTempFile: File
    ) {
        if (stagedTempFile.exists()) stagedTempFile.delete()

        if (format.kind == StreamKind.ADAPTIVE_MERGED && !format.pairedAudioUrl.isNullOrBlank()) {
            val videoPart = File(tempDir, "media_${safeKey}_v.part")
            val audioPart = File(tempDir, "media_${safeKey}_a.part")
            val muxPart = File(tempDir, "media_${safeKey}_mux.part")

            downloadUrlToFile(
                url = format.url,
                outFile = videoPart,
                videoKey = detailUrl,
                progressStart = 0f,
                progressSpan = 0.72f,
                labelPrefix = "Video"
            )
            downloadUrlToFile(
                url = format.pairedAudioUrl,
                outFile = audioPart,
                videoKey = detailUrl,
                progressStart = 0.72f,
                progressSpan = 0.16f,
                labelPrefix = "Audio"
            )

            updateDownloadProgress(detailUrl, 0.92f, "Muxing ${targetExt.uppercase(Locale.ROOT)}...")
            val muxFormat = when (targetExt) {
                "webm", "mkv" -> MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
                "3gp" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_3GPP
                } else {
                    MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                }
                else -> MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            }

            if (targetExt == "mkv") {
                MediaContainerConverter.muxStreams(videoPart, audioPart, muxPart, muxFormat)
                updateDownloadProgress(detailUrl, 0.96f, "Writing MKV header...")
                MediaContainerConverter.convertWebmToMkv(muxPart, stagedTempFile)
                muxPart.delete()
            } else {
                MediaContainerConverter.muxStreams(videoPart, audioPart, stagedTempFile, muxFormat)
            }
            videoPart.delete()
            audioPart.delete()
        } else {
            val rawPart = File(tempDir, "media_${safeKey}_raw.part")
            downloadUrlToFile(
                url = format.url,
                outFile = rawPart,
                videoKey = detailUrl,
                progressStart = 0f,
                progressSpan = 0.88f,
                labelPrefix = "Video"
            )
            val sourceIsWebm = format.mimeType.contains("webm", ignoreCase = true)
            when (targetExt) {
                "mkv" -> {
                    if (sourceIsWebm) {
                        updateDownloadProgress(detailUrl, 0.94f, "Converting to MKV...")
                        MediaContainerConverter.convertWebmToMkv(rawPart, stagedTempFile)
                        rawPart.delete()
                    } else {
                        val muxPart = File(tempDir, "media_${safeKey}_mux.part")
                        MediaContainerConverter.muxStreams(rawPart, rawPart, muxPart, MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM)
                        MediaContainerConverter.convertWebmToMkv(muxPart, stagedTempFile)
                        muxPart.delete()
                        rawPart.delete()
                    }
                }
                "3gp" -> {
                    if (format.mimeType.contains("3gp", ignoreCase = true)) {
                        moveOrCopy(rawPart, stagedTempFile)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        updateDownloadProgress(detailUrl, 0.94f, "Muxing 3GP...")
                        MediaContainerConverter.muxStreams(rawPart, rawPart, stagedTempFile, MediaMuxer.OutputFormat.MUXER_OUTPUT_3GPP)
                        rawPart.delete()
                    } else {
                        moveOrCopy(rawPart, stagedTempFile)
                    }
                }
                else -> moveOrCopy(rawPart, stagedTempFile)
            }
        }
    }

    private fun resolveCompatibleSourceFormat(
        detail: StreamDetail,
        selected: StreamFormatOption,
        requestedExt: String?
    ): StreamFormatOption {
        if (requestedExt == null) return selected

        if (selected.isAudioOnly) {
            return when (requestedExt) {
                "mp3", "wav" -> {
                    detail.audioStreams.maxByOrNull { it.bitrateKbps } ?: selected
                }
                "ogg", "webm", "opus" -> {
                    detail.audioStreams
                        .filter { it.mimeType.contains("webm", ignoreCase = true) }
                        .maxByOrNull { it.bitrateKbps }
                        ?: selected
                }
                "m4a", "aac" -> {
                    detail.audioStreams
                        .filter { it.mimeType.contains("mp4", ignoreCase = true) || it.mimeType.contains("m4a", ignoreCase = true) }
                        .maxByOrNull { it.bitrateKbps }
                        ?: selected
                }
                else -> detail.audioStreams.maxByOrNull { it.bitrateKbps } ?: selected
            }
        }

        val targetRes = selected.resolution
        return when (requestedExt) {
            "mkv", "webm" -> {
                detail.videoStreams.firstOrNull {
                    it.isDownloadable && it.resolution == targetRes && it.mimeType.contains("webm", ignoreCase = true)
                } ?: detail.videoStreams.firstOrNull {
                    it.isDownloadable && it.mimeType.contains("webm", ignoreCase = true)
                } ?: selected
            }
            "3gp" -> {
                detail.videoStreams.firstOrNull {
                    it.isDownloadable && it.mimeType.contains("3gp", ignoreCase = true)
                } ?: selected
            }
            "mp4" -> {
                detail.videoStreams.firstOrNull {
                    it.isDownloadable && it.resolution == targetRes && it.mimeType.contains("mp4", ignoreCase = true)
                } ?: detail.videoStreams.firstOrNull {
                    it.isDownloadable && it.mimeType.contains("mp4", ignoreCase = true)
                } ?: selected
            }
            else -> selected
        }
    }

    private fun resolveTargetExtension(format: StreamFormatOption, requestedExt: String?): String {
        if (requestedExt != null) {
            if (requestedExt == "ogg" && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                return "webm"
            }
            return requestedExt
        }
        val mime = format.mimeType.lowercase(Locale.ROOT)
        return when {
            format.isAudioOnly && mime.contains("webm") -> "webm"
            format.isAudioOnly -> "m4a"
            mime.contains("3gpp") -> "3gp"
            mime.contains("webm") && (format.kind != StreamKind.ADAPTIVE_MERGED || format.pairedAudioMimeType?.contains("webm", ignoreCase = true) == true) -> "webm"
            else -> "mp4"
        }
    }

    private fun mimeTypeForExtension(ext: String, isAudioOnly: Boolean): String = when (ext) {
        "mp3" -> "audio/mpeg"
        "mkv" -> "video/x-matroska"
        "webm" -> if (isAudioOnly) "audio/webm" else "video/webm"
        "3gp" -> "video/3gpp"
        "ogg" -> "audio/ogg"
        "opus" -> "audio/opus"
        "aac" -> "audio/aac"
        "wav" -> "audio/wav"
        "m4a" -> "audio/mp4"
        else -> if (isAudioOnly) "audio/mp4" else "video/mp4"
    }

    private fun buildDisplayQualityLabel(format: StreamFormatOption, ext: String): String {
        if (ext == "mp3") {
            return "320kbps • MP3"
        }
        val base = format.resolution.ifBlank {
            if (format.bitrateKbps > 0) "${format.bitrateKbps}kbps"
            else if (format.isAudioOnly) "Audio"
            else "Video"
        }
        return "$base • ${ext.uppercase(Locale.ROOT)}"
    }

    private fun moveOrCopy(src: File, dst: File) {
        if (dst.exists()) dst.delete()
        if (!src.renameTo(dst)) {
            src.copyTo(dst, overwrite = true)
            src.delete()
        }
    }

    private fun updateDownloadProgress(videoKey: String, progress: Float, statusText: String) {
        _activeDownloads.update { map ->
            val prev = map[videoKey] ?: return@update map
            map + (videoKey to prev.copy(progress = progress, statusText = statusText))
        }
    }

    private suspend fun exportTempFileToYtPlusFolder(
        sourceFile: File,
        fileName: String,
        mimeType: String,
        subFolder: String,
        fallbackKey: String,
        ext: String
    ): String {
        val prefs = runCatching { preferencesRepository.preferencesFlow.first() }.getOrNull()
        val treeUriString = prefs?.downloadTreeUri.orEmpty()

        // 1. User-selected root YT+ folder (/storage/emulated/0/YT+) via SAF OpenDocumentTree
        if (treeUriString.isNotBlank()) {
            val safUri = runCatching {
                saveToSafTreeFolder(
                    treeUri = treeUriString.toUri(),
                    subFolder = subFolder,
                    fileName = fileName,
                    mimeType = mimeType,
                    sourceFile = sourceFile
                )
            }.getOrNull()
            if (safUri != null) return safUri.toString()
        }

        // 2. Direct /storage/emulated/0/YT+/video or /storage/emulated/0/YT+/audio when writable
        @Suppress("DEPRECATION")
        val directRootDir = runCatching {
            val dir = File(Environment.getExternalStorageDirectory(), "YT+/$subFolder")
            if ((dir.exists() || dir.mkdirs()) && dir.canWrite()) dir else null
        }.getOrNull()
        if (directRootDir != null) {
            val targetFile = File(directRootDir, fileName.ifBlank { "media_$fallbackKey.$ext" })
            if (targetFile.exists()) targetFile.delete()
            sourceFile.copyTo(targetFile, overwrite = true)
            return targetFile.absolutePath
        }

        // 3. Scoped storage fallback (Android 10+): MediaStore Download/YT+/video or audio
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val mediaUri = runCatching {
                saveToMediaStoreDownloads(
                    sourceFile = sourceFile,
                    fileName = fileName,
                    mimeType = mimeType,
                    subFolder = subFolder
                )
            }.getOrNull()
            if (mediaUri != null) return mediaUri.toString()
        }

        // 4. App external files fallback
        val fallbackDir = (context.getExternalFilesDir("YT+/$subFolder") ?: File(context.filesDir, "YT+/$subFolder"))
            .apply { mkdirs() }
        val targetFile = File(fallbackDir, fileName.ifBlank { "media_$fallbackKey.$ext" })
        if (targetFile.exists()) targetFile.delete()
        sourceFile.copyTo(targetFile, overwrite = true)
        return targetFile.absolutePath
    }

    private fun saveToSafTreeFolder(
        treeUri: Uri,
        subFolder: String,
        fileName: String,
        mimeType: String,
        sourceFile: File
    ): Uri? {
        val resolver = context.contentResolver
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val targetDirUri = findOrCreateChildDir(treeUri, rootDocId, subFolder) ?: return null
        val docUri = DocumentsContract.createDocument(resolver, targetDirUri, mimeType, fileName) ?: return null
        return try {
            resolver.openOutputStream(docUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, 16 * 1024)
                }
            } ?: error("Cannot open SAF output stream")
            docUri
        } catch (_: Exception) {
            runCatching { DocumentsContract.deleteDocument(resolver, docUri) }
            null
        }
    }

    private fun findOrCreateChildDir(treeUri: Uri, parentDocId: String, dirName: String): Uri? {
        val resolver = context.contentResolver
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            ),
            null,
            null,
            null
        )?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            if (idCol >= 0 && nameCol >= 0 && mimeCol >= 0) {
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameCol)
                    val mime = cursor.getString(mimeCol)
                    if (name.equals(dirName, ignoreCase = true) && mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        return DocumentsContract.buildDocumentUriUsingTree(treeUri, cursor.getString(idCol))
                    }
                }
            }
        }
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
        return DocumentsContract.createDocument(
            resolver,
            parentDocUri,
            DocumentsContract.Document.MIME_TYPE_DIR,
            dirName
        )
    }

    private fun saveToMediaStoreDownloads(
        sourceFile: File,
        fileName: String,
        mimeType: String,
        subFolder: String
    ): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/YT+/$subFolder"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        return try {
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, 16 * 1024)
                }
            } ?: error("Failed to open MediaStore output stream")

            val doneValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
            uri
        } catch (_: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    }

    private suspend fun downloadUrlToFile(
        url: String,
        outFile: File,
        videoKey: String,
        progressStart: Float,
        progressSpan: Float,
        labelPrefix: String
    ) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", OkHttpDownloader.USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}: ${response.message}")
            }
            val body = response.body ?: error("Empty stream response")
            val totalBytes = body.contentLength()

            body.byteStream().use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var downloaded = 0L
                    var lastUpdateAt = 0L
                    val ctx = currentCoroutineContext()
                    while (true) {
                        if (!ctx.isActive) throw CancellationException("Download cancelled")
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read

                        val now = System.currentTimeMillis()
                        if (now - lastUpdateAt > 200L || (totalBytes > 0 && downloaded == totalBytes)) {
                            lastUpdateAt = now
                            val partProgress = if (totalBytes > 0) {
                                (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val overallProgress = (progressStart + partProgress * progressSpan).coerceIn(0f, 1f)
                            val pctText = if (totalBytes > 0) "${(overallProgress * 100).toInt()}%" else "Downloading..."
                            val status = if (labelPrefix.isNotBlank()) "$labelPrefix $pctText" else pctText
                            _activeDownloads.update { map ->
                                val prev = map[videoKey] ?: return@update map
                                map + (videoKey to prev.copy(
                                    bytesDownloaded = downloaded,
                                    totalBytes = totalBytes,
                                    progress = overallProgress,
                                    statusText = status
                                ))
                            }
                        }
                    }
                }
            }
        }
    }

    fun cancelDownload(videoUrl: String) {
        activeJobs.remove(videoUrl)?.cancel()
        _activeDownloads.update { it - videoUrl }
        cleanupPartFiles(videoUrl)
    }

    suspend fun deleteDownload(entity: DownloadedVideoEntity) {
        val path = entity.localMediaPath
        if (path.startsWith("content://")) {
            val uri = path.toUri()
            val deletedViaDocs = runCatching {
                DocumentsContract.deleteDocument(context.contentResolver, uri)
            }.getOrDefault(false)
            if (!deletedViaDocs) {
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
        } else {
            runCatching { File(path).delete() }
        }
        entity.localThumbPath?.let { thumb -> runCatching { File(thumb).delete() } }
        downloadDao.deleteByUrl(entity.videoUrl)
    }

    private fun downloadThumbnail(url: String, safeKey: String): File? {
        if (url.isBlank()) return null
        return runCatching {
            val file = File(thumbsDir, "thumb_$safeKey.jpg")
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", OkHttpDownloader.USER_AGENT)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                file.writeBytes(bytes)
                file
            }
        }.getOrNull()
    }

    private fun cleanupPartFiles(videoUrl: String) {
        val safeKey = sha256Short(videoUrl)
        tempDir.listFiles { f ->
            (f.name.startsWith("media_$safeKey") || f.name.startsWith("staged_$safeKey")) &&
                (f.name.endsWith(".part") || f.name.startsWith("staged_"))
        }?.forEach { it.delete() }
    }

    private fun sanitizeFileName(title: String, quality: String): String {
        val cleanTitle = title
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(64)
            .ifBlank { "YTPlus_Media" }
        val cleanQuality = quality
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .trim('_')
            .take(24)
        return if (cleanQuality.isNotBlank()) "${cleanTitle}_$cleanQuality" else cleanTitle
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(Locale.ROOT, it) }
    }
}
