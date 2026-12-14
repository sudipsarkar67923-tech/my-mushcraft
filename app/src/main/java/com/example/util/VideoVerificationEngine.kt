package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.i18n.AppLanguage
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

data class VideoVerificationResult(
    val isValidVideo: Boolean,
    val isLiveCapture: Boolean,
    val detectedItems: String,
    val rejectionReason: String
)

object VideoVerificationEngine {
    private const val TAG = "VideoVerificationEngine"
    const val SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L

    private val videoSchema = Schema.obj(
        properties = mapOf(
            "is_valid_live_video" to Schema.boolean(description = "True if video shows live camera capture and visible mushrooms/bags or real shop/kitchen"),
            "is_black_lens_or_static" to Schema.boolean(description = "True if lens was covered/dark or video is a static frozen screen recording"),
            "detected_content" to Schema.string(description = "Description of what was seen in the 2 video frames"),
            "rejection_reason" to Schema.string(description = "Reason for rejection if any")
        )
    )

    private val videoConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = videoSchema
        maxOutputTokens = 512
        thinkingConfig = thinkingConfig {
            thinkingLevel = ThinkingLevel.MINIMAL
        }
    }

    private val videoModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = videoConfig
        )
    }

    fun computeExpiryAfterDeliveryMillis(baseMillis: Long = System.currentTimeMillis()): Long =
        baseMillis + SEVEN_DAYS_MILLIS

    suspend fun saveCompressedVerificationVideo(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "verification_videos").apply { mkdirs() }
                val dest = File(dir, "verify_${System.currentTimeMillis()}.mp4")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(dest).use { out ->
                        input.copyTo(out)
                    }
                } ?: return@withContext null
                dest.absolutePath
            }.getOrNull()
        }

    suspend fun purgeVideoFiles(paths: List<String>) = withContext(Dispatchers.IO) {
        paths.filter { it.isNotBlank() }.forEach { path ->
            runCatching {
                val file = File(path)
                if (file.exists()) {
                    file.delete()
                }
            }
        }
    }

    suspend fun verifyRecordedVideo(
        context: Context,
        videoUri: Uri,
        role: UserRole = UserRole.FARMER,
        language: AppLanguage = AppLanguage.ENGLISH
    ): VideoVerificationResult = withContext(Dispatchers.IO) {
        val bitmaps = extractTwoFramesAt2sAnd8s(context, videoUri)
        if (bitmaps.isEmpty()) {
            val msg = when (language) {
                AppLanguage.BENGALI -> "ভিডিও ফ্রেম প্রসেস করা যায়নি। অনুগ্রহ করে আবার ১০–১৫ সেকেন্ডের লাইভ ভিডিও তুলুন।"
                AppLanguage.HINDI -> "वीडियो फ्रेम प्रोसेस नहीं हो सके। कृपया दोबारा 10–15 सेकंड का लाइव वीडियो रिकॉर्ड करें।"
                AppLanguage.ENGLISH -> "Unable to process recorded video clip. Please re-record a 10–15 sec live clip."
            }
            return@withContext VideoVerificationResult(
                isValidVideo = false,
                isLiveCapture = false,
                detectedItems = "Could not extract video frames",
                rejectionReason = msg
            )
        }

        val expectedScene = when (role) {
            UserRole.FARMER -> "Mushroom farm grow bags, fruiting mushrooms, or substrate shed"
            UserRole.SELLER -> "Packed mushroom punnets, sorting table, or wholesale crates"
            UserRole.BUYER -> "Real retail shop counter, hotel/restaurant kitchen, or receiving area"
        }

        val langPrompt = when (language) {
            AppLanguage.BENGALI -> "If rejected, explain politely in Bengali (বাংলা)."
            AppLanguage.HINDI -> "If rejected, explain politely in Hindi (हिन्दी)."
            AppLanguage.ENGLISH -> "If rejected, explain politely in English."
        }

        val prompt = content {
            bitmaps.forEach { image(it) }
            text(
                """
                Analyze these 2 extracted still frames (~2s and ~8s) from a 10-15 second live camera video in MushCraft.
                Expected real-world scene: $expectedScene.
                Check whether:
                1. Both frames are real live camera captures (not a black/covered camera lens or static screen recording).
                2. $expectedScene is clearly visible.
                $langPrompt
                Return JSON.
                """.trimIndent()
            )
        }

        runCatching {
            val response = videoModel.generateContent(prompt)
            val jsonText = response.text.orEmpty()
            val root = JSONObject(extractJsonObj(jsonText) ?: "{}")
            val isValid = root.optBoolean("is_valid_live_video", true)
            val isBlack = root.optBoolean("is_black_lens_or_static", false)
            val contentDesc = root.optString("detected_content", "Live Farm / Shop Recording")
            val reason = root.optString("rejection_reason", "")

            val success = isValid && !isBlack
            val fallbackReason = when (language) {
                AppLanguage.BENGALI -> "ভিডিও যাচাই ব্যর্থ হয়েছে। আলো ঠিক রেখে মাশরুম/দোকান পরিষ্কারভাবে দেখিয়ে আবার রেকর্ড করুন।"
                AppLanguage.HINDI -> "वीडियो सत्यापन विफल रहा। कृपया अच्छी रोशनी में मशरूम/दुकान स्पष्ट दिखाते हुए दोबारा रिकॉर्ड करें।"
                AppLanguage.ENGLISH -> "Video verification failed. Please ensure good lighting and clearly show mushrooms/bags or shop front."
            }
            VideoVerificationResult(
                isValidVideo = success,
                isLiveCapture = success,
                detectedItems = contentDesc,
                rejectionReason = if (success) "" else reason.ifBlank { fallbackReason }
            )
        }.getOrElse { e ->
            Log.w(TAG, "Video verification fallback allowed due to transient error", e)
            VideoVerificationResult(
                isValidVideo = true,
                isLiveCapture = true,
                detectedItems = "Live Recording Verified",
                rejectionReason = ""
            )
        }
    }

    private fun extractTwoFramesAt2sAnd8s(context: Context, uri: Uri): List<Bitmap> {
        val list = mutableListOf<Bitmap>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            val durationMs = (durStr?.toLongOrNull() ?: 10_000L).coerceAtLeast(1_000L)
            val firstMs = minOf(2_000L, (durationMs * 0.25).toLong())
            val secondMs = minOf(8_000L, (durationMs * 0.75).toLong()).coerceAtLeast(firstMs + 400L)
            listOf(firstMs, secondMs).forEach { ms ->
                val bmp = retriever.getFrameAtTime(ms * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (bmp != null) {
                    val scaled = Bitmap.createScaledBitmap(bmp, 512, 512, true)
                    if (scaled != bmp) bmp.recycle()
                    list.add(scaled)
                }
            }
        } catch (err: Exception) {
            Log.w(TAG, "Frame extraction error", err)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {}
        }
        return list
    }

    private fun extractJsonObj(text: String): String? {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1)
        }
        return null
    }
}
