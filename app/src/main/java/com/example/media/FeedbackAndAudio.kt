package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

class KoreanTtsHelper(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.KOREAN)
            isReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            tts?.setSpeechRate(0.85f)
        } else {
            isReady = false
        }
    }

    fun speak(text: String): Boolean {
        val engine = tts ?: return false
        if (!isReady) return false
        val cleaned = text.replace("질문:", "").trim()
        if (cleaned.isEmpty()) return false
        engine.stop()
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "eps_ubt_tts")
        return true
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isReady = false
    }
}

/**
 * Synthesizes a short 2340Hz exponential-decay click tick matching the HTML tick2() Web Audio cue.
 */
class ClickSoundPlayer {
    private val sampleRate = 44100
    private val pcmData: ShortArray by lazy {
        val durationMs = 45
        val count = (sampleRate * durationMs) / 1000
        ShortArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = 0.28 * exp(-t / 0.008)
            val sample = sin(2.0 * PI * 2340.0 * t) * env
            (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    fun playClick() {
        runCatching {
            val byteSize = pcmData.size * 2
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(byteSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(pcmData, 0, pcmData.size)
            track.setNotificationMarkerPosition(pcmData.size)
            track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
                override fun onMarkerReached(t: AudioTrack?) {
                    runCatching { t?.release() }
                }

                override fun onPeriodicNotification(t: AudioTrack?) = Unit
            })
            track.play()
        }
    }
}

data class ProcessedAttachment(
    val displayName: String,
    val images: List<Bitmap>,
    val textContent: String,
    val note: String
)

object AttachmentProcessor {
    suspend fun processUri(
        context: Context,
        uri: Uri,
        pdfStartPage: Int
    ): ProcessedAttachment = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val name = queryDisplayName(context, uri)
        val mime = resolver.getType(uri).orEmpty().lowercase(Locale.ROOT)
        val lowerName = name.lowercase(Locale.ROOT)

        when {
            mime.startsWith("image/") -> {
                val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: throw IllegalStateException("$name អានមិនបាន")
                val scaled = scaleWhiteBacked(raw, maxDim = 1200)
                if (scaled !== raw) raw.recycle()
                ProcessedAttachment(
                    displayName = name,
                    images = listOf(scaled),
                    textContent = "",
                    note = "$name: image"
                )
            }

            mime.startsWith("video/") -> {
                val frames = extractVideoFrames(context, uri, count = 4)
                ProcessedAttachment(
                    displayName = name,
                    images = frames,
                    textContent = "",
                    note = "$name: video, only still frames are attached, no sound"
                )
            }

            mime == "application/pdf" || lowerName.endsWith(".pdf") -> {
                val pfd = resolver.openFileDescriptor(uri, "r")
                    ?: throw IllegalStateException("$name អានមិនបាន")
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        val pageCount = renderer.pageCount
                        if (pageCount == 0) {
                            return@withContext ProcessedAttachment(name, emptyList(), "", "$name: empty PDF")
                        }
                        val fromIndex = (pdfStartPage - 1).coerceIn(0, pageCount - 1)
                        val endIndex = min(pageCount - 1, fromIndex + 3)
                        val bitmaps = mutableListOf<Bitmap>()
                        for (idx in fromIndex..endIndex) {
                            renderer.openPage(idx).use { page ->
                                val scale = min(1.5f, 1200f / max(page.width, page.height).toFloat())
                                val w = max(1, (page.width * scale).roundToInt())
                                val h = max(1, (page.height * scale).roundToInt())
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                val canvas = Canvas(bmp)
                                canvas.drawColor(Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmaps.add(bmp)
                            }
                        }
                        ProcessedAttachment(
                            displayName = name,
                            images = bitmaps,
                            textContent = "",
                            note = "$name: PDF pages ${fromIndex + 1}-${endIndex + 1} (of $pageCount)"
                        )
                    }
                }
            }

            lowerName.endsWith(".txt") ||
                lowerName.endsWith(".csv") ||
                lowerName.endsWith(".md") ||
                lowerName.endsWith(".json") ||
                mime.startsWith("text/") -> {
                val text = resolver.openInputStream(uri)?.bufferedReader()?.use { reader ->
                    val buf = CharArray(20000)
                    val len = reader.read(buf)
                    if (len > 0) String(buf, 0, len) else ""
                }.orEmpty()
                ProcessedAttachment(
                    displayName = name,
                    images = emptyList(),
                    textContent = "\n$name:\n$text",
                    note = "$name: text file"
                )
            }

            else -> throw IllegalStateException("$name មិនទាន់គាំទ្រទេ")
        }
    }

    fun queryDisplayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "file"
    }

    private fun extractVideoFrames(context: Context, uri: Uri, count: Int): List<Bitmap> {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 1000L
            val frames = mutableListOf<Bitmap>()
            for (i in 0 until count) {
                val timeUs = (durationMs * (i + 0.5) / count * 1000.0).toLong()
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (raw != null) {
                    val scaled = scaleWhiteBacked(raw, maxDim = 1000)
                    if (scaled !== raw) raw.recycle()
                    frames.add(scaled)
                }
            }
            if (frames.isEmpty()) throw IllegalStateException("អានវីដេអូមិនបាន")
            frames
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun scaleWhiteBacked(src: Bitmap, maxDim: Int): Bitmap {
        val scale = min(1f, maxDim.toFloat() / max(src.width, src.height).toFloat())
        val w = max(1, (src.width * scale).roundToInt())
        val h = max(1, (src.height * scale).roundToInt())
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)
        val scaled = if (w != src.width || h != src.height) {
            Bitmap.createScaledBitmap(src, w, h, true)
        } else {
            src
        }
        canvas.drawBitmap(scaled, 0f, 0f, null)
        if (scaled !== src) scaled.recycle()
        return out
    }
}
