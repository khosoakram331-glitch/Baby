package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max

/**
 * JNI bridge slot for an optional NDK-compiled llama.cpp shared library (`libllama_jni.so`).
 * No dynamic `.so` files are ever downloaded at runtime (Google Play compliant).
 */
object LlamaCppBridge {
    val isNativeLibraryLoaded: Boolean by lazy {
        try {
            System.loadLibrary("llama_jni")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        } catch (_: Throwable) {
            false
        }
    }
}

enum class ModelCompatibility(val label: String) {
    OPTIMAL("Optimal for device"),
    TIGHT_RAM("Low-RAM caution"),
    INSUFFICIENT_RAM("Exceeds safe RAM"),
    INVALID_FILE("Invalid GGUF header")
}

data class GgufModelInfo(
    val fileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val formatVersion: Int,
    val tensorCount: Long,
    val metadataCount: Long,
    val architecture: String,
    val modelName: String,
    val contextLength: Long?,
    val estimatedRamMb: Long,
    val deviceAvailableRamMb: Long,
    val compatibility: ModelCompatibility,
    val nativeRuntimeReady: Boolean,
    val validationMessage: String
) {
    val fileSizeMb: Double get() = fileSizeBytes / (1024.0 * 1024.0)
}

sealed interface ModelImportResult {
    data class Success(val info: GgufModelInfo) : ModelImportResult
    data class Failure(val error: String) : ModelImportResult
}

class GgufModelManager(private val context: Context) {
    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { if (!exists()) mkdirs() }

    fun getFreeInternalStorageMb(): Long {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes / (1024L * 1024L)
        } catch (_: Exception) {
            0L
        }
    }

    fun getTotalInternalStorageMb(): Long {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.totalBytes / (1024L * 1024L)
        } catch (_: Exception) {
            0L
        }
    }

    fun getRamInfo(): Pair<Long, Long> {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val availMb = info.availMem / (1024L * 1024L)
            val totalMb = info.totalMem / (1024L * 1024L)
            availMb to totalMb
        } catch (_: Exception) {
            0L to 0L
        }
    }

    suspend fun importModel(uri: Uri): ModelImportResult = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = "local_model.gguf"
            var reportedSize = -1L

            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            displayName = cursor.getString(nameIdx) ?: displayName
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            reportedSize = cursor.getLong(sizeIdx)
                        }
                    }
                }

            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            if (!safeName.lowercase().endsWith(".gguf")) {
                return@withContext ModelImportResult.Failure(
                    "Please choose a .gguf model file (llama.cpp format)."
                )
            }

            // Require file size + 128 MB safety buffer
            val freeBytes = StatFs(context.filesDir.absolutePath).availableBytes
            val safetyBuffer = 128L * 1024L * 1024L
            if (reportedSize > 0L && reportedSize + safetyBuffer > freeBytes) {
                val neededMb = (reportedSize + safetyBuffer) / (1024L * 1024L)
                val availMb = freeBytes / (1024L * 1024L)
                return@withContext ModelImportResult.Failure(
                    "Insufficient storage. Need ~$neededMb MB free (including safety buffer), available: $availMb MB."
                )
            }

            val destFile = File(modelsDir, safeName)
            val tempFile = File(modelsDir, "$safeName.tmp")

            val input = resolver.openInputStream(uri)
                ?: return@withContext ModelImportResult.Failure("Unable to open the selected file.")

            input.use { src ->
                FileOutputStream(tempFile).use { dst ->
                    val buffer = ByteArray(64 * 1024)
                    var read: Int
                    while (src.read(buffer).also { read = it } != -1) {
                        dst.write(buffer, 0, read)
                    }
                    dst.flush()
                }
            }

            // Inspect real GGUF header before promoting temp file
            val parsed = parseGgufHeader(tempFile, safeName)
            if (parsed.compatibility == ModelCompatibility.INVALID_FILE) {
                tempFile.delete()
                return@withContext ModelImportResult.Failure(parsed.validationMessage)
            }

            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }

            ModelImportResult.Success(parsed.copy(filePath = destFile.absolutePath))
        } catch (e: OutOfMemoryError) {
            ModelImportResult.Failure("Device ran low on memory while reading the model file.")
        } catch (e: Exception) {
            ModelImportResult.Failure(e.localizedMessage ?: "Failed to import GGUF model file.")
        }
    }

    suspend fun inspectExistingModel(path: String): GgufModelInfo? = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext null
        val file = File(path)
        if (!file.exists() || !file.isFile) return@withContext null
        val info = parseGgufHeader(file, file.name)
        if (info.compatibility == ModelCompatibility.INVALID_FILE) null else info
    }

    suspend fun deleteModel(path: String): Boolean = withContext(Dispatchers.IO) {
        if (path.isBlank()) return@withContext true
        try {
            val file = File(path)
            if (file.exists()) file.delete() else true
        } catch (_: Exception) {
            false
        }
    }

    private fun parseGgufHeader(file: File, displayName: String): GgufModelInfo {
        val (availRamMb, _) = getRamInfo()
        val fileSizeBytes = file.length()
        val sizeMb = max(1L, fileSizeBytes / (1024L * 1024L))
        // Rule of thumb: quantized GGUF needs ~1.35x weight size + ~250 MB KV/runtime overhead
        val estimatedRamMb = (sizeMb * 1.35).toLong() + 250L

        if (fileSizeBytes < 24L) {
            return invalidInfo(displayName, file.absolutePath, fileSizeBytes, availRamMb,
                "File is too small to be a valid GGUF model.")
        }

        return try {
            RandomAccessFile(file, "r").use { raf ->
                val magic = ByteArray(4)
                raf.readFully(magic)
                val magicStr = String(magic, Charsets.US_ASCII)
                if (magicStr != "GGUF") {
                    return@use invalidInfo(
                        displayName, file.absolutePath, fileSizeBytes, availRamMb,
                        "Invalid magic header (expected 'GGUF', found '$magicStr')."
                    )
                }

                val version = readUInt32LE(raf)
                if (version !in 1..3) {
                    return@use invalidInfo(
                        displayName, file.absolutePath, fileSizeBytes, availRamMb,
                        "Unsupported GGUF format version: v$version (expected v1–v3)."
                    )
                }

                val tensorCount = if (version >= 2) readInt64LE(raf) else readUInt32LE(raf).toLong()
                val kvCount = if (version >= 2) readInt64LE(raf) else readUInt32LE(raf).toLong()

                var arch = "unknown"
                var modelName = displayName.removeSuffix(".gguf")
                var contextLength: Long? = null

                // Safely parse up to 48 metadata entries (avoiding huge array allocations)
                val maxEntries = minOf(kvCount, 48L).toInt()
                for (i in 0 until maxEntries) {
                    if (raf.filePointer >= fileSizeBytes) break
                    val key = readGgufString(raf, version) ?: break
                    val valueType = readUInt32LE(raf)
                    when (key) {
                        "general.architecture" -> if (valueType == 8) {
                            readGgufString(raf, version)?.let { arch = it }
                        } else skipGgufValue(raf, valueType, version)
                        "general.name" -> if (valueType == 8) {
                            readGgufString(raf, version)?.let { modelName = it }
                        } else skipGgufValue(raf, valueType, version)
                        else -> if (key.endsWith(".context_length") && valueType in listOf(4, 5, 10, 11)) {
                            contextLength = readNumericAsLong(raf, valueType)
                        } else {
                            if (!skipGgufValue(raf, valueType, version)) break
                        }
                    }
                }

                val compat = when {
                    availRamMb > 0 && estimatedRamMb > (availRamMb * 1.15).toLong() ->
                        ModelCompatibility.INSUFFICIENT_RAM
                    availRamMb > 0 && estimatedRamMb > (availRamMb * 0.80).toLong() ->
                        ModelCompatibility.TIGHT_RAM
                    else -> ModelCompatibility.OPTIMAL
                }

                val nativeReady = LlamaCppBridge.isNativeLibraryLoaded
                val msg = if (nativeReady) {
                    "Valid GGUF v$version model ready in llama.cpp runtime."
                } else {
                    "Valid GGUF v$version header verified ($arch). Native libllama_jni.so is not bundled in this APK yet; Baby AI uses its built-in offline engine until compiled with NDK llama.cpp."
                }

                GgufModelInfo(
                    fileName = displayName,
                    filePath = file.absolutePath,
                    fileSizeBytes = fileSizeBytes,
                    formatVersion = version,
                    tensorCount = tensorCount,
                    metadataCount = kvCount,
                    architecture = arch,
                    modelName = modelName,
                    contextLength = contextLength,
                    estimatedRamMb = estimatedRamMb,
                    deviceAvailableRamMb = availRamMb,
                    compatibility = compat,
                    nativeRuntimeReady = nativeReady,
                    validationMessage = msg
                )
            }
        } catch (e: Exception) {
            invalidInfo(
                displayName, file.absolutePath, fileSizeBytes, availRamMb,
                "Could not parse GGUF header: ${e.localizedMessage ?: "corrupted file"}"
            )
        }
    }

    private fun invalidInfo(
        name: String,
        path: String,
        size: Long,
        availRamMb: Long,
        reason: String
    ) = GgufModelInfo(
        fileName = name,
        filePath = path,
        fileSizeBytes = size,
        formatVersion = 0,
        tensorCount = 0,
        metadataCount = 0,
        architecture = "invalid",
        modelName = name,
        contextLength = null,
        estimatedRamMb = 0,
        deviceAvailableRamMb = availRamMb,
        compatibility = ModelCompatibility.INVALID_FILE,
        nativeRuntimeReady = false,
        validationMessage = reason
    )

    private fun readUInt32LE(raf: RandomAccessFile): Int {
        val b = ByteArray(4)
        raf.readFully(b)
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).int
    }

    private fun readInt64LE(raf: RandomAccessFile): Long {
        val b = ByteArray(8)
        raf.readFully(b)
        return ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN).long
    }

    private fun readGgufString(raf: RandomAccessFile, version: Int): String? {
        val len = if (version >= 2) readInt64LE(raf) else readUInt32LE(raf).toLong()
        if (len < 0 || len > 4096) return null
        val bytes = ByteArray(len.toInt())
        raf.readFully(bytes)
        return String(bytes, Charsets.UTF_8)
    }

    private fun readNumericAsLong(raf: RandomAccessFile, type: Int): Long? = when (type) {
        4, 5 -> readUInt32LE(raf).toLong() and 0xFFFFFFFFL
        10, 11 -> readInt64LE(raf)
        else -> null
    }

    private fun skipGgufValue(raf: RandomAccessFile, type: Int, version: Int): Boolean {
        return try {
            when (type) {
                0, 1, 7 -> raf.skipBytes(1) // uint8, int8, bool
                2, 3 -> raf.skipBytes(2) // uint16, int16
                4, 5, 6 -> raf.skipBytes(4) // uint32, int32, float32
                10, 11, 12 -> raf.skipBytes(8) // uint64, int64, float64
                8 -> {
                    val len = if (version >= 2) readInt64LE(raf) else readUInt32LE(raf).toLong()
                    if (len < 0 || len > 1_000_000L) return false
                    raf.seek(raf.filePointer + len)
                }
                9 -> {
                    // Array — stop scanning large vocabulary arrays quickly & cleanly
                    return false
                }
                else -> return false
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getDeviceHardwareSummary(): String {
        val (availRam, totalRam) = getRamInfo()
        val cores = Runtime.getRuntime().availableProcessors()
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        return "$cores CPU cores ($abi) • $availRam / $totalRam MB RAM free"
    }
}
