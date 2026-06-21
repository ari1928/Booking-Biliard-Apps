package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private const val TAG = "GeminiClient"
    private const val MODEL_NAME = "gemini-3.5-flash"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    suspend fun askGemini(prompt: String, chatHistory: List<ChatMessage> = emptyList()): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API Key is placeholder or empty. Simulating support answer.")
            return@withContext getSimulatedResponse(prompt)
        }

        try {
            // Build system instruction and conversation history
            val systemInstruction = "You are CueBite AI Support, a helpful and friendly 24/7 customer service representative for CueBite Billiards & Food Arena. " +
                    "Answer questions about table reservations, menu item pricing, loyalty point rankings (Bronze, Silver, Gold, Platinum), Indonesia's popular e-wallets (GoPay, OVO, Dana, ShopeePay), active promotions (10% off for Gold, 15% off for Platinum!), table traffic monitoring, and financial reports. " +
                    "Keep answers highly interactive, professional, friendly, and in Bahasa Indonesia. Keep answers around 2-3 sentences."

            // Build request JSON
            val requestJson = JSONObject()
            
            // Build systemInstruction JSON
            val sysInstObj = JSONObject().apply {
                put("parts", org.json.JSONArray().put(JSONObject().put("text", systemInstruction)))
            }
            requestJson.put("systemInstruction", sysInstObj)

            // Build content list (history + current prompt)
            val contentsArray = org.json.JSONArray()
            
            // For simplicity, add history or just the latest prompt formatted along with history contexts
            val contextPromptBuilder = StringBuilder()
            if (chatHistory.isNotEmpty()) {
                contextPromptBuilder.append("Riwayat obrolan sebelumnya:\n")
                chatHistory.takeLast(10).forEach {
                    contextPromptBuilder.append("${it.sender}: ${it.message}\n")
                }
                contextPromptBuilder.append("\nUser bertanya: ")
            }
            contextPromptBuilder.append(prompt)

            val partObj = JSONObject().put("text", contextPromptBuilder.toString())
            val partsArray = org.json.JSONArray().put(partObj)
            val contentObj = JSONObject().put("parts", partsArray)
            contentsArray.put(contentObj)
            
            requestJson.put("contents", contentsArray)

            // Request Body
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val requestBody = requestJson.toString().toRequestBody(mediaType)

            val url = "$BASE_URL?key=$apiKey"
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val code = response.code
                    val body = response.body?.string() ?: ""
                    Log.e(TAG, "Request failed with error code $code: $body")
                    return@withContext "Error: Gagal menghubungi server AI ($code). Silakan coba lagi."
                }

                val responseBody = response.body?.string() ?: ""
                val responseJson = JSONObject(responseBody)
                val text = responseJson.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                return@withContext text.trim()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed calling Gemini API", e)
            return@withContext "Gagal memproses pesan Anda. Hubungi kami lewat help@cuebitebilliard.com atau coba sesaat lagi!"
        }
    }

    private fun getSimulatedResponse(prompt: String): String {
        val lower = prompt.lowercase()
        return when {
            lower.contains("meja") || lower.contains("billiard") || lower.contains("booking") || lower.contains("pesan") -> {
                "Halo! Anda bisa memesan meja biliar langsung lewat halaman utama aplikasi. Cukup pilih meja premium yang Anda incar (seperti Brunswick Gold atau Rasson Ox), pilih jam dan durasi bermain, lalu lakukan pembayaran digital. Meja Anda akan otomatis tersimpan dalam notifikasi!"
            }
            lower.contains("makan") || lower.contains("menu") || lower.contains("minum") || lower.contains("food") -> {
                "CueBite menyajikan menu lezat seperti Nasi Goreng Rendang, Platter Snack Mix, hingga Signature Iced Lychee Tea! Anda bisa memesan langsung dari aplikasi biliar Anda saat bermain dan hidangan akan diantarkan langsung ke meja Anda."
            }
            lower.contains("bayar") || lower.contains("wallet") || lower.contains("gopay") || lower.contains("ovo") || lower.contains("dana") || lower.contains("qris") -> {
                "Kami mendukung pembayaran digital terlengkap di Indonesia melalui GoPay, OVO, DANA, dan ShopeePay. Semua transaksi dilindungi dengan fitur keamanan sandi/PIN virtual terenkripsi!"
            }
            lower.contains("poin") || lower.contains("peringkat") || lower.contains("loyalty") || lower.contains("member") -> {
                "Setiap reservasi meja biliar atau belanja makanan senilai Rp 1.000 akan otomatis menghasilkan 1 poin loyalitas! Kumpulkan poin untuk meningkatkan tingkat keanggotaan Anda (Bronze, Silver, Gold, Platinum) dan nikmati diskon khusus hingga 15%!"
            }
            lower.contains("promo") || lower.contains("voucher") || lower.contains("diskon") -> {
                "Ada promo eksklusif diskon 15% untuk pengguna baru dan promo weekend reservasi meja di atas 3 jam! Cek secara berkala di tab Promo untuk mendapatkan kode voucher penawaran spesial!"
            }
            else -> {
                "Halo! Selamat datang di Layanan Pelanggan CueBite 24/7. Saya siap membantu Anda melakukan booking meja, memesan makanan penutup, menukar tiket hadiah poin setia Anda, atau menjelaskan sistem e-wallet. Ada yang bisa saya bantu hari ini?"
            }
        }
    }
}
