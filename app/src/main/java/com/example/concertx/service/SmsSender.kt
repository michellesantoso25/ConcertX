package com.example.concertx

import android.os.Handler
import android.os.Looper
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import com.example.concertx.BuildConfig

object SmsSender {
    private val VERIFY_SERVICE_SID = BuildConfig.VERIFY_SERVICE_SID
    private val API_KEY_SID = BuildConfig.API_KEY_SID
    private val API_KEY_SECRET = BuildConfig.API_KEY_SECRET
    private val BASE_URL =
        "https://verify.twilio.com/v2/Services/$VERIFY_SERVICE_SID"

    private val mainHandler = Handler(Looper.getMainLooper())

    private fun toE164(phone: String): String {
        val cleaned = phone.replace(Regex("[^0-9+]"), "")

        return when {
            cleaned.startsWith("+") -> cleaned
            cleaned.startsWith("0") -> "+62${cleaned.substring(1)}"
            cleaned.startsWith("62") -> "+$cleaned"
            else -> "+62$cleaned"
        }
    }

    private fun request(
        endpoint: String,
        params: Map<String, String>,
        callback: (Boolean, String?, String?) -> Unit
    ) {
        Thread {
            var connection: HttpURLConnection? = null

            try {
                connection = URL("$BASE_URL/$endpoint")
                    .openConnection() as HttpURLConnection

                val credentials = "$API_KEY_SID:$API_KEY_SECRET"
                val auth = Base64.encodeToString(
                    credentials.toByteArray(),
                    Base64.NO_WRAP
                )

                connection.requestMethod = "POST"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Basic $auth")
                connection.setRequestProperty(
                    "Content-Type",
                    "application/x-www-form-urlencoded"
                )

                val body = params.map { (key, value) ->
                    "${URLEncoder.encode(key, "UTF-8")}=" +
                            URLEncoder.encode(value, "UTF-8")
                }.joinToString("&")

                connection.outputStream.use {
                    it.write(body.toByteArray(Charsets.UTF_8))
                }

                val code = connection.responseCode
                val stream = if (code in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val response = stream?.bufferedReader()?.use {
                    it.readText()
                } ?: "{}"

                val json = JSONObject(response)
                val status = json.optString("status", "")
                val error = if (code !in 200..299) {
                    json.optString("message", "HTTP $code")
                } else null

                mainHandler.post {
                    callback(code in 200..299, status, error)
                }

            } catch (e: Exception) {
                mainHandler.post {
                    callback(false, null, e.message)
                }
            } finally {
                connection?.disconnect()
            }
        }.start()
    }

    // Send OTP via SMS
    fun sendOtpSms(
        phone: String,
        callback: (Boolean, String?) -> Unit
    ) {
        request(
            "Verifications",
            mapOf("To" to toE164(phone), "Channel" to "sms")
        ) { success, status, error ->
            callback(success && status == "pending", error)
        }
    }

    // Verify OTP valid
    fun verifyOtp(
        phone: String,
        code: String,
        callback: (Boolean, String?) -> Unit
    ) {
        request(
            "VerificationCheck",
            mapOf("To" to toE164(phone), "Code" to code)
        ) { success, status, error ->
            callback(success && status == "approved", error)
        }
    }
}
