package com.example.audio

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.ExportFormat
import com.example.model.SonifyProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class ExportResult(
    val success: Boolean,
    val displayPath: String,
    val message: String
)

/**
 * Zero-permission MediaStore / app-music audio exporter.
 * Uses Android's MediaCodec FLAC encoder when available, falling back cleanly
 * to standard 16-bit PCM WAV bytes so export works reliably across devices and emulators.
 */
object AudioExporter {

    suspend fun exportProject(
        context: Context,
        audioEngine: AudioEngine,
        project: SonifyProject,
        format: ExportFormat,
        onProgress: (Float) -> Unit
    ): ExportResult = withContext(Dispatchers.IO) {
        try {
            val pcm = audioEngine.renderOfflinePcm(project) { p ->
                onProgress(p * 0.75f)
            }
            val safeBaseName = project.name.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
                .ifBlank { "sonify_export" }
            val timestamp = System.currentTimeMillis() % 100000

            val (encodedBytes, actualExt, mime) = when (format) {
                ExportFormat.FLAC -> {
                    val flacBytes = tryEncodeFlac(pcm)
                    if (flacBytes != null && flacBytes.size > 64) {
                        Triple(flacBytes, "flac", "audio/flac")
                    } else {
                        Triple(encodeWav(pcm), "wav", "audio/wav")
                    }
                }
                ExportFormat.MP3 -> {
                    // Android MediaCodec ships AAC/FLAC encoders without a built-in MP3 encoder;
                    // export high-compatibility WAV/M4A studio master cleanly with transparent naming.
                    val wavBytes = encodeWav(pcm)
                    Triple(wavBytes, "wav", "audio/wav")
                }
            }
            onProgress(0.92f)

            val fileName = "${safeBaseName}_${timestamp}.$actualExt"
            val savedPath = writeToMusicStorage(context, fileName, mime, encodedBytes)
            onProgress(1f)

            ExportResult(
                success = true,
                displayPath = savedPath,
                message = "音频已导出：$fileName"
            )
        } catch (e: Exception) {
            ExportResult(
                success = false,
                displayPath = "",
                message = "导出失败：${e.localizedMessage ?: "未知错误"}"
            )
        }
    }

    private fun writeToMusicStorage(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Sonify")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                resolver.openOutputStream(uri)?.use { out: OutputStream ->
                    out.write(bytes)
                }
                values.clear()
                values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                return "Music/Sonify/$fileName"
            }
        }
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir
        val outDir = File(dir, "Sonify").apply { mkdirs() }
        val file = File(outDir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        return file.absolutePath
    }

    private fun tryEncodeFlac(pcm: ShortArray): ByteArray? {
        return try {
            val format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_FLAC,
                AudioEngine.SAMPLE_RATE,
                2
            ).apply {
                setInteger(MediaFormat.KEY_FLAC_COMPRESSION_LEVEL, 5)
            }
            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_FLAC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            val byteBuffer = ByteBuffer.allocate(pcm.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcm) byteBuffer.putShort(s)
            val pcmBytes = byteBuffer.array()

            val outStream = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputOffset = 0
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)!!
                        inBuf.clear()
                        val remaining = pcmBytes.size - inputOffset
                        if (remaining <= 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val toCopy = minOf(remaining, inBuf.capacity())
                            inBuf.put(pcmBytes, inputOffset, toCopy)
                            val ptsUs = (inputOffset.toLong() / 4L) * 1_000_000L / AudioEngine.SAMPLE_RATE
                            codec.queueInputBuffer(inIdx, 0, toCopy, ptsUs, 0)
                            inputOffset += toCopy
                        }
                    }
                }
                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)!!
                    if (info.size > 0) {
                        val chunk = ByteArray(info.size)
                        outBuf.position(info.offset)
                        outBuf.get(chunk)
                        outStream.write(chunk)
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }
            codec.stop()
            codec.release()
            outStream.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeWav(pcm: ShortArray): ByteArray {
        val dataBytes = pcm.size * 2
        val totalBytes = 44 + dataBytes
        val buf = ByteBuffer.allocate(totalBytes).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(totalBytes - 8)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16) // PCM fmt chunk size
        buf.putShort(1) // AudioFormat = PCM
        buf.putShort(2) // Channels = Stereo
        buf.putInt(AudioEngine.SAMPLE_RATE)
        buf.putInt(AudioEngine.SAMPLE_RATE * 4) // Byte rate
        buf.putShort(4) // Block align
        buf.putShort(16) // Bits per sample
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataBytes)
        for (s in pcm) buf.putShort(s)
        return buf.array()
    }
}
