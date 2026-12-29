package com.example.core

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class GeneratedMediaItem(
    val id: String,
    val title: String,
    val prompt: String,
    val isVideo: Boolean,
    val filePath: String,
    val width: Int,
    val height: Int,
    val durationSec: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

class OfflineMediaStudio(private val context: Context) {

    private val studioDir: File
        get() = File(context.filesDir, "studio").apply { if (!exists()) mkdirs() }

    suspend fun loadSavedCreations(): List<GeneratedMediaItem> = withContext(Dispatchers.IO) {
        studioDir.listFiles()
            ?.filter { it.isFile && (it.extension.equals("png", true) || it.extension.equals("mp4", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { f ->
                val isVideo = f.extension.equals("mp4", true)
                val (w, h, dur) = if (isVideo) {
                    readVideoMetadata(f)
                } else {
                    Triple(1080, 1080, 0)
                }
                GeneratedMediaItem(
                    id = f.name,
                    title = f.nameWithoutExtension.replace("_", " ").take(42),
                    prompt = f.nameWithoutExtension,
                    isVideo = isVideo,
                    filePath = f.absolutePath,
                    width = w,
                    height = h,
                    durationSec = dur,
                    createdAt = f.lastModified()
                )
            }
            .orEmpty()
    }

    private fun readVideoMetadata(file: File): Triple<Int, Int, Int> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull()?.takeIf { it > 0 } ?: 720
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()?.takeIf { it > 0 } ?: 720
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 4000L
            val durationSec = ((durationMs + 500L) / 1000L).toInt().coerceAtLeast(1)
            Triple(width, height, durationSec)
        } catch (_: Exception) {
            Triple(720, 720, 4)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun generatePhoto(
        prompt: String,
        caption: String,
        style: StudioArtStyle,
        seed: Int = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
    ): Result<GeneratedMediaItem> = withContext(Dispatchers.Default) {
        try {
            val theme = OfflineSceneRenderer.detectTheme(prompt, style)
            val config = StudioSceneConfig(
                prompt = prompt,
                caption = caption.trim(),
                style = style,
                theme = theme,
                seed = seed
            )
            val bitmap = OfflineSceneRenderer.renderStillBitmap(config, 1080, 1080)
            val fileName = "babyai_photo_${System.currentTimeMillis()}.png"
            val outFile = File(studioDir, fileName)
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 96, fos)
                fos.flush()
            }
            bitmap.recycle()

            Result.success(
                GeneratedMediaItem(
                    id = fileName,
                    title = prompt.ifBlank { style.label }.take(38),
                    prompt = prompt,
                    isVideo = false,
                    filePath = outFile.absolutePath,
                    width = 1080,
                    height = 1080,
                    createdAt = outFile.lastModified()
                )
            )
        } catch (e: OutOfMemoryError) {
            Result.failure(IllegalStateException("Device memory kam hai. Low-memory mode try karein."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Encodes a REAL playable H.264 MP4 video completely offline using Android's
     * MediaCodec (Surface input) + MediaMuxer — zero internet, zero FFmpeg, zero fees!
     */
    suspend fun generateVideo(
        prompt: String,
        caption: String,
        style: StudioArtStyle,
        verticalReel: Boolean,
        durationSeconds: Int = 4,
        sourcePhotoUri: Uri? = null,
        seed: Int = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
        onProgress: (Float) -> Unit = {}
    ): Result<GeneratedMediaItem> = withContext(Dispatchers.Default) {
        val width = 720
        val height = if (verticalReel) 1280 else 720
        val fps = 24
        val clampedDuration = durationSeconds.coerceIn(2, 8)
        val totalFrames = clampedDuration * fps
        val frameDurationUs = 1_000_000L / fps
        val bitRate = if (verticalReel) 2_600_000 else 2_000_000

        var sourceBitmap: Bitmap? = null
        var codec: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        val fileName = "babyai_video_${System.currentTimeMillis()}.mp4"
        val outFile = File(studioDir, fileName)

        try {
            if (sourcePhotoUri != null) {
                sourceBitmap = decodeScaledBitmap(sourcePhotoUri, 1280)
            }

            val theme = OfflineSceneRenderer.detectTheme(prompt, style)
            val config = StudioSceneConfig(
                prompt = prompt,
                caption = caption.trim(),
                style = style,
                theme = theme,
                seed = seed,
                isVerticalVideo = verticalReel
            )

            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, bitRate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var encodedFrameCount = 0L
            val bufferInfo = MediaCodec.BufferInfo()

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) codec.signalEndOfInputStream()
                var eosRetries = 0
                val maxEosRetries = 100
                while (true) {
                    val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                            eosRetries++
                            if (eosRetries >= maxEosRetries) break
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (muxerStarted) throw IllegalStateException("Format changed twice")
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                        outIndex >= 0 -> {
                            eosRetries = 0
                            val encodedData = codec.getOutputBuffer(outIndex)
                            if (encodedData != null && bufferInfo.size != 0 && muxerStarted) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    // Assign strictly monotonic constant-frame-rate PTS so MP4
                                    // duration matches durationSeconds regardless of render speed.
                                    bufferInfo.presentationTimeUs = encodedFrameCount * frameDurationUs
                                    encodedFrameCount++
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                                }
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                        }
                    }
                }
            }

            val surface = inputSurface
                ?: return@withContext Result.failure(IllegalStateException("Video surface create nahi ho saka."))

            for (frameIdx in 0 until totalFrames) {
                val progress = frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1)
                val canvas = surface.lockCanvas(null)
                try {
                    OfflineSceneRenderer.drawFrame(
                        canvas = canvas,
                        w = width.toFloat(),
                        h = height.toFloat(),
                        config = config,
                        timeProgress = progress,
                        sourcePhoto = sourceBitmap
                    )
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }
                drainEncoder(endOfStream = false)
                onProgress(progress)
            }

            drainEncoder(endOfStream = true)
            onProgress(1f)

            if (!outFile.exists() || outFile.length() < 1024L || encodedFrameCount == 0L) {
                if (outFile.exists()) outFile.delete()
                return@withContext Result.failure(IllegalStateException("Video file empty bana. Dobara try karein."))
            }

            Result.success(
                GeneratedMediaItem(
                    id = fileName,
                    title = prompt.ifBlank { if (sourcePhotoUri != null) "Animated Photo" else style.label }.take(38),
                    prompt = prompt,
                    isVideo = true,
                    filePath = outFile.absolutePath,
                    width = width,
                    height = height,
                    durationSec = clampedDuration,
                    createdAt = outFile.lastModified()
                )
            )
        } catch (e: OutOfMemoryError) {
            if (outFile.exists()) outFile.delete()
            Result.failure(IllegalStateException("RAM kam hai video encode karne ke liye. Chhota duration try karein."))
        } catch (e: Exception) {
            if (outFile.exists()) outFile.delete()
            Result.failure(
                IllegalStateException("Video encoding error: ${e.localizedMessage ?: "codec unavailable"}")
            )
        } finally {
            try { inputSurface?.release() } catch (_: Exception) {}
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxer?.stop() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
            sourceBitmap?.recycle()
        }
    }

    suspend fun saveToGallery(item: GeneratedMediaItem): Result<String> = withContext(Dispatchers.IO) {
        val file = File(item.filePath)
        if (!file.exists()) return@withContext Result.failure(IllegalStateException("File missing."))

        var insertedUri: Uri? = null
        return@withContext try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val collection = if (item.isVideo) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                    put(MediaStore.MediaColumns.MIME_TYPE, if (item.isVideo) "video/mp4" else "image/png")
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        if (item.isVideo) "${Environment.DIRECTORY_MOVIES}/BabyAI"
                        else "${Environment.DIRECTORY_PICTURES}/BabyAI"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(collection, values)
                    ?: return@withContext Result.failure(IllegalStateException("Gallery mein save nahi ho saka."))
                insertedUri = uri
                val outStream = resolver.openOutputStream(uri)
                    ?: throw IllegalStateException("Gallery stream open nahi ho saka.")
                outStream.use { out ->
                    FileInputStream(file).use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                insertedUri = null
                Result.success(if (item.isVideo) "Video Gallery (Movies/BabyAI) mein save ho gayi!" else "Photo Gallery (Pictures/BabyAI) mein save ho gayi!")
            } else {
                // On API 24-28 avoid requesting broad WRITE_EXTERNAL_STORAGE; share directly via FileProvider
                Result.success("App Studio mein saved hai! Share button se kisi bhi app/gallery mein save karein.")
            }
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                insertedUri?.let { orphan ->
                    try { context.contentResolver.delete(orphan, null, null) } catch (_: Exception) {}
                }
            }
            Result.failure(e)
        }
    }

    fun shareItem(item: GeneratedMediaItem): Result<String> {
        return try {
            val file = File(item.filePath)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = if (item.isVideo) "video/mp4" else "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, if (item.isVideo) "Share Baby AI Video" else "Share Baby AI Photo").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            Result.success("Sharing opened!")
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Share failed: ${e.localizedMessage}"))
        }
    }

    suspend fun deleteItem(item: GeneratedMediaItem): Boolean = withContext(Dispatchers.IO) {
        try {
            File(item.filePath).delete()
        } catch (_: Exception) {
            false
        }
    }

    private fun decodeScaledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }
}
