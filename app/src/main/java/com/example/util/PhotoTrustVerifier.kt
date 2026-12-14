package com.example.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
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
import java.io.ByteArrayOutputStream

data class PhotoTrustVerificationResult(
    val isAuthenticRealPhoto: Boolean,
    val isAiGeneratedOrStock: Boolean,
    val matchesExpectedScene: Boolean,
    val detectedSubject: String,
    val rejectionReason: String
)

object PhotoTrustVerifier {
    private const val TAG = "PhotoTrustVerifier"
    private const val MAX_DHASH_HAMMING_DISTANCE = 4
    private val uploadedHashes = mutableSetOf<String>()

    private val trustVerifierSchema = Schema.obj(
        properties = mapOf(
            "is_authentic_real_photo" to Schema.boolean(description = "True if captured live from camera"),
            "is_ai_generated_or_stock" to Schema.boolean(description = "True if AI generated, synthetic, or internet stock image"),
            "matches_expected_scene" to Schema.boolean(description = "True if photo shows expected subject for the role"),
            "detected_subject" to Schema.string(description = "Brief description of what is visible in the photo"),
            "rejection_reason" to Schema.string(description = "Polite reason if rejected, or empty if accepted")
        )
    )

    private val verifierConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = trustVerifierSchema
        maxOutputTokens = 512
        thinkingConfig = thinkingConfig {
            thinkingLevel = ThinkingLevel.MINIMAL
        }
    }

    private val verifierModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = verifierConfig
        )
    }

    suspend fun verifyPhotoAuthenticity(
        bitmap: Bitmap,
        role: UserRole,
        isWholesaleBuyer: Boolean = false,
        language: AppLanguage = AppLanguage.ENGLISH
    ): PhotoTrustVerificationResult = withContext(Dispatchers.IO) {
        val dHash = computeDHash(bitmap)
        if (isDuplicateDHash(dHash)) {
            val dupMsg = when (language) {
                AppLanguage.BENGALI -> "একই ছবি বারবার পাওয়া গেছে — অনুগ্রহ করে ক্যামেরা দিয়ে নতুন লাইভ ছবি তুলুন।"
                AppLanguage.HINDI -> "डुप्लिकेट फोटो मिला — कृपया कैमरे से नया लाइव फोटो खींचें।"
                AppLanguage.ENGLISH -> "Duplicate image detected — please click a fresh live photo."
            }
            return@withContext PhotoTrustVerificationResult(
                isAuthenticRealPhoto = false,
                isAiGeneratedOrStock = false,
                matchesExpectedScene = false,
                detectedSubject = "Duplicate image",
                rejectionReason = dupMsg
            )
        }

        val compressed512 = compressTo512JpegBitmap(bitmap)

        val sceneExpectation = when {
            role == UserRole.FARMER -> "Mushroom Farm Shed, Growing Bags, Substrate Beds, or Fruiting Mushrooms"
            role == UserRole.SELLER -> "Packed Mushroom Punnets, Sorting Area, or Partner Farm Stock"
            role == UserRole.BUYER && isWholesaleBuyer -> "Shop Front, Hotel/Restaurant Kitchen, or Vegetable Counter"
            else -> "General Farm or Produce Setup"
        }

        val reasonLangInstruction = when (language) {
            AppLanguage.BENGALI -> "If rejected, write rejection_reason politely in natural Bengali (বাংলা) prompting them to click a real camera photo."
            AppLanguage.HINDI -> "If rejected, write rejection_reason politely in natural Hindi (हिन्दी) prompting them to click a real camera photo."
            AppLanguage.ENGLISH -> "If rejected, write rejection_reason politely in English prompting them to click a real camera photo."
        }

        val prompt = content {
            image(compressed512)
            text(
                """
                Analyze this 512x512 photo to verify authenticity and relevance for MushCraft (Indian mushroom farming & supply chain).
                Expected subject / scene for this user role: $sceneExpectation.
                Check whether:
                1. It is an authentic real-life photo (not a screenshot, blank screen, dark lens, or random selfie).
                2. It is NOT AI-generated or stock photography (no synthetic render textures or watermarks).
                3. It matches the expected scene ($sceneExpectation). If it shows an empty room, blank wall, selfie, random street, or no mushrooms/bags/packets/kitchen/shop visible, mark matches_expected_scene as false.
                $reasonLangInstruction
                Return JSON.
                """.trimIndent()
            )
        }

        runCatching {
            val response = verifierModel.generateContent(prompt)
            val jsonText = response.text.orEmpty()
            val root = JSONObject(extractJsonObj(jsonText) ?: "{}")
            val authentic = root.optBoolean("is_authentic_real_photo", true)
            val aiStock = root.optBoolean("is_ai_generated_or_stock", false)
            val matches = root.optBoolean("matches_expected_scene", true)
            val subject = root.optString("detected_subject", "Produce / Farm Setup")
            val aiReason = root.optString("rejection_reason", "")

            val finalAuthentic = authentic && !aiStock && matches
            val finalReason = when {
                finalAuthentic -> ""
                aiReason.isNotBlank() -> aiReason
                !authentic -> when (language) {
                    AppLanguage.BENGALI -> "ছবিটি অস্পষ্ট বা আসল মনে হচ্ছে না। দয়া করে লাইভ ক্যামেরা ছবি তুলুন।"
                    AppLanguage.HINDI -> "फोटो स्पष्ट या असली नहीं लग रहा है। कृपया लाइव कैमरा फोटो खींचें।"
                    AppLanguage.ENGLISH -> "Photo appears inauthentic, blurry, or blocked. Please click a live camera photo."
                }
                aiStock -> when (language) {
                    AppLanguage.BENGALI -> "AI বা ইন্টারনেট স্টক ছবি অনুমোদিত নয়। দয়া করে লাইভ ক্যামেরা ছবি তুলুন।"
                    AppLanguage.HINDI -> "AI या इंटरनेट स्टॉक फोटो मान्य नहीं है। कृपया असली लाइव फोटो खींचें।"
                    AppLanguage.ENGLISH -> "Synthetic or stock photo detected. Please capture a live camera photo."
                }
                else -> when (language) {
                    AppLanguage.BENGALI -> "ছবিতে প্রয়োজনীয় মাশরুম, গ্রো ব্যাগ বা দোকান/রান্নাঘর দেখা যাচ্ছে না ($sceneExpectation)।"
                    AppLanguage.HINDI -> "फोटो में आवश्यक मशरूम, ग्रो बैग या दुकान/किचन दिखाई नहीं दे रहा ($sceneExpectation)।"
                    AppLanguage.ENGLISH -> "Photo does not show required mushrooms, grow bags, or kitchen/shop front ($sceneExpectation)."
                }
            }

            if (finalAuthentic && dHash.isNotBlank()) {
                uploadedHashes.add(dHash)
            }

            PhotoTrustVerificationResult(
                isAuthenticRealPhoto = finalAuthentic,
                isAiGeneratedOrStock = aiStock,
                matchesExpectedScene = matches,
                detectedSubject = subject,
                rejectionReason = finalReason
            )
        }.getOrElse { e ->
            Log.w(TAG, "Photo verification fallback allowed due to transient error", e)
            if (dHash.isNotBlank()) {
                uploadedHashes.add(dHash)
            }
            PhotoTrustVerificationResult(
                isAuthenticRealPhoto = true,
                isAiGeneratedOrStock = false,
                matchesExpectedScene = true,
                detectedSubject = "Live Capture",
                rejectionReason = ""
            )
        }
    }

    /**
     * Stage 1 local ₹0 perceptual difference hash (dHash) on 9x8 grayscale grid -> 16-hex-char 64-bit hash.
     */
    fun computeDHash(bitmap: Bitmap): String {
        return runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
            var bits = 0UL
            var bitIdx = 0
            for (y in 0 until 8) {
                for (x in 0 until 8) {
                    val left = luminance(scaled.getPixel(x, y))
                    val right = luminance(scaled.getPixel(x + 1, y))
                    if (left > right) {
                        bits = bits or (1UL shl bitIdx)
                    }
                    bitIdx++
                }
            }
            if (scaled != bitmap) scaled.recycle()
            bits.toString(16).padStart(16, '0')
        }.getOrElse { "" }
    }

    fun isDuplicateDHash(candidateHex: String, existingHashes: Set<String> = uploadedHashes): Boolean {
        if (candidateHex.isBlank()) return false
        val candidateBits = candidateHex.toULongOrNull(16) ?: return false
        return existingHashes.any { existingHex ->
            val existingBits = existingHex.toULongOrNull(16) ?: return@any false
            val hamming = (candidateBits xor existingBits).countOneBits()
            hamming <= MAX_DHASH_HAMMING_DISTANCE
        }
    }

    fun resetHashesForTest() {
        uploadedHashes.clear()
    }

    fun registerKnownHashForTest(hexHash: String) {
        if (hexHash.isNotBlank()) uploadedHashes.add(hexHash)
    }

    private fun luminance(pixel: Int): Int {
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)
        return (r * 299 + g * 587 + b * 114) / 1000
    }

    private fun compressTo512JpegBitmap(bitmap: Bitmap): Bitmap {
        return runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 512, 512, true)
            val stream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, stream)
            val bytes = stream.toByteArray()
            if (scaled != bitmap) scaled.recycle()
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: bitmap
        }.getOrElse { bitmap }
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
